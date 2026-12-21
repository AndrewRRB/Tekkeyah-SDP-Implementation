package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.Location;

/** A Location as sent and received by the volunteer and task endpoints. */
public record LocationDto(String address, String city, Double latitude, Double longitude) {

    public static LocationDto from(Location l) {
        return l == null ? null : new LocationDto(l.getAddress(), l.getCity(), l.getLatitude(), l.getLongitude());
    }

    public Location toLocation() {
        if ((latitude == null) != (longitude == null)) {
            throw new IllegalArgumentException("give both latitude and longitude, or neither");
        }
        return new Location(address, city, latitude, longitude);
    }
}
