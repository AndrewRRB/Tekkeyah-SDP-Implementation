package com.tekkeyah.pattern.observer;

import java.util.Observable;

/**
 * ============================================================================
 * PATTERN : OBSERVER (the Subject's bookkeeping, held by composition)
 * PART    : Subject, in the OBSERVER box of the diagram
 * ----------------------------------------------------------------------------
 * WHY THIS EXISTS
 *   Event, Payment and Donation are JPA entities. When they EXTENDED
 *   java.util.Observable, Spring Data walked Observable's private fields while
 *   building its mapping and the JDK (17+) refused the reflective access:
 *     InaccessibleObjectException: Unable to make field private boolean
 *     java.util.Observable.changed accessible
 *   so the application context could not start.
 *
 *   Each subject now HOLDS one of these in a @Transient field and forwards
 *   attach / detach / notifyObservers to it. Observers are still plain
 *   java.util.Observer (User, TicketPayment), so nothing on their side changes.
 *
 * getOwner() gives an observer the real subject (the Event / Payment /
 * Donation), since the "source" Java passes to update() is this object.
 * ============================================================================
 */
@SuppressWarnings("deprecation")
public class ObservableSupport extends Observable {

    private final Object owner;

    public ObservableSupport(Object owner) {
        this.owner = owner;
    }

    /** setChanged() + notifyObservers(msg) in one call. */
    public void publish(Object msg) {
        setChanged();
        notifyObservers(msg);
    }

    public Object getOwner() {
        return owner;
    }
}
