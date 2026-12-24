package com.tekkeyah.model.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "event_registrations")
public class EventRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "registration_id")
    private int registrationID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "attendee_id")
    private User attendee;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private Event event;

    @OneToOne
    @JoinColumn(name = "ticket_id")
    private Ticket ticket;               // null for a free event

    private LocalDateTime registeredAt;
    private boolean attended;

    public EventRegistration() {}

    public EventRegistration(User attendee, Event event) {
        this.attendee = attendee;
        this.event = event;
    }

    public void confirm() {
        this.registeredAt = LocalDateTime.now();
    }

    /** Only before the event starts, so nobody is refunded for an event that took place. */
    public void cancel() {
        if (event.getStatus() != EventStatus.SCHEDULED) {
            throw new IllegalStateException("Cannot cancel a registration: event is " + event.getStatus());
        }
        event.getAttendees().remove(attendee);
        event.getRegistrations().remove(this);
    }

    public Ticket issueTicket() {
        this.ticket = new Ticket("SEAT-" + event.getEventID() + "-" + attendee.getUserID(),
                event.getTicketPrice());
        return ticket;
    }

    public void markAttended() {
        this.attended = true;
    }

    public int getRegistrationID() { return registrationID; }
    public User getAttendee() { return attendee; }
    public Event getEvent() { return event; }
    public Ticket getTicket() { return ticket; }
    public LocalDateTime getRegisteredAt() { return registeredAt; }
    public boolean isAttended() { return attended; }
}