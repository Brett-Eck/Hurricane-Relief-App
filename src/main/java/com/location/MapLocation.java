package com.location;

/*
 * Represents one address after it has been converted
 * into latitude and longitude coordinates.
 */
public class MapLocation {

    private final Address address;
    private final Coordinates coordinates;
    private final String name;

    public MapLocation(Address address, Coordinates coordinates) {
        this(address, coordinates, null);
    }

    public MapLocation(Address address, Coordinates coordinates, String name) {
        this.address = address;
        this.coordinates = coordinates;
        this.name = name;
    }

    public String getDisplayName() {
        return name == null || name.isBlank() ? address.toString() : name + " — " + address;
    }

    public Address getAddress() {
        return address;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    @Override
    public String toString() {
        return address.toString();
    }
}
