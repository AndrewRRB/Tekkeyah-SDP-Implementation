package com.tekkeyah.model.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OrderColumn;
import jakarta.persistence.Table;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * ============================================================================
 * PATTERN : FACTORY METHOD (concrete PRODUCT, built by InKindDonationCreator)
 * PART    : InKindDonation, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * Goods (blankets, heaters ...). No payment; amount = the donor's estimated
 * value of the goods.
 *
 * DIFFERENCE FROM THE DIAGRAM
 *   itemsDonated is a List stored in its own table instead of String[]:
 *   SQL Server has no array column type, and a list is what JPA maps cleanly.
 * ============================================================================
 */
@Entity
@Table(name = "inkind_donations")
public class InKindDonation extends Donation {

    @ElementCollection
    @CollectionTable(name = "inkind_donation_items", joinColumns = @JoinColumn(name = "donation_id"))
    @OrderColumn(name = "position")
    @Column(name = "item", nullable = false)
    private List<String> itemsDonated = new ArrayList<>();

    public InKindDonation() {
        super();
    }

    public InKindDonation(List<String> itemsDonated, double estimatedValue) {
        super(estimatedValue);
        this.itemsDonated = new ArrayList<>(itemsDonated);
    }

    @Override
    public void process() {
        notifyObservers("Thank you! Your in-kind donation (" + describe() + ") was received.");
    }

    @Override
    public String getDonationType() {
        return "In-Kind";
    }

    @Override
    public String describe() {
        return itemsDonated.isEmpty() ? "No items listed" : String.join(", ", itemsDonated);
    }

    public List<String> getItemsDonated() {
        return Collections.unmodifiableList(itemsDonated);
    }
}
