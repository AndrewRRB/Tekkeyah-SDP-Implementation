package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.Ticket;
import com.tekkeyah.model.entity.TicketPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.ArrayList;
import java.util.List;

import static com.tekkeyah.model.entity.PaymentStatus.*;
import static org.junit.jupiter.api.Assertions.*;

/** The payment transitions of the class diagram, as tests. No Spring and no database. */
class PaymentStateTest {

    /** Says yes or no on demand and counts how often money really moved. */
    private static class FakeMethod implements PaymentStrategy {
        boolean accepts = true;
        int charges;
        int refunds;

        @Override
        public boolean pay(double amount) {
            if (accepts) charges++;
            return accepts;
        }

        @Override
        public boolean refund(double amount) {
            if (accepts) refunds++;
            return accepts;
        }
    }

    private final FakeMethod method = new FakeMethod();

    private Payment paymentIn(PaymentStatus status) {
        Payment payment = new DonationPayment(75, method);
        method.accepts = status != FAILED;
        if (status != PENDING) payment.process();
        if (status == REFUNDED) payment.refund();
        method.accepts = true;
        assertEquals(status, payment.getStatus());
        return payment;
    }

    /** "refused" = throws; otherwise the returned value, and the status afterwards. */
    private void check(Payment payment, java.util.function.BooleanSupplier action,
                       String result, PaymentStatus after) {
        if (result.equals("refused")) assertThrows(IllegalStateException.class, action::getAsBoolean);
        else assertEquals(Boolean.parseBoolean(result), action.getAsBoolean());
        assertEquals(after, payment.getStatus());
    }

    @ParameterizedTest
    @CsvSource({
            // state,    process, then,      refund,  then
            "PENDING,    true,    COMPLETED, false,   PENDING",
            "COMPLETED,  refused, COMPLETED, true,    REFUNDED",
            "FAILED,     true,    COMPLETED, false,   FAILED",
            "REFUNDED,   refused, REFUNDED,  refused, REFUNDED"})
    void everyActionInEveryState(PaymentStatus in, String process, PaymentStatus afterProcess,
                                 String refund, PaymentStatus afterRefund) {
        Payment first = paymentIn(in);
        check(first, first::process, process, afterProcess);
        Payment second = paymentIn(in);
        check(second, second::refund, refund, afterRefund);
    }

    @Test
    void chargesOnceAndRefundsOnce() {
        Payment payment = paymentIn(COMPLETED);
        assertThrows(IllegalStateException.class, payment::process);
        payment.refund();
        assertThrows(IllegalStateException.class, payment::refund);
        assertEquals(1, method.charges);
        assertEquals(1, method.refunds);
    }

    @Test
    void declinedChargeFailsAndCanBeDeclinedAgain() {
        Payment payment = paymentIn(FAILED);
        method.accepts = false;
        assertFalse(payment.process());
        assertEquals(FAILED, payment.getStatus());
    }

    @Test
    void staysCompletedWhenTheRefundFails() {
        Payment payment = paymentIn(COMPLETED);
        List<Object> messages = new ArrayList<>();
        payment.attach((source, msg) -> messages.add(msg));
        method.accepts = false;
        assertFalse(payment.refund());
        assertEquals(COMPLETED, payment.getStatus());
        assertTrue(messages.isEmpty());
    }

    @Test
    void unpaidTicketOfACancelledEventIsNotRefunded() {
        TicketPayment payment = new TicketPayment(new Ticket("A-1", 75), method);
        payment.update(null, "EVENT_CANCELLED");
        assertEquals(PENDING, payment.getStatus());
        assertEquals(0, method.refunds);
    }
}
