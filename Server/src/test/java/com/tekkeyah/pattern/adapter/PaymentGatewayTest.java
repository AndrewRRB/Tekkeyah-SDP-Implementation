package com.tekkeyah.pattern.adapter;

import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.pattern.strategy.CardPayment;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import tools.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** CardPayment through both gateways, and what the adapter really sends to Paymob. */
class PaymentGatewayTest {

    /** Records every call on its way to the simulated client. */
    private static class RecordingClient extends PaymobClient {
        final List<String> calls = new ArrayList<>();

        @Override
        public String authenticate(String apiKey) {
            calls.add("authenticate");
            return super.authenticate(apiKey);
        }

        @Override
        public int createOrder(String token, long amountCents, String currency) {
            calls.add("createOrder " + amountCents + " " + currency);
            return super.createOrder(token, amountCents, currency);
        }

        @Override
        public JsonNode payWithCard(int orderId, String cardToken) {
            calls.add("payWithCard " + cardToken);
            return super.payWithCard(orderId, cardToken);
        }

        @Override
        public JsonNode refundTransaction(long txnId, long amountCents) {
            calls.add("refund " + txnId + " " + amountCents);
            return super.refundTransaction(txnId, amountCents);
        }
    }

    private static CardPayment card(PaymentGateway gateway) {
        CardPayment card = new CardPayment("4242");
        card.setGateway(gateway);
        return card;
    }

    @Test
    void adapterTurnsOneChargeIntoPaymobsThreeStepsInCents() {
        RecordingClient paymob = new RecordingClient();
        PaymentGateway gateway = new PaymentGatewayAdapter(paymob, "test-key");

        String ref = gateway.charge(19.99, PaymentGateway.TEST_CARD);
        assertTrue(ref.matches("\\d+"));
        assertEquals(List.of("authenticate", "createOrder 1999 EGP", "payWithCard tok_test"), paymob.calls);

        paymob.calls.clear();
        assertTrue(gateway.refund(ref, 19.99));
        assertEquals(List.of("authenticate", "refund " + ref + " 1999"), paymob.calls);
    }

    @Test
    void cardPaymentWorksTheSameWithEitherGateway() {
        for (PaymentGateway gateway : List.of(new SandboxPaymentGateway(),
                new PaymentGatewayAdapter(new PaymobClient(), "test-key"))) {
            DonationPayment payment = new DonationPayment(75, card(gateway));
            assertTrue(payment.process());
            assertNotNull(payment.getTransactionRef());
            assertTrue(payment.refund());
            assertEquals(PaymentStatus.REFUNDED, payment.getStatus());

            CardPayment declined = card(gateway);
            declined.setCardToken(PaymentGateway.DECLINED_CARD);
            DonationPayment refused = new DonationPayment(75, declined);
            assertFalse(refused.process());
            assertEquals(PaymentStatus.FAILED, refused.getStatus());
            assertNull(refused.getTransactionRef());
        }
    }

    @Test
    void aReferenceFromAnotherGatewayIsNotRefunded() {
        String sandboxRef = new SandboxPaymentGateway().charge(10, PaymentGateway.TEST_CARD);
        PaymentGateway paymob = new PaymentGatewayAdapter(new PaymobClient(), "test-key");
        assertFalse(paymob.refund(sandboxRef, 10));
        assertFalse(new SandboxPaymentGateway().refund(paymob.charge(10, PaymentGateway.TEST_CARD), 10));
    }

    @Test
    void cardWithoutAGatewayIsAnErrorNotASilentSuccess() {
        assertThrows(IllegalStateException.class, () -> new CardPayment("4242").pay(10));
    }

    @Test
    void thePropertyPicksTheGateway() {
        ApplicationContextRunner app = new ApplicationContextRunner()
                .withUserConfiguration(SandboxPaymentGateway.class, PaymentGatewayAdapter.class);

        app.run(c -> assertInstanceOf(SandboxPaymentGateway.class, c.getBean(PaymentGateway.class)));
        app.withPropertyValues("payment.gateway=paymob", "payment.paymob.api-key=test-key")
                .run(c -> assertInstanceOf(PaymentGatewayAdapter.class, c.getBean(PaymentGateway.class)));
        app.withPropertyValues("payment.gateway=paymob")
                .run(c -> assertNotNull(c.getStartupFailure(), "a missing key must stop the startup"));
    }
}
