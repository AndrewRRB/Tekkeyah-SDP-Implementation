package com.tekkeyah.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.util.UUID;

/**
 * ============================================================================
 * PATTERN : FACTORY METHOD (concrete PRODUCT, built by MonetaryDonationCreator)
 * PART    : MonetaryDonation, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * HOW IT CONNECTS
 *   - payment: the DonationPayment (PAYMENTS box) that moved the money. The
 *     facade charges it first; process() refuses to run unless that payment
 *     is COMPLETED, so a gift is never recorded for money that never arrived.
 *   - transactionRefID: the reference printed on the receipt. The bank's own
 *     for a card, one we make up for cash and checks.
 * ============================================================================
 */
@Entity
@Table(name = "monetary_donations")
public class MonetaryDonation extends Donation {

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "payment_id", unique = true)
    private DonationPayment payment;

    @Column(name = "transaction_ref_id")
    private String transactionRefID;

    /** The fundraiser this gift was made to, or null. */
    @ManyToOne
    @JoinColumn(name = "fundraiser_id")
    private Fundraiser fundraiser;

    public MonetaryDonation() {
        super();
    }

    public MonetaryDonation(double amount, DonationPayment payment) {
        super(amount);
        this.payment = payment;
    }

    @Override
    public void process() {
        if (payment == null) {
            throw new IllegalStateException("a monetary donation needs a payment");
        }
        if (payment.getStatus() != PaymentStatus.COMPLETED) {
            throw new IllegalStateException("payment is " + payment.getStatus() + ", donation not recorded");
        }
        if (transactionRefID == null || transactionRefID.isBlank()) {
            transactionRefID = payment.getTransactionRef();
        }
        if (transactionRefID == null) { // cash and checks have no bank reference
            transactionRefID = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        notifyObservers("Thank you! Your donation of " + amount + " was received. Ref: " + transactionRefID);
    }

    @Override
    public String getDonationType() {
        return "Monetary";
    }

    @Override
    public String describe() {
        return "Monetary gift" + (fundraiser == null ? "" : " to " + fundraiser.getTitle())
                + ", transaction " + transactionRefID;
    }

    /** Links both sides: the fundraiser counts the money towards its target. */
    public void giveTo(Fundraiser fundraiser) {
        this.fundraiser = fundraiser;
        fundraiser.recordDonation(amount);
    }

    public DonationPayment getPayment() { return payment; }

    public Fundraiser getFundraiser() { return fundraiser; }

    public String getTransactionRefID() { return transactionRefID; }
}
