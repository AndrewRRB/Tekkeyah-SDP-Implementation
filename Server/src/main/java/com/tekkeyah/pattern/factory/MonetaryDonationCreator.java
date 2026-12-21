package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.MonetaryDonation;

/**
 * FACTORY METHOD - concrete creator for MonetaryDonation.
 * The payment is charged before this creator is built (by the facade, through
 * DonationPaymentCreator), so createDonation() only wraps the finished payment.
 */
public class MonetaryDonationCreator extends DonationCreator {

    private final double amount;
    private final DonationPayment payment;

    public MonetaryDonationCreator(double amount, DonationPayment payment) {
        if (!(amount > 0)) {
            throw new IllegalArgumentException("amount must be greater than 0");
        }
        if (payment == null) {
            throw new IllegalArgumentException("a monetary donation needs a payment");
        }
        this.amount = amount;
        this.payment = payment;
    }

    @Override
    public Donation createDonation() {
        return new MonetaryDonation(amount, payment);
    }
}
