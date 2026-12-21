package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

/** type is FUNDRAISER, OUTREACH or WORKSHOP; the last four fields are type-specific and optional. */
public record CreateEventRequest(
        String type,
        String title,
        String description,
        LocalDateTime startDateTime,
        LocalDateTime endDateTime,
        int capacity,
        double ticketPrice,
        double fundTarget,
        String targetCommunity,
        String topic,
        String instructor) {
}