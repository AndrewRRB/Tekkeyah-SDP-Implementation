package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Which payment actions each state allows, and how often the money really moves. */
class PaymentStateTest {

    /** Answers what the test tells it to, and counts the calls. */
    private static class FakeMethod implements PaymentStrategy {
        boolean accepts = true;
        int charges;
        int refunds;

        @Override
        public boolean pay(double amount) {
            charges++;
            return accepts;
        }

        @Override
        public boolean refund(double amount) {
            refunds++;
            return accepts;
        }
    }

    private final FakeMethod method = new FakeMethod();
    private final List<String> messages = new ArrayList<>();
    private Payment payment;

    @BeforeEach
    void newPayment() {
        payment = new DonationPayment(50, method);
        payment.attach((source, msg) -> messages.add(String.valueOf(msg)));
    }

    @Test
    void pendingPaymentHasNothingToRefund() {
        assertFalse(payment.refund());
        assertEquals(PaymentStatus.PENDING, payment.getStatus());
        assertEquals(0, method.refunds);
        assertTrue(messages.isEmpty());
    }

    @Test
    void completedPaymentIsNotChargedTwice() {
        assertTrue(payment.process());
        assertThrows(IllegalStateException.class, payment::process);
        assertEquals(1, method.charges);
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
    }

    @Test
    void failedPaymentCanBeRetriedButNotRefunded() {
        method.accepts = false;
        assertFalse(payment.process());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertFalse(payment.refund());
        assertEquals(0, method.refunds);

        method.accepts = true;
        assertTrue(payment.process());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(List.of("Payment FAILED", "Payment COMPLETED"), messages);
    }

    @Test
    void refusedRefundStaysCompleted() {
        payment.process();
        method.accepts = false;
        assertFalse(payment.refund());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertEquals(List.of("Payment COMPLETED"), messages);
    }

    @Test
    void refundedPaymentIsFinal() {
        payment.process();
        assertTrue(payment.refund());
        assertThrows(IllegalStateException.class, payment::refund);
        assertThrows(IllegalStateException.class, payment::process);
        assertEquals(1, method.refunds);
        assertEquals(PaymentStatus.REFUNDED, payment.getStatus());
    }
}
