package com.tekkeyah.pattern.adapter;

/**
 * PATTERN : ADAPTER (Target). What CardPayment wants from any bank company:
 * two simple calls, in pounds.
 */
public interface PaymentGateway {

    /** Returns the bank's transaction reference, or null when the card is declined. */
    String charge(double amount, String cardToken);

    /** transactionRef is the one charge() returned. True when the money was given back. */
    boolean refund(String transactionRef, double amount);
}
