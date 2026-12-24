package com.tekkeyah.pattern.strategy;

public interface PaymentStrategy {
    boolean pay(double amount);
    boolean refund(double amount);

    /** The gateway's reference for the last charge; null when no gateway is involved. */
    default String getTransactionRef() {
        return null;
    }
}
