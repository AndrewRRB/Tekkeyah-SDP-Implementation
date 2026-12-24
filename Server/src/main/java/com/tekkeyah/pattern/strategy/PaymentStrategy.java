package com.tekkeyah.pattern.strategy;

public interface PaymentStrategy {
    boolean pay(double amount);
    boolean refund(double amount);

    /** The bank's reference after pay(). Cash and checks have none. */
    default String getTransactionRef() {
        return null;
    }
}
