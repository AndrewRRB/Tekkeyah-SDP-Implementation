package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;

/** STATE (ConcreteState): final, every action is refused. */
public class CompletedEventState implements EventState {

    private final Event event;

    public CompletedEventState(Event event) {
        this.event = event;
    }

    @Override
    public EventRegistration register(User u) {
        throw refuse("register");
    }

    @Override
    public void recordAttendance(User u) {
        throw refuse("record attendance");
    }

    @Override
    public void start() {
        throw refuse("start the event");
    }

    @Override
    public void complete() {
        throw refuse("complete the event");
    }

    @Override
    public void cancel(String reason) {
        throw refuse("cancel the event");
    }

    @Override
    public void sendReminders() {
        throw refuse("send reminders");
    }

    @Override
    public EventStatus getStatus() {
        return EventStatus.COMPLETED;
    }

    private IllegalStateException refuse(String action) {
        return new IllegalStateException("Cannot " + action + ": event is " + getStatus());
    }
}
