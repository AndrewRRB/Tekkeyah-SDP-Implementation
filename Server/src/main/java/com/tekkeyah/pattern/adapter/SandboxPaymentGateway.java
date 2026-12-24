package com.tekkeyah.pattern.adapter;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.UUID;

/** Development and test stand-in for a real gateway (SRS 2.6). No money moves. */
@Component
@ConditionalOnProperty(name = "payment.gateway", havingValue = "sandbox", matchIfMissing = true)
public class SandboxPaymentGateway implements PaymentGateway {

    private static final String PREFIX = "SBX-";

    @Override
    public String charge(double amount, String cardToken) {
        if (!(amount > 0) || cardToken == null || cardToken.equals(DECLINED_CARD)) {
            return null;
        }
        return PREFIX + UUID.randomUUID().toString().substring(0, 12).toUpperCase();
    }

    @Override
    public boolean refund(String transactionRef, double amount) {
        return amount > 0 && transactionRef != null && transactionRef.startsWith(PREFIX);
    }
}
