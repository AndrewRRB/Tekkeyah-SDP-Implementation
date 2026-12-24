package com.tekkeyah.pattern.adapter;

import tools.jackson.databind.JsonNode;

/**
 * PATTERN : ADAPTER (Adapter). Has the simple PaymentGateway shape outside and
 * speaks Paymob inside. CardPayment never sees cents, orders or JSON.
 */
public class PaymentGatewayAdapter implements PaymentGateway {

    private static final String CURRENCY = "EGP";

    private final PaymobClient client;
    private final String apiKey;

    public PaymentGatewayAdapter(PaymobClient client, String apiKey) {
        this.client = client;
        this.apiKey = apiKey;
    }

    /** One call for us, three for Paymob: log in, create an order, pay it. */
    @Override
    public String charge(double amount, String cardToken) {
        String token = client.authenticate(apiKey);
        int orderId = client.createOrder(token, toCents(amount), CURRENCY);
        JsonNode answer = client.payWithCard(orderId, cardToken);
        return succeeded(answer) ? answer.path("id").asString() : null;
    }

    @Override
    public boolean refund(String transactionRef, double amount) {
        return succeeded(client.refundTransaction(Long.parseLong(transactionRef), toCents(amount)));
    }

    private static boolean succeeded(JsonNode answer) {
        return answer.path("success").asBoolean(false);
    }

    /** Rounds, because 19.99 * 100 is 1998.9999999999998 in Java. */
    private static long toCents(double amount) {
        return Math.round(amount * 100);
    }
}
