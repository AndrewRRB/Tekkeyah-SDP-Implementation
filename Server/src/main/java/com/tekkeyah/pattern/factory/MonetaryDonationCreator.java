package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.MonetaryDonation;

public class MonetaryDonationCreator extends DonationCreator {

    private double amount;
    private DonationPayment payment;

    public MonetaryDonationCreator() {
        super();
    }

    public MonetaryDonationCreator(double amount) {
        super();
        this.amount = amount;
    }

    /** The payment is charged first (DonationPaymentCreator); the donation links to it. */
    public MonetaryDonationCreator(double amount, DonationPayment payment) {
        this(amount);
        this.payment = payment;
    }

    @Override
    public Donation createDonation() {
        MonetaryDonation donation = new MonetaryDonation();
        donation.setAmount(this.amount);
        donation.setPayment(this.payment);
        return donation;
    }
}
