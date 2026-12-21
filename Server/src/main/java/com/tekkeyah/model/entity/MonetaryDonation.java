package com.tekkeyah.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "monetary_donations")
public class MonetaryDonation extends Donation {

    // UML: - payment: DonationPayment  (the payment that moved the money)
    @OneToOne(cascade = CascadeType.MERGE)
    @JoinColumn(name = "payment_id", unique = true)
    private DonationPayment payment;

    private String transactionRefID;

    public MonetaryDonation() {
        super();
    }

    public MonetaryDonation(double amount) {
        super(amount);
    }

    public DonationPayment getPayment() {
        return payment;
    }

    public void setPayment(DonationPayment payment) {
        this.payment = payment;
    }

    public String getTransactionRefID() {
        return transactionRefID;
    }

    public void setTransactionRefID(String transactionRefID) {
        this.transactionRefID = transactionRefID;
    }

    @Override
    public void process() {
        // The money must have arrived before the gift is recorded.
        if (payment != null) {
            if (payment.getStatus() != PaymentStatus.COMPLETED) {
                throw new IllegalStateException("payment is " + payment.getStatus() + ", donation not recorded");
            }
            if (transactionRefID == null || transactionRefID.isEmpty()) {
                transactionRefID = "PAY-" + payment.getPaymentID();
            }
        }
        if (this.transactionRefID == null || this.transactionRefID.isEmpty()) {
            this.transactionRefID = "TXN-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        }
        System.out.println("Processing monetary donation of amount: $" + amount + " with Ref ID: " + transactionRefID);
        notifyObservers("Monetary donation of $" + amount + " processed. Ref: " + transactionRefID);
    }
}
