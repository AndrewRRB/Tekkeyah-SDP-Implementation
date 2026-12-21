package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

import com.tekkeyah.model.entity.VolunteerShift;

/** What the server sends back about a volunteer shift. */
public record ShiftResponse(int id, int taskId, String taskTitle, int volunteerUserId,
                            LocalDateTime start, LocalDateTime end, double hours, boolean hoursLogged) {

    public static ShiftResponse from(VolunteerShift s) {
        return new ShiftResponse(s.getShiftID(), s.getTask().getTaskID(), s.getTask().getTitle(),
                s.getVolunteer().getUser().getUserID(), s.getStart(), s.getEnd(), s.getHours(),
                s.isHoursLogged());
    }
}
