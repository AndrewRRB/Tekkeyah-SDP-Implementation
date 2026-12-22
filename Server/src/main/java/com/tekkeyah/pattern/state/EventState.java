package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;

/**
 * PATTERN : STATE (State role). Event is the Context.
 * One class per EventStatus. Each decides which actions are allowed and what
 * comes next; a refused action throws IllegalStateException (HTTP 409).
 */
public interface EventState {

    EventRegistration register(User u);

    void recordAttendance(User u);

    void start();

    void complete();

    void cancel(String reason);

    void sendReminders();

    /** The value saved in the database for this state. */
    EventStatus getStatus();
}
