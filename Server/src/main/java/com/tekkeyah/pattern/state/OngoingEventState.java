package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;

/** STATE (ConcreteState): happening now, so attendance is open. Next: Completed or Cancelled. */
public class OngoingEventState implements EventState {

    private final Event event;

    public OngoingEventState(Event event) {
        this.event = event;
    }

    @Override
    public EventRegistration register(User u) {
        throw refuse("register");
    }

    @Override
    public void recordAttendance(User u) {
        event.getRegistrations().stream()
                .filter(r -> r.getAttendee().getUserID() == u.getUserID())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("User is not registered"))
                .markAttended();
    }

    @Override
    public void start() {
        throw refuse("start the event");
    }

    @Override
    public void complete() {
        event.setState(event.getCompletedState());
        event.notifyObservers("Event " + event.getTitle() + " is completed");
    }

    @Override
    public void cancel(String reason) {
        event.setState(event.getCancelledState());
        // TicketPayment.update() refunds itself when it sees CANCELLED
        event.notifyObservers("Event " + event.getTitle() + " is now CANCELLED"
                + (reason == null || reason.isBlank() ? "" : ": " + reason.trim()));
    }

    @Override
    public void sendReminders() {
        throw refuse("send reminders");
    }

    @Override
    public EventStatus getStatus() {
        return EventStatus.ONGOING;
    }

    private IllegalStateException refuse(String action) {
        return new IllegalStateException("Cannot " + action + ": event is " + getStatus());
    }
}
