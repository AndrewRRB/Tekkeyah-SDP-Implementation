package com.tekkeyah.config;

import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.entity.PaymentMethod;
import com.tekkeyah.repository.DonationTypeRepository;
import com.tekkeyah.repository.PaymentMethodRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Adds the lookup rows the code relies on when they are missing. Rows that
 * exist are left alone, so an admin's rename or deactivation survives a restart.
 */
@Component
public class LookupSeeder implements ApplicationRunner {

    private final DonationTypeRepository donationTypes;
    private final PaymentMethodRepository paymentMethods;

    public LookupSeeder(DonationTypeRepository donationTypes, PaymentMethodRepository paymentMethods) {
        this.donationTypes = donationTypes;
        this.paymentMethods = paymentMethods;
    }

    @Override
    public void run(ApplicationArguments args) {
        List.of(new DonationType(DonationType.MONETARY, "Monetary", "Money, paid when donating", true),
                new DonationType(DonationType.MEAL, "Meal", "Prepared food for the kitchens", false),
                new DonationType(DonationType.IN_KIND, "In-Kind", "Goods and supplies", false))
            .stream().filter(t -> !donationTypes.existsByKind(t.getKind())).forEach(donationTypes::save);

        List.of(new PaymentMethod(PaymentMethod.CARD, "Credit / Debit Card", "Visa, Mastercard, Amex", true),
                new PaymentMethod(PaymentMethod.CASH, "Cash Payment", "At a branch or courier pickup", false),
                new PaymentMethod(PaymentMethod.CHECK, "Check", "Bank check", false))
            .stream().filter(m -> !paymentMethods.existsByKind(m.getKind())).forEach(paymentMethods::save);
    }
}
