package com.tekkeyah.model.lookup;

import com.tekkeyah.pattern.strategy.PaymentStrategy;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashMap;
import java.util.Map;

/** Lookup table: payment methods. The kind decides the STRATEGY, through the existing enum. */
@Entity
@Table(name = "payment_methods")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class PaymentMethod extends LookupEntry {

    private String kind;
    private boolean online;
    private double processingFee;

    protected PaymentMethod() {}

    public PaymentMethod(String name, String description, String kind, boolean online, double processingFee) {
        super(name, description);
        if (processingFee < 0) {
            throw new IllegalArgumentException("processing fee must not be negative");
        }
        this.kind = kind;
        this.online = online;
        this.processingFee = processingFee;
    }

    public PaymentStrategy getStrategy() {
        return com.tekkeyah.model.enums.PaymentMethod.valueOf(kind).getStrategy();
    }

    @Override
    public LookupType getType() { return LookupType.PAYMENT_METHOD; }

    @Override
    public String getKind() { return kind; }

    @Override
    public Map<String, Object> getDetails() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("kind", kind);
        details.put("online", online);
        details.put("processingFee", processingFee);
        return details;
    }

    public boolean isOnline() { return online; }

    public double getProcessingFee() { return processingFee; }
}
