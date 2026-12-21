package com.tekkeyah.pattern.factory;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.MealDonation;

/** FACTORY METHOD - concrete creator for MealDonation. */
public class MealDonationCreator extends DonationCreator {

    private final String name;
    private final double mealWeight;
    private final double mealCost;

    public MealDonationCreator(String name, double mealWeight, double mealCost) {
        if (!(mealWeight > 0)) {
            throw new IllegalArgumentException("mealWeight must be greater than 0");
        }
        if (mealCost < 0) {
            throw new IllegalArgumentException("mealCost must not be negative");
        }
        this.name = name;
        this.mealWeight = mealWeight;
        this.mealCost = mealCost;
    }

    @Override
    public Donation createDonation() {
        return new MealDonation(name, mealWeight, mealCost);
    }
}
