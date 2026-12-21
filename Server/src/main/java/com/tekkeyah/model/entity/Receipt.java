package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.template.DocumentGenerator;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : TEMPLATE METHOD (ConcreteClass of DocumentGenerator)
 * PART    : Receipt, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * One receipt per donation, created by Donation.generateReceipt().
 * Overrides only the steps that differ: renderBody() (what was given) and
 * renderFooter() (the tax-deductible line). Header and export are inherited.
 * ============================================================================
 */
@Entity
@Table(name = "receipts")
public class Receipt extends DocumentGenerator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "receipt_id")
    private int receiptID;

    @OneToOne(optional = false)
    @JoinColumn(name = "donation_id", nullable = false, unique = true)
    private Donation donation;

    protected Receipt() {
        super();
    }

    Receipt(Donation donation) {
        super("Donation Receipt");
        this.donation = donation;
    }

    /** Human-friendly number, e.g. TK-2026-0042 (receiptID is set on save). */
    public String getReceiptNumber() {
        return String.format("TK-%d-%04d", issuedAt.getYear(), receiptID);
    }

    @Override
    protected void renderBody(StringBuilder out) {
        out.append("Receipt no.:   ").append(getReceiptNumber()).append('\n')
           .append("Donor:         ").append(donorName()).append('\n')
           .append("Donation type: ").append(donation.getDonationType()).append('\n')
           .append("Details:       ").append(donation.describe()).append('\n')
           .append("Value:         ").append(String.format("%.2f", donation.getAmount())).append('\n');
        if (donation.getBeneficiary() != null) {
            out.append("Beneficiary:   ").append(donation.getBeneficiary().getUser().getName()).append('\n');
        }
    }

    @Override
    protected void renderFooter(StringBuilder out) {
        out.append("----------------------------------------\n")
           .append("This donation is tax-deductible. Keep this receipt for your records.\n");
    }

    private String donorName() {
        DonorProfile donor = donation.getDonor();
        return (donor == null || donor.getUser() == null) ? "-" : donor.getUser().getName();
    }

    public int getReceiptID() { return receiptID; }

    public Donation getDonation() { return donation; }
}
