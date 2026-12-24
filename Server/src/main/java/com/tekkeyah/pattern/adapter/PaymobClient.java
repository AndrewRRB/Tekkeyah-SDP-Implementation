package com.tekkeyah.pattern.adapter;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * PATTERN : ADAPTER (Adaptee role)
 * SIMULATED: stands in for Paymob's client library. It makes no network calls
 * and moves no money, but keeps the shape that makes an adapter necessary:
 * three steps to pay, amounts in cents, JSON answers. Treat it as code we
 * cannot change.
 */
public class PaymobClient {

    private final Map<Integer, Long> openOrders = new ConcurrentHashMap<>(); // order id -> cents
    private final AtomicInteger orderIds = new AtomicInteger();
    private final AtomicLong transactionIds = new AtomicLong(System.currentTimeMillis()); // unique across restarts
    private volatile String session;

    public String authenticate(String apiKey) {
        if (apiKey == null || apiKey.isBlank()) {
            throw new IllegalArgumentException("api key is required");
        }
        if (session == null) {
            session = "auth-" + Integer.toHexString(System.identityHashCode(this));
        }
        return session;
    }

    public int createOrder(String token, long amountCents, String currency) {
        if (token == null || !token.equals(session)) {
            throw new IllegalStateException("not authenticated");
        }
        if (amountCents <= 0 || currency == null) {
            throw new IllegalArgumentException("a positive amount in cents and a currency are required");
        }
        int id = orderIds.incrementAndGet();
        openOrders.put(id, amountCents);
        return id;
    }

    public JsonNode payWithCard(int orderId, String cardToken) {
        Long cents = openOrders.remove(orderId);
        boolean approved = cents != null && !PaymentGateway.DECLINED_CARD.equals(cardToken);
        return answer(approved, cents == null ? 0 : cents);
    }

    public JsonNode refundTransaction(long txnId, long amountCents) {
        return answer(session != null && txnId > 0 && amountCents > 0, amountCents);
    }

    private JsonNode answer(boolean success, long amountCents) {
        return JsonNodeFactory.instance.objectNode()
                .put("id", transactionIds.incrementAndGet())
                .put("success", success)
                .put("amount_cents", amountCents);
    }
}
