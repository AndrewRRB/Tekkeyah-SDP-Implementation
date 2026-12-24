package com.tekkeyah.pattern.adapter;

import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * A fake bank for development and tests (SRS 2.6): no internet, no real money.
 * It already has the PaymentGateway shape, so it is not an adapter.
 */
@Component
public class SandboxPaymentGateway implements PaymentGateway {

    /** The one card this bank always declines, so a failed payment can be shown. */
    public static final String DECLINED_TOKEN = "tok_declined";

    @Override
    public String charge(double amount, String cardToken) {
        if (DECLINED_TOKEN.equals(cardToken)) {
            return null;
        }
        return "SBX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
    }

    /** Like a real bank, it cannot refund a charge it is not told about. */
    @Override
    public boolean refund(String transactionRef, double amount) {
        return transactionRef != null;
    }
}
