package com.tekkeyah.model.entity;
import com.tekkeyah.model.entity.EventStatus;

import jakarta.persistence.*;import org.hibernate.engine.internal.Cascade;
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

    protected double ticketPrice;
    @OneToMany(mappedBy = "event", cascade = CascadeType.ALL, orphanRemoval = true)
    protected List<EventRegistration> registrations = new ArrayList<>();

    public Event(){}

    public EventRegistration register(User u){
        if (status != EventStatus.SCHEDULED){
            throw new IllegalStateException("Registration is closed: event is " + status);
        }

        if(attendees.contains(u)){
            throw new IllegalStateException("User is already registered");
        }
        if (getAvailableSeats() <= 0){
            throw new IllegalStateException("Event is full");
        }

        EventRegistration registration = new EventRegistration(u, this);
        registration.confirm();
        registrations.add(registration);
        attendees.add(u);
        return registration;
    }

    public void sendReminders(){
        notifyObservers(getReminderMessage());
    }

    public List<EventRegistration> getRegistrations() { return registrations; }
    public double getTicketPrice() { return ticketPrice; }
    public void setTicketPrice(double ticketPrice) { this.ticketPrice = ticketPrice; }


    // Methods
    public int getAvailableSeats(){
        return capacity - attendees.size();
    }

    public void changeStatus(EventStatus newStatus){
        this.status = newStatus;
        notifyObservers("Event " + title + " is now " + newStatus);
    }

    public void recordAttendance(User attendee) {
        if (getAvailableSeats() <= 0) {
            throw new IllegalStateException("Event is full");
        }
        if (!attendees.contains(attendee)) {
            attendees.add(attendee);
        }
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

    public void setStatus(EventStatus status){
        this.status = status;
    }

    public List<User> getAttendees() {
        return attendees;
    }

    public void setAttendees(List<User> attendees) {
        this.attendees = attendees;
    }
}