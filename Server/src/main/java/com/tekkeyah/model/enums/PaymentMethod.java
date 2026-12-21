package com.tekkeyah.model.enums;

import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.CashPayment;
import com.tekkeyah.pattern.strategy.CheckPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;

import java.util.Locale;

/**
 * ============================================================================
 * PATTERN : STRATEGY (picks the concrete PaymentStrategy)
 * PART    : PaymentMethod, in the ADMIN SERVICES (lookup tables) box
 * ----------------------------------------------------------------------------
 * Same idea as DonationType: the diagram's lookup row with getStrategy(),
 * kept as an enum until the lookup-table classes exist. A fresh strategy is
 * returned each time because CardPayment / CashPayment / CheckPayment hold
 * per-payment details.
 * ============================================================================
 */
public enum PaymentMethod {

    CASH, CARD, CHECK;

    public PaymentStrategy getStrategy() {
        return switch (this) {
            case CASH -> new CashPayment();
            case CARD -> new CardPayment();
            case CHECK -> new CheckPayment();
        };
    }

    /**
     * Accepts the enum name ("CARD") and the labels the React client sends
     * ("Credit / Debit Card", "Cash Payment"). Defaults to CARD when absent.
     */
    public static PaymentMethod from(String value) {
        if (value == null || value.isBlank()) {
            return CARD;
        }
        String v = value.trim().toUpperCase(Locale.ROOT);
        if (v.contains("CARD")) return CARD;
        if (v.contains("CASH")) return CASH;
        if (v.contains("CHECK") || v.contains("CHEQUE")) return CHECK;
        throw new IllegalArgumentException("unknown payment method: " + value);
    }
}
