package com.tekkeyah.pattern.adapter;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The adapter must turn our one call into Paymob's calls, in order and in cents. */
class PaymentGatewayAdapterTest {

    /** Writes down every call and gives the prepared answer. */
    private static class FakePaymob implements PaymobClient {
        final List<String> calls = new ArrayList<>();
        String answer = "{\"id\": 987, \"success\": true}";

        @Override
        public String authenticate(String apiKey) {
            calls.add("authenticate " + apiKey);
            return "login-token";
        }

        @Override
        public int createOrder(String token, long amountCents, String currency) {
            calls.add("createOrder " + token + " " + amountCents + " " + currency);
            return 55;
        }

        @Override
        public JsonNode payWithCard(int orderId, String cardToken) {
            calls.add("payWithCard " + orderId + " " + cardToken);
            return JsonMapper.shared().readTree(answer);
        }

        @Override
        public JsonNode refundTransaction(long txnId, long amountCents) {
            calls.add("refundTransaction " + txnId + " " + amountCents);
            return JsonMapper.shared().readTree(answer);
        }
    }

    private final FakePaymob paymob = new FakePaymob();
    private final PaymentGateway gateway = new PaymentGatewayAdapter(paymob, "test-key");

    @Test
    void oneChargeBecomesThreePaymobCalls() {
        assertEquals("987", gateway.charge(75, "tok_4242"));
        assertEquals(List.of(
                "authenticate test-key",
                "createOrder login-token 7500 EGP",
                "payWithCard 55 tok_4242"), paymob.calls);
    }

    @ParameterizedTest
    @CsvSource({"75, 7500", "19.99, 1999", "0.29, 29", "1234.56, 123456"})
    void poundsBecomeExactCents(double pounds, long cents) {
        gateway.charge(pounds, "tok_4242");
        assertEquals("createOrder login-token " + cents + " EGP", paymob.calls.get(1));
    }

    @Test
    void refundQuotesTheSavedReference() {
        assertTrue(gateway.refund("987", 75));
        assertEquals(List.of("refundTransaction 987 7500"), paymob.calls);
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {"{\"id\": 987, \"success\": false}", "{\"error\": \"unknown card\"}"})
    void anythingButSuccessIsDeclined(String answer) {
        paymob.answer = answer;
        assertNull(gateway.charge(75, "tok_4242"));
        assertFalse(gateway.refund("987", 75));
    }
}
