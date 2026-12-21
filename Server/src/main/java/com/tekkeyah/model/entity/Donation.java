package com.tekkeyah.model.entity;

import com.tekkeyah.pattern.observer.Subject;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Observable;
import java.util.Observer;

/**
 * PATTERNS : FACTORY METHOD (abstract Product, built by a DonationCreator)
 *            OBSERVER (Subject: the donor's User is attached and told when
 *            process() finishes)
 */

@Entity
@Table(name = "donations")
@Inheritance(strategy = InheritanceType.JOINED)
@SuppressWarnings("deprecation")
public abstract class Donation extends Observable implements Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected int donationID;

    protected double amount;

    // UML: # donor: DonorProfile  (many donations -> one donor profile)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "donor_id")
    protected DonorProfile donor;

    // UML: # beneficiary: BeneficiaryProfile  (optional: no beneficiary = general fund)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "beneficiary_id")
    protected BeneficiaryProfile beneficiary;

    // When the gift was made; tax documents are per calendar year.
    @Column(name = "donated_at", nullable = false)
    protected LocalDateTime donatedAt = LocalDateTime.now();

    @OneToOne(mappedBy = "donation", cascade = CascadeType.ALL)
    protected Receipt receipt;

    public Donation() {}

    public Donation(double amount) {
        this.amount = amount;
    }

    public abstract void process();

    public int getDonationID() {
        return donationID;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public Receipt getReceipt() {
        return receipt;
    }

    public void setReceipt(Receipt receipt) {
        this.receipt = receipt;
    }

    public DonorProfile getDonor() {
        return donor;
    }

    public void setDonor(DonorProfile donor) {
        this.donor = donor;
    }

    public BeneficiaryProfile getBeneficiary() {
        return beneficiary;
    }

    /** Use BeneficiaryProfile.receive(d), which links both sides. */
    void setBeneficiary(BeneficiaryProfile beneficiary) {
        this.beneficiary = beneficiary;
    }

    public LocalDateTime getDonatedAt() {
        return donatedAt;
    }

     @Override
     public void attach(Observer o) {
         this.addObserver(o);
     }
     @Override
     public void detach(Observer o) {
        this.deleteObserver(o);
     }
     @Override
     public void notifyObservers(String msg) {
         setChanged();
         super.notifyObservers(msg);
     }

    /** Issues the receipt once; calling it again returns the same receipt. */
    public Receipt generateReceipt() {
        if (receipt == null) {
            receipt = new Receipt(this);
        }
        return receipt;
    }
}
