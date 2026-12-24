package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): final, every action is refused. */
public class RefundedPaymentState implements PaymentState {

    private final Payment payment;

    public RefundedPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        throw refuse("process");
    }

    @Override
    public boolean refund() {
        throw refuse("refund");
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.REFUNDED;
    }

    private IllegalStateException refuse(String action) {
        return new IllegalStateException("Cannot " + action + " the payment: it is " + getStatus());
    }
}
