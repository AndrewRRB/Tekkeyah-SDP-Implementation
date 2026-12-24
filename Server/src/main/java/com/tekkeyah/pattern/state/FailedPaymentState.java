package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): the charge was refused, but it can be tried again. Next: Completed or Failed. */
public class FailedPaymentState implements PaymentState {

    private final Payment payment;

    public FailedPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        return payment.getPendingState().process(); // a retry is a normal first charge
    }

    @Override
    public boolean refund() {
        return false; // nothing was paid, so there is nothing to give back
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.FAILED;
    }
}
