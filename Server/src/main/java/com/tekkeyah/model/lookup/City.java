package com.tekkeyah.model.lookup;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lookup table: the cities where help is delivered. */
@Entity
@Table(name = "cities")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class City extends LookupEntry {

    private static final double EARTH_RADIUS_KM = 6371;

    private String governorate;
    private double latitude;
    private double longitude;

    protected City() {}

    public City(String name, String description, String governorate, double latitude, double longitude) {
        super(name, description);
        if (Math.abs(latitude) > 90 || Math.abs(longitude) > 180) {
            throw new IllegalArgumentException("latitude must be within 90 and longitude within 180 degrees");
        }
        this.governorate = governorate;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** Straight-line distance in kilometres (haversine formula). */
    public double distanceTo(City c) {
        double dLat = Math.toRadians(c.latitude - latitude);
        double dLon = Math.toRadians(c.longitude - longitude);
        double a = Math.pow(Math.sin(dLat / 2), 2)
                + Math.cos(Math.toRadians(latitude)) * Math.cos(Math.toRadians(c.latitude))
                * Math.pow(Math.sin(dLon / 2), 2);
        return 2 * EARTH_RADIUS_KM * Math.asin(Math.sqrt(a));
    }

    @Override
    public LookupType getType() { return LookupType.CITY; }

    @Override
    public Map<String, Object> getDetails() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("governorate", governorate);
        details.put("latitude", latitude);
        details.put("longitude", longitude);
        return details;
    }

    public String getGovernorate() { return governorate; }

    public double getLatitude() { return latitude; }

    public double getLongitude() { return longitude; }
}
