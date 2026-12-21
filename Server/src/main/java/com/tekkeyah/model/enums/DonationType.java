package com.tekkeyah.model.enums;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.InKindDonationCreator;
import com.tekkeyah.pattern.factory.MealDonationCreator;
import com.tekkeyah.pattern.factory.MonetaryDonationCreator;

import java.util.Objects;

/**
 * ============================================================================
 * PATTERN : FACTORY METHOD (picks the concrete CREATOR)
 * PART    : DonationType, in the ADMIN SERVICES (lookup tables) box
 * ----------------------------------------------------------------------------
 * The single place that maps a donation kind to its creator, so the facade
 * never names a concrete creator or donation class.
 *
 * DIFFERENCE FROM THE DIAGRAM
 *   - The diagram makes DonationType a LookupEntry row (admin-editable). The
 *     lookup-table classes (LookupEntry, LookupTableService) are not in the
 *     code yet, so this is an enum for now. requiresPayment matches the
 *     diagram's attribute. When the lookup tables land, this becomes the row
 *     class and keeps getCreator().
 *   - getCreator() takes the request (and the payment for MONETARY): a
 *     creator with no input cannot build a donation of a given amount.
 * ============================================================================
 */
public enum DonationType {

    MONETARY("Monetary", true),
    MEAL("Meal", false),
    IN_KIND("In-Kind", false);

    private final String label;
    private final boolean requiresPayment;

    DonationType(String label, boolean requiresPayment) {
        this.label = label;
        this.requiresPayment = requiresPayment;
    }

    public DonationCreator getCreator(DonationRequest req, DonationPayment payment) {
        Objects.requireNonNull(req, "request is required");
        return switch (this) {
            case MONETARY -> new MonetaryDonationCreator(value(req.amount()), payment);
            case MEAL -> new MealDonationCreator(req.mealName(), value(req.mealWeight()), value(req.mealCost()));
            case IN_KIND -> new InKindDonationCreator(req.items(), value(req.estimatedValue()));
        };
    }

    public String getLabel() { return label; }

    public boolean requiresPayment() { return requiresPayment; }

    private static double value(Double d) {
        return d == null ? 0 : d;
    }
}
