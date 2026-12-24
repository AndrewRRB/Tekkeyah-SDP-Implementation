package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.pattern.strategy.PaymentStrategy;

/** STATE (ConcreteState): not paid yet. Next: Completed or Failed. */
public class PendingPaymentState implements PaymentState {

    private final Payment payment;

    public PendingPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        PaymentStrategy method = payment.requireMethod();
        boolean paid = method.pay(payment.getAmount());
        payment.setTransactionRef(method.getTransactionRef());
        payment.setState(paid ? payment.getCompletedState() : payment.getFailedState());
        payment.notifyObservers("Payment " + payment.getStatus());
        return paid;
    }

    /** Nothing was paid, so there is nothing to give back. */
    @Override
    public boolean refund() {
        return false;
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.PENDING;
    }
}
