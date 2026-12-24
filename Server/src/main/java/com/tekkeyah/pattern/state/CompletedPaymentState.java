package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;

/** STATE (ConcreteState): the money was taken. Next: Refunded. */
public class CompletedPaymentState implements PaymentState {

    private final Payment payment;

    public CompletedPaymentState(Payment payment) {
        this.payment = payment;
    }

    @Override
    public boolean process() {
        throw new IllegalStateException("Cannot process the payment: it is already " + getStatus());
    }

    @Override
    public boolean refund() {
        boolean ok = payment.requireMethod().refund(payment.getAmount());
        if (ok) { // a refused refund stays Completed, because the money is still with us
            payment.setState(payment.getRefundedState());
            payment.notifyObservers("Payment " + payment.getStatus());
        }
        return ok;
    }

    @Override
    public PaymentStatus getStatus() {
        return PaymentStatus.COMPLETED;
    }
}
