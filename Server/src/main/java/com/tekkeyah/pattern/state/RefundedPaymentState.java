package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): final, both actions are refused. */
public class RefundedPaymentState implements PaymentState {

    private final Payment payment;

    public RefundedPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        throw new IllegalStateException("Cannot process the payment: it is already " + getStatus());
    }

    @Override
    public boolean refund() {
        throw new IllegalStateException("Cannot refund the payment: it is already " + getStatus());
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.REFUNDED;
    }
}
