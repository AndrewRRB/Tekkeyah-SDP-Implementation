package com.tekkeyah.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;

/**
 * ============================================================================
 * PATTERN : none (value object, embedded in Task and VolunteerProfile)
 * PART    : Location, in the VOLUNTEER MANAGEMENT box ("Task located at")
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   Where a task happens or where a volunteer lives. Used by the matching
 *   strategies: Task.distanceTo(v) = task.location.distanceTo(v.location).
 *
 * DIFFERS FROM THE DIAGRAM
 *   The diagram's Location holds a City lookup (with latitude/longitude).
 *   The City lookup table is part of the Admin lookups and does not exist in
 *   the code yet, so the city name and coordinates are stored here directly.
 *   When City exists, replace city/latitude/longitude with a City reference;
 *   distanceTo() keeps the same signature.
 * ============================================================================
 */
@Embeddable
public class Location {

    private static final double EARTH_RADIUS_KM = 6371.0;

    @Column(name = "address")
    private String address;

    @Column(name = "city")
    private String city;

    @Column(name = "latitude")
    private Double latitude;

    @Column(name = "longitude")
    private Double longitude;

    public Location() {}

    public Location(String address, String city, Double latitude, Double longitude) {
        this.address = address;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /**
     * Straight-line distance in km (haversine). If either side has no
     * coordinates: 0 when both are in the same city, otherwise "unknown"
     * (positive infinity), so the volunteer is never treated as nearby.
     */
    public double distanceTo(Location o) {
        if (o == null) {
            return Double.POSITIVE_INFINITY;
        }
        if (hasCoordinates() && o.hasCoordinates()) {
            double lat1 = Math.toRadians(latitude);
            double lat2 = Math.toRadians(o.latitude);
            double dLat = lat2 - lat1;
            double dLon = Math.toRadians(o.longitude - longitude);
            double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                    + Math.cos(lat1) * Math.cos(lat2) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
            return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
        }
        if (city != null && city.equalsIgnoreCase(o.city)) {
            return 0;
        }
        return Double.POSITIVE_INFINITY;
    }

    public boolean hasCoordinates() {
        return latitude != null && longitude != null;
    }

    public String getAddress() { return address; }

    public String getCity() { return city; }

    public Double getLatitude() { return latitude; }

    public Double getLongitude() { return longitude; }
}
