package com.tekkeyah.pattern.adapter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * PATTERN : ADAPTER (Adapter role). Adaptee: PaymobClient.
 * Translates charge() / refund() into Paymob's steps (log in, create an order,
 * pay), pounds into cents, and the JSON answer into a plain reference. Another
 * gateway means another class like this one; CardPayment stays the same.
 */
@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "paymob")
public class PaymentGatewayAdapter implements PaymentGateway {

    private static final String CURRENCY = "EGP";

    private final PaymobClient client;
    private final String apiKey;

    @Autowired
    public PaymentGatewayAdapter(@Value("${payment.paymob.api-key:}") String apiKey) {
        this(new PaymobClient(), apiKey);
    }

    public PaymentGatewayAdapter(PaymobClient client, String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalStateException("payment.gateway=paymob needs the PAYMOB_API_KEY environment variable");
        }
        this.client = client;
        this.apiKey = apiKey;
    }

    @Override
    public String charge(double amount, String cardToken) {
        if (!(amount > 0) || cardToken == null) {
            return null;
        }
        String token = client.authenticate(apiKey);
        int orderId = client.createOrder(token, toCents(amount), CURRENCY);
        JsonNode answer = client.payWithCard(orderId, cardToken);
        return succeeded(answer) ? String.valueOf(answer.path("id").asLong()) : null;
    }

    @Override
    public boolean refund(String transactionRef, double amount) {
        // Paymob ids are numbers; anything else came from another gateway
        if (!(amount > 0) || transactionRef == null || !transactionRef.matches("\\d{1,18}")) {
            return false;
        }
        client.authenticate(apiKey);
        return succeeded(client.refundTransaction(Long.parseLong(transactionRef), toCents(amount)));
    }

    private static boolean succeeded(JsonNode answer) {
        return answer.path("success").asBoolean(false);
    }

    /** Through BigDecimal, because 19.99 * 100 as a double is 1998.99... */
    private long toCents(double amount) {
        return BigDecimal.valueOf(amount).movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact();
    }
}
