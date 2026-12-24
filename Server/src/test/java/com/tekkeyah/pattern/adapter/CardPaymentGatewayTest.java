package com.tekkeyah.pattern.adapter;

import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.pattern.strategy.CardPayment;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** State + Strategy + Gateway together, on the fake bank. */
class CardPaymentGatewayTest {

    private final CardPayment card = new CardPayment(new SandboxPaymentGateway());
    private final DonationPayment payment = new DonationPayment(75, card);

    @Test
    void acceptedCardIsPaidAndKeepsTheReference() {
        card.setCardToken("tok_4242");
        assertTrue(payment.process());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertTrue(payment.getTransactionRef().startsWith("SBX-"));
    }

    @Test
    void declinedCardFailsAndAGoodCardCanRetry() {
        card.setCardToken(SandboxPaymentGateway.DECLINED_TOKEN);
        assertFalse(payment.process());
        assertEquals(PaymentStatus.FAILED, payment.getStatus());
        assertNull(payment.getTransactionRef());

        card.setCardToken("tok_4242");
        assertTrue(payment.process());
        assertEquals(PaymentStatus.COMPLETED, payment.getStatus());
        assertNotNull(payment.getTransactionRef());
    }

    @Test
    void cannotRefundWithoutAReference() {
        assertFalse(card.refund(75));
    }

    @Test
    void refusesToWorkWithoutAGateway() {
        assertThrows(IllegalStateException.class, () -> new CardPayment().pay(75));
    }
}
