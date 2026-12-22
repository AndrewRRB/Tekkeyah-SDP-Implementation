package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.EventRegistration;

/** One line of "My events": the event plus this user's registration in it. */
public record MyEventResponse(EventResponse event, RegistrationResponse registration) {

    public static MyEventResponse from(EventRegistration r) {
        return new MyEventResponse(EventResponse.from(r.getEvent()), RegistrationResponse.from(r));
    }
}
