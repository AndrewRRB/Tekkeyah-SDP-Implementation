package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.EventRegistration;

public record RegistrationResponse(int registrationId, int eventId, int userId, String userName,
                                   String seatNumber, double pricePaid, boolean attended) {

    public static RegistrationResponse from(EventRegistration r) {
        var t = r.getTicket();
        return new RegistrationResponse(r.getRegistrationID(), r.getEvent().getEventID(),
                r.getAttendee().getUserID(), r.getAttendee().getName(),
                t != null ? t.getSeatNumber() : null,
                t != null ? t.getPrice() : 0, r.isAttended());
    }
}
