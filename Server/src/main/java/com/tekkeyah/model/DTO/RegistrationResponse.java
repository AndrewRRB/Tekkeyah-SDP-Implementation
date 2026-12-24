package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.PaymentStatus;

/** paymentStatus is null for a free event: there was nothing to pay. */
public record RegistrationResponse(int registrationId, int eventId, int userId, String userName,
                                   String seatNumber, double pricePaid, PaymentStatus paymentStatus,
                                   boolean attended) {

    public static RegistrationResponse from(EventRegistration r, PaymentStatus paymentStatus) {
        var t = r.getTicket();
        return new RegistrationResponse(r.getRegistrationID(), r.getEvent().getEventID(),
                r.getAttendee().getUserID(), r.getAttendee().getName(),
                t != null ? t.getSeatNumber() : null,
                t != null ? t.getPrice() : 0, paymentStatus, r.isAttended());
    }
}
