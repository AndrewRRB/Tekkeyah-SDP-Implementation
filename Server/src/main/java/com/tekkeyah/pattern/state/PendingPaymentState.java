package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): not charged yet. Next: Completed or Failed. */
public class PendingPaymentState implements PaymentState {

    private final Payment payment;

    public PendingPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        boolean ok = payment.requireMethod().pay(payment.getAmount());
        payment.setState(ok ? payment.getCompletedState() : payment.getFailedState());
        payment.notifyObservers("Payment " + payment.getStatus());
        return ok;
    }

    @Override
    public boolean refund() {
        return false; // nothing was paid, so there is nothing to give back
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.PENDING;
    }
}
