package com.tekkeyah.model.entity;
import com.tekkeyah.pattern.state.CancelledEventState;
import com.tekkeyah.pattern.state.CompletedEventState;
import com.tekkeyah.pattern.state.EventState;
import com.tekkeyah.pattern.state.OngoingEventState;
import com.tekkeyah.pattern.state.ScheduledEventState;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Observer;

import com.tekkeyah.pattern.observer.ObservableSupport;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@SuppressWarnings("deprecation")
public abstract class Event {

    // OBSERVER: the subject bookkeeping is held, not inherited. Extending
    // java.util.Observable made Spring Data fail at startup (see ObservableSupport).
    @Transient
    private final transient ObservableSupport observers = new ObservableSupport(this);

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected int eventID;
    protected String title;
    protected String description;
    protected LocalDateTime startDateTime;
    protected LocalDateTime endDateTime;
    protected int capacity;

    @ManyToMany
    protected List<User> attendees = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    protected EventStatus status = EventStatus.SCHEDULED;

    @org.hibernate.annotations.ColumnDefault("0")
    protected double ticketPrice;

    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    protected List<EventRegistration> registrations = new ArrayList<>();

    public Event(){}

    // ---- STATE: Event is the Context and only delegates to its current state ----

    @Transient
    private final EventState scheduled = new ScheduledEventState(this);
    @Transient
    private final EventState ongoing = new OngoingEventState(this);
    @Transient
    private final EventState completed = new CompletedEventState(this);
    @Transient
    private final EventState cancelled = new CancelledEventState(this);
    @Transient
    private EventState state = scheduled;

    /** Only the status is saved, so pick the matching state after loading. */
    @PostLoad
    private void restoreState() {
        state = switch (status) {
            case SCHEDULED -> scheduled;
            case ONGOING -> ongoing;
            case COMPLETED -> completed;
            case CANCELLED -> cancelled;
        };
    }

    public EventRegistration register(User u) { return state.register(u); }

    public void recordAttendance(User attendee) { state.recordAttendance(attendee); }

    public void start() { state.start(); }

    public void complete() { state.complete(); }

    public void cancel(String reason) { state.cancel(reason); }

    public void sendReminders() { state.sendReminders(); }

    /** Called by the state classes. Keeps the saved status in step with the state. */
    public void setState(EventState s) {
        this.state = s;
        this.status = s.getStatus();
    }

    public EventState getScheduledState() { return scheduled; }

    public EventState getOngoingState() { return ongoing; }

    public EventState getCompletedState() { return completed; }

    public EventState getCancelledState() { return cancelled; }

    public List<EventRegistration> getRegistrations() { return registrations; }
    public double getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(double ticketPrice) { this.ticketPrice = ticketPrice; }


    // Methods
    public int getAvailableSeats(){
        return capacity - attendees.size();
    }

    public abstract String getEventType();

    public String getSummary() {
        return getEventType() + ": " + title + " (" + status + ")";
    }

    public String getReminderMessage() {
        return "Reminder: " + title + " starts at " + startDateTime;
    }

    // Java's built-in Observer
    public void attach(Observer o) {
        observers.addObserver(o);
    }

    public void detach(Observer o) {
        observers.deleteObserver(o);
    }

    public void notifyObservers(Object msg) {
        observers.publish(msg);
    }

    // Setters and Getters
    public int getEventID(){
        return eventID;
    }

    public String getTitle(){
        return title;
    }

    public void setTitle(String title){
        this.title = title;
    }

    public String getDescription(){
        return description;
    }

    public void setDescription(String description){
        this.description = description;
    }

    public LocalDateTime getStartDateTime(){
        return startDateTime;
    }

    public void setStartDateTime(LocalDateTime startDateTime){
        this.startDateTime = startDateTime;
    }

    public LocalDateTime getEndDateTime(){
        return endDateTime;
    }

    public void setEndDateTime(LocalDateTime endDateTime){
        this.endDateTime = endDateTime;
    }

    public int getCapacity(){
        return capacity;
    }

    public void setCapacity(int capacity){
        this.capacity = capacity;
    }

    public EventStatus getStatus(){
        return status;
    }

    public List<User> getAttendees() {
        return attendees;
    }

    public void setAttendees(List<User> attendees) {
        this.attendees = attendees;
    }
}