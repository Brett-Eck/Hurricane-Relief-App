package com.model;

import com.location.Address;

/** The authenticated volunteer's saved starting location and assigned request destination. */
public record VolunteerRequestRoute(ReliefRequest request, Address startingAddress,
        Address destinationAddress, boolean approximate) {
    static VolunteerRequestRoute from(Volunteer volunteer, ReliefRequest request) {
        Address start = address(volunteer.getLocation(), "Your profile needs a location before a route can be calculated.");
        Address destination = address(request.getLocation(), "This request needs a victim location before a route can be calculated.");
        return new VolunteerRequestRoute(request, start, destination,
                start.getStreet().isBlank() || destination.getStreet().isBlank());
    }

    private static Address address(Location location, String message) {
        if (location == null) throw new IllegalStateException(message);
        String street = clean(location.getStreet());
        String city = clean(location.getCity());
        String state = clean(location.getState());
        String zip = location.getZipCode() > 0 && location.getZipCode() <= 99999
                ? String.format(java.util.Locale.ROOT, "%05d", location.getZipCode()) : "";
        if (street.isEmpty() && city.isEmpty() && zip.isEmpty()) throw new IllegalStateException(message);
        return new Address(street, city, state, zip);
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }
}
