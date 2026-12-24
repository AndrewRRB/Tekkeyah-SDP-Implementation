package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): the charge was declined. Next: Completed, or Failed again. */
public class FailedPaymentState implements PaymentState {

    private final Payment payment;

    public FailedPaymentState(Payment payment) {
        this.payment = payment;
    }

    /** A retry is the same as a first attempt. */
    @Override
    public boolean process() {
        return payment.getPendingState().process();
    }

    /** Nothing was paid, so there is nothing to give back. */
    @Override
    public boolean refund() {
        return false;
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.FAILED;
    }
}
