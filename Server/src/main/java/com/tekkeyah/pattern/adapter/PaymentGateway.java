package com.tekkeyah.pattern.adapter;

/**
 * PATTERN : ADAPTER (Target role)
 * What CardPayment needs from any card gateway. The bean is chosen by
 * payment.gateway in application.properties: sandbox (default) or paymob.
 */
public interface PaymentGateway {

    /**
     * Test card tokens both gateways understand. The pages don't collect a
     * token from the gateway yet, so CardPayment uses TEST_CARD by default.
     */
    String TEST_CARD = "tok_test";
    String DECLINED_CARD = "tok_declined";

    /** The gateway's transaction reference, or null when the card was declined. */
    String charge(double amount, String cardToken);

    /** False when the gateway refuses the refund. */
    boolean refund(String transactionRef, double amount);
}
