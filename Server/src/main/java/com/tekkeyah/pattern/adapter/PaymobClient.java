package com.tekkeyah.pattern.adapter;

import tools.jackson.databind.JsonNode;

/**
 * PATTERN : ADAPTER (Adaptee). Stands for the bank company's own SDK, which we
 * cannot change: amounts in cents, three calls to pay, answers in JSON.
 * Paymob is an example vendor. No real account is connected.
 */
public interface PaymobClient {

    /** Returns a login token for the next call. */
    String authenticate(String apiKey);

    /** Returns the order id. */
    int createOrder(String token, long amountCents, String currency);

    /** Answers {"id": 123, "success": true}. */
    JsonNode payWithCard(int orderId, String cardToken);

    /** Answers {"id": 124, "success": true}. */
    JsonNode refundTransaction(long txnId, long amountCents);
}
