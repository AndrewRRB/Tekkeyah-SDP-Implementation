package com.tekkeyah.pattern.observer;

import java.util.Observer;

/**
 * PATTERN : OBSERVER - the <<interface>> Subject from the OBSERVER box.
 * Donation realizes it. Observers are java.util.Observer (User), so the
 * subject keeps its list in java.util.Observable.
 */
@SuppressWarnings("deprecation")
public interface Subject {

    void attach(Observer o);

    void detach(Observer o);

    void notifyObservers(String msg);
}
