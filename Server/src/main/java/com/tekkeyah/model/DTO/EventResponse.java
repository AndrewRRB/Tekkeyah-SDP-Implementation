package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.Fundraiser;
import com.tekkeyah.model.entity.Outreach;
import com.tekkeyah.model.entity.Workshop;

import java.time.LocalDateTime;

/**
 * amountRaised to instructor are type-specific: null when they do not apply to this event.
 * failedRefunds is only in the answer to a cancel: tickets the bank did not refund.
 */
public record EventResponse(int id, String type, String title, String description,
                            LocalDateTime startDateTime, LocalDateTime endDateTime,
                            int capacity, int availableSeats, double ticketPrice,
                            EventStatus status, String summary,
                            Double amountRaised, Double fundTarget,
                            String targetCommunity, String topic, String instructor,
                            Integer failedRefunds) {

    public static EventResponse from(Event e) {
        return from(e, null);
    }

    public static EventResponse from(Event e, Integer failedRefunds) {
        Fundraiser f = (e instanceof Fundraiser x) ? x : null;
        Outreach o = (e instanceof Outreach x) ? x : null;
        Workshop w = (e instanceof Workshop x) ? x : null;
        return new EventResponse(e.getEventID(), e.getEventType(), e.getTitle(), e.getDescription(),
                e.getStartDateTime(), e.getEndDateTime(), e.getCapacity(), e.getAvailableSeats(),
                e.getTicketPrice(), e.getStatus(), e.getSummary(),
                f != null ? f.getAmountRaised() : null,
                f != null ? f.getFundTarget() : null,
                o != null ? o.getTargetCommunity() : null,
                w != null ? w.getTopic() : null,
                w != null ? w.getInstructor() : null,
                failedRefunds);
    }
}
