package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): paid. Next: Refunded. */
public class CompletedPaymentState implements PaymentState {

    private final Payment payment;

    public CompletedPaymentState(Payment payment) {
        this.payment = payment;
    }

    /** Refused, so the same payment can never be charged twice. */
    @Override
    public boolean process() {
        throw new IllegalStateException("Cannot process the payment: it is " + getStatus());
    }

    /** Stays Completed when the money could not be given back. */
    @Override
    public boolean refund() {
        boolean refunded = payment.requireMethod().refund(payment.getAmount());
        if (refunded) {
            payment.setState(payment.getRefundedState());
            payment.notifyObservers("Payment " + payment.getStatus());
        }
        return refunded;
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.COMPLETED;
    }
}
