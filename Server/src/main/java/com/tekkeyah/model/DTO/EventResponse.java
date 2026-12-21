package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventStatus;

import java.time.LocalDateTime;

public record EventResponse(int id, String type, String title, String description,
                            LocalDateTime startDateTime, LocalDateTime endDateTime,
                            int capacity, int availableSeats, double ticketPrice,
                            EventStatus status, String summary) {

    public static EventResponse from(Event e) {
        return new EventResponse(e.getEventID(), e.getEventType(), e.getTitle(), e.getDescription(),
                e.getStartDateTime(), e.getEndDateTime(), e.getCapacity(), e.getAvailableSeats(),
                e.getTicketPrice(), e.getStatus(), e.getSummary());
    }
}