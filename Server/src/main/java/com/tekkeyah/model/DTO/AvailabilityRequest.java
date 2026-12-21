package com.tekkeyah.model.DTO;

/** Body of PUT /api/volunteers/{userId}/availability. */
public record AvailabilityRequest(Boolean available) {
}
