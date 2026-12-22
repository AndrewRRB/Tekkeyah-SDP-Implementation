package com.tekkeyah.pattern.observer;

import java.util.Observer;

/**
 * ============================================================================
 * PATTERN : OBSERVER (the Subject interface - "Publisher")
 * PART    : <<interface>> Subject, in the OBSERVER box of the diagram
 * ----------------------------------------------------------------------------
 * The diagram's Subject: attach / detach / notifyObservers. Donation
 * realizes it (dashed arrow Donation -> Subject).
 *
 * Observers are java.util.Observer, which User already implements. The list
 * of observers lives in ObservableSupport, held by composition.
 * ============================================================================
 */
@SuppressWarnings("deprecation")
public interface Subject {

    void attach(Observer o);

    void detach(Observer o);

    void notifyObservers(String msg);
}
