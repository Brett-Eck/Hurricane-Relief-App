package com.location;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import com.model.Location;
import com.model.Shelter;

/** Finds all saved shelters within an approximate straight-line radius of a ZIP area. */
public class NearbyShelterService {
    @FunctionalInterface
    public interface Geocoder {
        Coordinates lookup(Address address) throws IOException, InterruptedException;
    }
    public record Match(Shelter shelter, MapLocation pin, double miles) {}
    public record Result(Coordinates center, List<Match> matches, int unavailableLocations) {}
    private final Geocoder geocoder;
    private final Map<String, Coordinates> cache = new HashMap<>();

    public NearbyShelterService() {
        this(address -> MapTools.getInstance().getCoordinates(address));
    }

    public NearbyShelterService(Geocoder geocoder) {
        this.geocoder = geocoder;
    }

    public Result find(String zip, double radiusMiles, List<Shelter> shelters) throws IOException, InterruptedException {
        if (zip == null || !zip.matches("[0-9]{5}") || zip.equals("00000")) {
            throw new IllegalArgumentException("Enter a valid 5-digit ZIP code.");
        }
        if (!Double.isFinite(radiusMiles) || radiusMiles <= 0) throw new IllegalArgumentException("Choose a positive radius.");
        Coordinates center = locate(new Address("", "", "", zip));
        List<Match> matches = new ArrayList<>();
        int unavailable = 0;
        for (Shelter shelter : shelters) {
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            Location location = shelter == null ? null : shelter.getLocation();
            if (location == null) { unavailable++; continue; }
            Address address = new Address(location.getStreet(), location.getCity(), location.getState(),
                    location.getZipCode() > 0 && location.getZipCode() <= 99999
                            ? String.format(java.util.Locale.ROOT, "%05d", location.getZipCode()) : "");
            if (address.toString().isBlank()) { unavailable++; continue; }
            try {
                Coordinates coordinates = locate(address);
                double miles = milesBetween(center, coordinates);
                if (miles <= radiusMiles) {
                    matches.add(new Match(shelter, new MapLocation(address, coordinates, shelter.getShelterName()), miles));
                }
            } catch (IOException e) {
                unavailable++;
            }
        }
        matches.sort(Comparator.comparingDouble(Match::miles));
        return new Result(center, List.copyOf(matches), unavailable);
    }

    private Coordinates locate(Address address) throws IOException, InterruptedException {
        String key = address.toString();
        synchronized (cache) {
            Coordinates cached = cache.get(key);
            if (cached != null) return cached;
        }
        Coordinates coordinates = geocoder.lookup(address);
        if (coordinates == null || !Double.isFinite(coordinates.getLatitude()) || !Double.isFinite(coordinates.getLongitude())
                || Math.abs(coordinates.getLatitude()) > 90 || Math.abs(coordinates.getLongitude()) > 180) {
            throw new IOException("Location coordinates are unavailable.");
        }
        synchronized (cache) { cache.put(key, coordinates); }
        return coordinates;
    }

    private static double milesBetween(Coordinates a, Coordinates b) {
        double lat = Math.toRadians(b.getLatitude() - a.getLatitude());
        double lon = Math.toRadians(b.getLongitude() - a.getLongitude());
        double h = Math.pow(Math.sin(lat / 2), 2) + Math.cos(Math.toRadians(a.getLatitude()))
                * Math.cos(Math.toRadians(b.getLatitude())) * Math.pow(Math.sin(lon / 2), 2);
        return 3958.7613 * 2 * Math.asin(Math.sqrt(Math.min(1, Math.max(0, h))));
    }
}
