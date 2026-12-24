package com.tekkeyah.config;

import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.repository.DonationTypeRepository;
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

    public LookupSeeder(DonationTypeRepository donationTypes) {
        this.donationTypes = donationTypes;
    }

    @Override
    public void run(ApplicationArguments args) {
        List.of(new DonationType(DonationType.MONETARY, "Monetary", "Money, paid when donating", true),
                new DonationType(DonationType.MEAL, "Meal", "Prepared food for the kitchens", false),
                new DonationType(DonationType.IN_KIND, "In-Kind", "Goods and supplies", false))
            .stream().filter(t -> !donationTypes.existsByKind(t.getKind())).forEach(donationTypes::save);
    }
}
