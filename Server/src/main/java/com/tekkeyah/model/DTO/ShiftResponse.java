package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.VolunteerShift;

/**
 * What the server sends back about a volunteer shift. cancelled: its event was cancelled.
 * paymentStatus: the volunteer's own ticket for that event, null without a paid ticket.
 */
public record ShiftResponse(int id, int taskId, String taskTitle, int volunteerUserId,
                            LocalDateTime start, LocalDateTime end, double hours, boolean hoursLogged,
                            boolean cancelled, PaymentStatus paymentStatus) {

    public static ShiftResponse from(VolunteerShift s, PaymentStatus paymentStatus) {
        Event event = s.getTask().getEvent();
        return new ShiftResponse(s.getShiftID(), s.getTask().getTaskID(), s.getTask().getTitle(),
                s.getVolunteer().getUser().getUserID(), s.getStart(), s.getEnd(), s.getHours(),
                s.isHoursLogged(), event != null && event.getStatus() == EventStatus.CANCELLED, paymentStatus);
    }
}
