package com.tekkeyah.model.entity;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.InKindDonationCreator;
import com.tekkeyah.pattern.factory.MealDonationCreator;
import com.tekkeyah.pattern.factory.MonetaryDonationCreator;
import jakarta.persistence.*;

import java.util.Objects;

/**
 * PATTERN : FACTORY METHOD (picks the concrete CREATOR)
 * PART    : DonationType, in the ADMIN SERVICES (lookup tables) box
 *
 * The single place that maps a donation kind to its creator, so the facade
 * never names a concrete creator or donation class. The kind is fixed because
 * code depends on it; the name, description and active flag are the admin's.
 */
@Entity
@Table(name = "donation_types")
public class DonationType extends LookupEntry {

    public static final String MONETARY = "MONETARY";
    public static final String MEAL = "MEAL";
    public static final String IN_KIND = "IN_KIND";

    @Column(nullable = false, unique = true, updatable = false, length = 30)
    private String kind;

    @Column(name = "requires_payment", nullable = false)
    private boolean requiresPayment;

    /** From the diagram; receipts don't read it yet (Receipt has one layout for every type). */
    @Column(name = "receipt_template")
    private String receiptTemplate;

    protected DonationType() {}

    public DonationType(String kind, String name, String description, boolean requiresPayment) {
        super(name, description);
        this.kind = Objects.requireNonNull(kind, "kind is required");
        this.requiresPayment = requiresPayment;
    }

    /** The creator needs the request's values (and the payment, for MONETARY) to build a donation. */
    public DonationCreator getCreator(DonationRequest req, DonationPayment payment) {
        Objects.requireNonNull(req, "request is required");
        return switch (kind) {
            case MONETARY -> new MonetaryDonationCreator(value(req.amount()), payment);
            case MEAL -> new MealDonationCreator(req.mealName(), value(req.mealWeight()), value(req.mealCost()));
            case IN_KIND -> new InKindDonationCreator(req.items(), value(req.estimatedValue()));
            default -> throw new IllegalStateException("no creator for donation type " + kind);
        };
    }

    public String getKind() { return kind; }
    public boolean requiresPayment() { return requiresPayment; }
    public String getReceiptTemplate() { return receiptTemplate; }

    private static double value(Double d) {
        return d == null ? 0 : d;
    }
}
