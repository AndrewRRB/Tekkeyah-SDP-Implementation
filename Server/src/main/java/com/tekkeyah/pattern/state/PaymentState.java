package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.PaymentStatus;

/**
 * PATTERN : STATE (State role). Payment is the Context.
 * One class per PaymentStatus. The state decides whether an action is allowed
 * and what comes next; the PaymentStrategy decides how the money moves.
 */
public interface PaymentState {

    /** True when the money was taken. */
    boolean process();

    /** True when the money was given back. */
    boolean refund();

    /** The value saved in the database for this state. */
    PaymentStatus getStatus();
}
