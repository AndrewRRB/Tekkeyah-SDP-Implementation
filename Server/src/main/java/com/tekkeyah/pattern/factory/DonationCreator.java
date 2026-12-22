package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Donation;

import java.util.Observer;

/**
 * ============================================================================
 * PATTERN : FACTORY METHOD (this class is the abstract CREATOR)
 * PART    : DonationCreator{abstract}, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * makeDonation() is the fixed flow from the diagram's note:
 *     Donation d = createDonation();   <- the factory method (subclass decides)
 *     d.attach(observer);
 *     d.process();
 *     d.generateReceipt();
 *     return d;
 * Concrete creators: MonetaryDonationCreator, MealDonationCreator,
 * InKindDonationCreator. Each carries the data its product needs, so a new
 * creator is made per donation (they are not shared Spring beans).
 *
 * ADDED BEYOND THE DIAGRAM
 *   observer + setObserver(): the diagram's note uses "observer" but the
 *   class box never declares where it comes from.
 * ============================================================================
 */
@SuppressWarnings("deprecation")
public abstract class DonationCreator {

    private Observer observer;

    protected DonationCreator() {}

    public void setObserver(Observer observer) {
        this.observer = observer;
    }

    /** The factory method. */
    public abstract Donation createDonation();

    public Donation makeDonation() {
        Donation d = createDonation();
        if (observer != null) {
            d.attach(observer);
        }
        d.process();
        d.generateReceipt();
        return d;
    }
}
