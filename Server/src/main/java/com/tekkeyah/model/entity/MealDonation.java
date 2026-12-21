package com.tekkeyah.model.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : FACTORY METHOD (concrete PRODUCT, built by MealDonationCreator)
 * PART    : MealDonation, in the DONATIONS box of the diagram
 * ----------------------------------------------------------------------------
 * Food handed to the kitchen. No payment is taken (DonationType.MEAL does not
 * require one); amount = mealCost so the donor's total and the tax document
 * count the value of the food.
 * name is kept from the first donation branch (not in the diagram).
 * ============================================================================
 */
@Entity
@Table(name = "meal_donations")
public class MealDonation extends Donation {

    @Column(name = "name")
    private String name;

    @Column(name = "meal_weight")
    private double mealWeight;

    @Column(name = "meal_cost")
    private double mealCost;

    public MealDonation() {
        super();
    }

    public MealDonation(String name, double mealWeight, double mealCost) {
        super(mealCost);
        this.name = name;
        this.mealWeight = mealWeight;
        this.mealCost = mealCost;
    }

    @Override
    public void process() {
        notifyObservers("Thank you! Your meal donation (" + describe() + ") was logged by the kitchen.");
    }

    @Override
    public String getDonationType() {
        return "Meal";
    }

    @Override
    public String describe() {
        String label = (name == null || name.isBlank()) ? "Meals" : name;
        return label + ", " + mealWeight + " kg";
    }

    public String getName() { return name; }

    public double getMealWeight() { return mealWeight; }

    public double getMealCost() { return mealCost; }
}
