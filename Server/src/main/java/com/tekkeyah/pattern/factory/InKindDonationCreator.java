package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.InKindDonation;

import java.util.List;

/** FACTORY METHOD - concrete creator for InKindDonation. */
public class InKindDonationCreator extends DonationCreator {

    private final List<String> itemsDonated;
    private final double estimatedValue;

    public InKindDonationCreator(List<String> itemsDonated, double estimatedValue) {
        if (itemsDonated == null || itemsDonated.stream().allMatch(i -> i == null || i.isBlank())) {
            throw new IllegalArgumentException("at least one item is required");
        }
        if (estimatedValue < 0) {
            throw new IllegalArgumentException("estimatedValue must not be negative");
        }
        this.itemsDonated = itemsDonated.stream()
                .filter(i -> i != null && !i.isBlank())
                .map(String::trim)
                .toList();
        this.estimatedValue = estimatedValue;
    }

    @Override
    public Donation createDonation() {
        return new InKindDonation(itemsDonated, estimatedValue);
    }
}
