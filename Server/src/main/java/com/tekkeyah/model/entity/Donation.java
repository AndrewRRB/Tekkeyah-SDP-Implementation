package com.tekkeyah.model.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import com.tekkeyah.pattern.observer.ObservableSupport;
import com.tekkeyah.pattern.observer.Subject;
import jakarta.persistence.Transient;

import java.time.LocalDateTime;
import java.util.Observer;

/**
 * ============================================================================
 * PATTERNS : FACTORY METHOD (this class is the abstract PRODUCT)
 *            OBSERVER (this class is a SUBJECT)
 * PART     : Donation{abstract}, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   One gift from a donor. The concrete kinds are MonetaryDonation,
 *   MealDonation and InKindDonation; only a DonationCreator subclass ever
 *   writes "new XxxDonation()", so nothing else depends on the concrete types.
 *
 * OBSERVER
 *   Observers are java.util.Observer (User). The subject bookkeeping is an
 *   ObservableSupport held in a @Transient field, not a superclass (extending
 *   Observable breaks Spring Data on JDK 17+; see ObservableSupport).
 *   The creator attaches the donor's User before process() runs, and
 *   process() calls notifyObservers(msg), so the donor is told through their
 *   own NotificationStrategy (Email / SMS / WhatsApp ...).
 *
 * HOW IT CONNECTS
 *   - DonorProfile  1 ---- 0..* Donation   (donor, required)
 *   - BeneficiaryProfile 0..1 -- 0..* Donation (beneficiary, optional:
 *     a gift to the general fund has none)
 *   - Receipt       generated once by generateReceipt() (Template Method doc)
 *
 * ADDED BEYOND THE DIAGRAM
 *   donatedAt: a tax document is per year and history is sorted by date, and
 *   neither is possible without a timestamp on the donation.
 * ============================================================================
 */
@Entity
@Table(name = "donations")
@Inheritance(strategy = InheritanceType.JOINED)
@SuppressWarnings("deprecation")
public abstract class Donation implements Subject {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "donation_id")
    protected int donationID;

    @Column(name = "amount", nullable = false)
    protected double amount;

    @Column(name = "donated_at", nullable = false)
    protected LocalDateTime donatedAt = LocalDateTime.now();

    @ManyToOne(optional = false)
    @JoinColumn(name = "donor_id", nullable = false)
    protected DonorProfile donor;

    @ManyToOne
    @JoinColumn(name = "beneficiary_id")
    protected BeneficiaryProfile beneficiary;

    @OneToOne(mappedBy = "donation", cascade = CascadeType.ALL, orphanRemoval = true)
    protected Receipt receipt;

    @Transient
    private final transient ObservableSupport observers = new ObservableSupport(this);

    protected Donation() {}

    protected Donation(double amount) {
        this.amount = amount;
    }

    /** Each kind finishes its own gift (charge confirmed, meal logged ...) and notifies. */
    public abstract void process();

    /** Display name used on receipts and in API responses. */
    public abstract String getDonationType();

    /** One line describing what was given, printed on the receipt. */
    public abstract String describe();

    /**
     * Creates the receipt the first time and returns the same one afterwards,
     * so calling it twice never issues two receipts for one gift.
     */
    public Receipt generateReceipt() {
        if (receipt == null) {
            receipt = new Receipt(this);
        }
        return receipt;
    }

    // ----------------------------- OBSERVER --------------------------------

    @Override
    public void attach(Observer o) {
        observers.addObserver(o);
    }

    @Override
    public void detach(Observer o) {
        observers.deleteObserver(o);
    }

    @Override
    public void notifyObservers(String msg) {
        observers.publish(msg);
    }

    // --------------------------- GETTERS / SETTERS -------------------------

    public int getDonationID() { return donationID; }

    public double getAmount() { return amount; }

    public void setAmount(double amount) { this.amount = amount; }

    public LocalDateTime getDonatedAt() { return donatedAt; }

    public DonorProfile getDonor() { return donor; }

    /** Package-private: only DonorProfile.donate() links a donor. */
    void setDonor(DonorProfile donor) { this.donor = donor; }

    public BeneficiaryProfile getBeneficiary() { return beneficiary; }

    /** Package-private: only BeneficiaryProfile.receive() links a beneficiary. */
    void setBeneficiary(BeneficiaryProfile beneficiary) { this.beneficiary = beneficiary; }

    public Receipt getReceipt() { return receipt; }
}
