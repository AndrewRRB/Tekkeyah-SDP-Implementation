package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.template.DocumentGenerator;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * PATTERN : TEMPLATE METHOD (ConcreteClass of DocumentGenerator).
 * One receipt per donation, created by Donation.generateReceipt().
 * Overrides renderBody() (what was given) and renderFooter() (tax-deductible line).
 */
@Entity
@Table(name = "receipts")
public class Receipt extends DocumentGenerator {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int receiptID;

    @OneToOne
    @JoinColumn(name = "donation_id", nullable = false, unique = true)
    private Donation donation;

    protected Receipt() {
        super();
    }

    public Receipt(Donation donation) {
        super("Donation Receipt");
        this.donation = donation;
    }

    /** e.g. TK-000042 (receiptID is assigned on save). */
    public String getReceiptNumber() {
        return String.format("TK-%06d", receiptID);
    }

    @Override
    protected void renderBody(StringBuilder out) {
        out.append("Receipt no.:   ").append(getReceiptNumber()).append('\n')
           .append("Donor:         ").append(nameOf(donation.getDonor() == null ? null : donation.getDonor().getUser())).append('\n')
           .append("Donation type: ").append(donation.getClass().getSimpleName().replace("Donation", "")).append('\n')
           .append("Value:         ").append(String.format("%.2f", donation.getAmount())).append('\n');
        if (donation.getBeneficiary() != null) {
            out.append("Beneficiary:   ").append(nameOf(donation.getBeneficiary().getUser())).append('\n');
        }
    }

    @Override
    protected void renderFooter(StringBuilder out) {
        out.append("----------------------------------------\n")
           .append("This donation is tax-deductible. Keep this receipt for your records.\n");
    }

    private static String nameOf(User u) {
        return u == null ? "-" : u.getName();
    }

    public int getReceiptID() {
        return receiptID;
    }

    public Donation getDonation() {
        return donation;
    }
}
