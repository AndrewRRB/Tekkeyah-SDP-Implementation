package com.tekkeyah.model.DTO;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.MonetaryDonation;
import com.tekkeyah.model.entity.Receipt;

import java.time.LocalDateTime;

/**
 * What the API returns for one donation (never the entity itself).
 * Field names follow what the React Giving Hub already reads
 * (receiptNumber, donationType, amount, paymentMethod, timestamp, status).
 * paymentMethod is only known right after the donation is made: Payment keeps
 * its strategy in a @Transient field, so it is null in history.
 */
public record DonationResponse(
        int donationId,
        String receiptNumber,
        String donationType,
        double amount,
        String description,
        String paymentMethod,
        String status,
        String beneficiary,
        LocalDateTime timestamp) {

    public static DonationResponse from(Donation d) {
        Receipt r = d.getReceipt();
        String method = null;
        String status = "COMPLETED";
        if (d instanceof MonetaryDonation m && m.getPayment() != null) {
            status = m.getPayment().getStatus().name();
            if (m.getPayment().getMethod() != null) {
                method = m.getPayment().getMethod().getClass().getSimpleName();
            }
        }
        String beneficiary = d.getBeneficiary() == null ? null : d.getBeneficiary().getUser().getName();
        return new DonationResponse(
                d.getDonationID(),
                r == null ? null : r.getReceiptNumber(),
                d.getDonationType(),
                d.getAmount(),
                d.describe(),
                method,
                status,
                beneficiary,
                d.getDonatedAt());
    }
}
