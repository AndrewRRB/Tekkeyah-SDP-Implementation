package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.CashPayment;
import com.tekkeyah.pattern.strategy.CheckPayment;
import com.tekkeyah.pattern.strategy.PaymentStrategy;
import jakarta.persistence.*;

import java.util.Locale;
import java.util.Objects;

/**
 * PATTERN : STRATEGY (picks the concrete PaymentStrategy)
 * PART    : PaymentMethod, in the ADMIN SERVICES (lookup tables) box
 *
 * Used by donations and event tickets. getStrategy() returns a fresh strategy
 * each time because CardPayment / CashPayment / CheckPayment hold per-payment
 * details.
 */
@Entity
@Table(name = "payment_methods")
public class PaymentMethod extends LookupEntry {

    public static final String CASH = "CASH";
    public static final String CARD = "CARD";
    public static final String CHECK = "CHECK";

    @Column(nullable = false, unique = true, updatable = false, length = 30)
    private String kind;

    @Column(name = "is_online", nullable = false)
    private boolean online;

    /** From the diagram; no charge adds it yet. */
    @Column(name = "processing_fee", nullable = false)
    private double processingFee;

    protected PaymentMethod() {}

    public PaymentMethod(String kind, String name, String description, boolean online) {
        super(name, description);
        this.kind = Objects.requireNonNull(kind, "kind is required");
        this.online = online;
    }

    public PaymentStrategy getStrategy() {
        return switch (kind) {
            case CASH -> new CashPayment();
            case CARD -> new CardPayment();
            case CHECK -> new CheckPayment();
            default -> throw new IllegalStateException("no payment strategy for " + kind);
        };
    }

    /**
     * The kind meant by a request value: the kind itself ("CARD") or the labels
     * the React client shows ("Credit / Debit Card"). Defaults to CARD when absent.
     */
    public static String kindFrom(String value) {
        if (value == null || value.isBlank()) {
            return CARD;
        }
        String v = value.trim().toUpperCase(Locale.ROOT);
        if (v.contains("CARD")) return CARD;
        if (v.contains("CASH")) return CASH;
        if (v.contains("CHECK") || v.contains("CHEQUE")) return CHECK;
        throw new IllegalArgumentException("unknown payment method: " + value);
    }

    public String getKind() { return kind; }
    public boolean isOnline() { return online; }
    public double getProcessingFee() { return processingFee; }
}
