package com.tekkeyah.pattern.strategy;

import com.tekkeyah.pattern.adapter.PaymentGateway;

/**
 * STRATEGY (ConcreteStrategy) and client of the ADAPTER: it only knows
 * PaymentGateway, never which company is behind it.
 */
public class CardPayment implements PaymentStrategy {
    private String cardLastFour;
    private PaymentGateway gateway;
    private String cardToken = PaymentGateway.TEST_CARD;
    private String transactionRef;

    public CardPayment() {}

    public CardPayment(String cardLastFour) {
        this.cardLastFour = cardLastFour;
    }

    @Override
    public boolean pay(double amount) {
        String ref = requireGateway().charge(amount, cardToken);
        if (ref == null) {
            return false; // keep the last successful charge's reference
        }
        transactionRef = ref;
        return true;
    }

    @Override
    public boolean refund(double amount) {
        return requireGateway().refund(transactionRef, amount);
    }

    private PaymentGateway requireGateway() {
        if (gateway == null) {
            throw new IllegalStateException("Card payment gateway not set");
        }
        return gateway;
    }

    public void setGateway(PaymentGateway gateway) {
        this.gateway = gateway;
    }

    public void setCardToken(String cardToken) {
        this.cardToken = cardToken;
    }

    @Override
    public String getTransactionRef() {
        return transactionRef;
    }

    public void setTransactionRef(String transactionRef) {
        this.transactionRef = transactionRef;
    }

    public String getCardLastFour() {
        return cardLastFour;
    }

    public void setCardLastFour(String cardLastFour) {
        this.cardLastFour = cardLastFour;
    }
}
