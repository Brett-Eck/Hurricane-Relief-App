package com.location;

import static org.junit.Assert.*;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import com.model.Location;
import com.model.Shelter;
import org.junit.Test;

public class NearbyShelterServiceTest {
    private Shelter shelter(String name, int zip) {
        return new Shelter(name, 20, new Location(name + " Street", "City", "SC", zip));
    }

    @Test
    public void showsEveryShelterWithinRadiusAndSortsNearestFirst() throws Exception {
        NearbyShelterService service = new NearbyShelterService(address -> {
            if (address.getStreet().isBlank()) return new Coordinates(34, -81);
            int offset = Integer.parseInt(address.getZip()) - 29200;
            return new Coordinates(34 + offset * 0.05, -81);
        });
        var shelters = new ArrayList<Shelter>();
        for (int offset = 6; offset >= 1; offset--) shelters.add(shelter("Shelter " + offset, 29200 + offset));
        shelters.add(shelter("Far away", 29300));
        var result = service.find("29210", 50, shelters);
        assertEquals(6, result.matches().size());
        assertEquals("Shelter 1", result.matches().get(0).shelter().getShelterName());
        assertTrue(result.matches().stream().allMatch(match -> match.miles() <= 50));
        assertTrue(result.matches().get(0).pin().getDisplayName().contains("Shelter 1"));
        assertTrue(result.matches().get(0).pin().getDisplayName().contains("Street"));
    }

    @Test
    public void changingRadiusChangesAllMatchingLocations() throws Exception {
        NearbyShelterService service = new NearbyShelterService(address ->
                new Coordinates(address.getStreet().isBlank() ? 34 : 34.6, -81));
        var list = List.of(shelter("Within 50 miles", 29201));
        assertTrue(service.find("29210", 25, list).matches().isEmpty());
        assertEquals(1, service.find("29210", 50, list).matches().size());
    }

    @Test
    public void oneFailedLocationDoesNotHideOtherShelters() throws Exception {
        NearbyShelterService service = new NearbyShelterService(address -> {
            if (address.getStreet().startsWith("Bad")) throw new IOException("No match");
            return new Coordinates(34, -81);
        });
        var result = service.find("29210", 50,
                List.of(shelter("Good", 29201), shelter("Bad", 29202), new Shelter("Missing", 5, null)));
        assertEquals(1, result.matches().size());
        assertEquals(2, result.unavailableLocations());
    }

    @Test
    public void emptyResultsRetainTheRequestedAreaCenter() throws Exception {
        NearbyShelterService service = new NearbyShelterService(address -> new Coordinates(35, -80));
        var result = service.find("29210", 50, List.of());
        assertTrue(result.matches().isEmpty());
        assertEquals(35, result.center().getLatitude(), 0.0001);
    }

    @Test
    public void originErrorsAreReportedAndInvalidCoordinatesNeverBecomePins() throws Exception {
        NearbyShelterService offline = new NearbyShelterService(address -> { throw new IOException("Offline"); });
        assertThrows(IOException.class, () -> offline.find("29210", 50, List.of()));
        NearbyShelterService bad = new NearbyShelterService(address -> address.getStreet().isBlank()
                ? new Coordinates(34, -81) : new Coordinates(Double.NaN, -81));
        var result = bad.find("29210", 50, List.of(shelter("Invalid", 29201)));
        assertEquals(1, result.unavailableLocations());
        assertTrue(result.matches().isEmpty());
    }

    @Test
    public void validatesSearchInputBeforeCallingProvider() {
        NearbyShelterService service = new NearbyShelterService(address -> { throw new AssertionError("Unexpected lookup"); });
        for (String zip : new String[] {null, "", "abcde", "1234", "00000"}) {
            assertThrows(IllegalArgumentException.class, () -> service.find(zip, 50, List.of()));
        }
        for (double radius : new double[] {0, -1, Double.NaN, Double.POSITIVE_INFINITY}) {
            assertThrows(IllegalArgumentException.class, () -> service.find("29210", radius, List.of()));
        }
    }

    @Test
    public void retriesReuseSuccessfulGeocodesAndInterruptionIsNotSwallowed() throws Exception {
        AtomicInteger calls = new AtomicInteger();
        NearbyShelterService service = new NearbyShelterService(address -> {
            calls.incrementAndGet(); return new Coordinates(34, -81);
        });
        var list = List.of(shelter("One", 29201));
        service.find("29210", 50, list);
        service.find("29210", 100, list);
        assertEquals(2, calls.get());
        NearbyShelterService interrupted = new NearbyShelterService(address -> { throw new InterruptedException(); });
        assertThrows(InterruptedException.class, () -> interrupted.find("29210", 50, list));
    }
}
