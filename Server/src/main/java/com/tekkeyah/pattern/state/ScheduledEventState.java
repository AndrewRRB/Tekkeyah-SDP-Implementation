package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.EventRegistration;
import com.tekkeyah.model.entity.EventStatus;
import com.tekkeyah.model.entity.User;

/** STATE (ConcreteState): not started yet, so people can join. Next: Ongoing or Cancelled. */
public class ScheduledEventState implements EventState {

    private final Event event;

    public ScheduledEventState(Event event) {
        this.event = event;
    }

    @Override
    public EventRegistration register(User u) {
        if (event.getAttendees().contains(u)) {
            throw new IllegalStateException("User is already registered");
        }
        if (event.getAvailableSeats() <= 0) {
            throw new IllegalStateException("Event is full");
        }
        EventRegistration registration = new EventRegistration(u, event);
        registration.confirm();
        event.getRegistrations().add(registration);
        event.getAttendees().add(u);
        return registration;
    }

    @Override
    public void recordAttendance(User u) {
        throw refuse("record attendance");
    }

    @Override
    public void start() {
        event.setState(event.getOngoingState());
        event.notifyObservers("Event " + event.getTitle() + " has started");
    }

    @Override
    public void complete() {
        throw refuse("complete the event");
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
        event.notifyObservers(event.getReminderMessage());
    }

    @Override
    public EventStatus getStatus() {
        return EventStatus.SCHEDULED;
    }

    private IllegalStateException refuse(String action) {
        return new IllegalStateException("Cannot " + action + ": event is " + getStatus());
    }
}
