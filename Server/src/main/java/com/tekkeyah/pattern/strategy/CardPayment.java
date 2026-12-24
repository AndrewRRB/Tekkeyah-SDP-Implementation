package com.tekkeyah.pattern.strategy;

import com.tekkeyah.pattern.adapter.PaymentGateway;

/**
 * STRATEGY (ConcreteStrategy): pays by card, through a bank company.
 * Which company is hidden behind PaymentGateway (ADAPTER client).
 */
public class CardPayment implements PaymentStrategy {
    private String cardLastFour;
    private String cardToken;
    private String transactionRef;
    private PaymentGateway gateway;

    public CardPayment() {}

    public CardPayment(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    @Override
    public boolean pay(double amount) {
        if (amount <= 0) {
            return false;
        }
        transactionRef = requireGateway().charge(amount, cardToken);
        return transactionRef != null;
    }

    @Override
    public boolean refund(double amount) {
        return amount > 0 && requireGateway().refund(transactionRef, amount);
    }

    private PaymentGateway requireGateway() {
        if (gateway == null) {
            throw new IllegalStateException("Card payment has no gateway");
        }
        return gateway;
    }

    /** Stands in for the card number, which never reaches this server. */
    public void setCardToken(String cardToken) {
        this.cardToken = cardToken;
    }

    @Override
    public String getTransactionRef() {
        return transactionRef;
    }

    /** For a payment loaded from the database: the reference to refund. */
    public void setTransactionRef(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public String getCardLastFour() {
        return cardLastFour;
    }

    /** Refuses a full card number, before any money moves. */
    public void setCardLastFour(String digits) {
        if (digits != null && !digits.matches("\\d{4}")) {
            throw new IllegalArgumentException("cardLastFour must be exactly 4 digits");
        }
        this.cardLastFour = digits;
    }
}
