package com.tekkeyah.service;

import com.tekkeyah.config.LookupSeeder;
import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.repository.DonationTypeRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** DonationType as database rows, and the donation facade that reads them. H2, rolled back. */
@SpringBootTest
@Transactional
class DonationTypeLookupTest {

    @Autowired private LookupTableService lookups;
    @Autowired private LookupSeeder seeder;
    @Autowired private DonationTypeRepository donationTypes;
    @Autowired private DonationServiceFacade donations;
    @Autowired private UserService users;
    @Autowired private EntityManager em;

    @Test
    void starterRowsExistAndKeepAdminChangesOnRestart() {
        assertEquals(3, donationTypes.count());
        assertTrue(lookups.donationType(DonationType.MONETARY).requiresPayment());
        assertFalse(lookups.donationType(DonationType.IN_KIND).requiresPayment());

        DonationType meal = lookups.donationType(DonationType.MEAL);
        meal.rename("Hot meals");
        meal.deactivate();
        em.flush();
        em.clear();
        seeder.run(null); // what a restart does

        DonationType reloaded = donationTypes.findByKind(DonationType.MEAL).orElseThrow();
        assertEquals(3, donationTypes.count());
        assertEquals("Hot meals", reloaded.getName());
        assertFalse(reloaded.isActive());
    }

    @Test
    void deactivatedTypeCannotBeUsedUntilReactivated() {
        int donor = users.createUser("Lookup Lina", "lina" + System.nanoTime() + "@example.com", "+20", "01001234567",
                NotificationChannel.EMAIL).id();
        DonationRequest blankets = new DonationRequest(donor, null, null, null, null, null, null,
                List.of("Blanket"), 10.0);

        DonationType inKind = lookups.donationType(DonationType.IN_KIND);
        inKind.deactivate();
        assertThrows(IllegalStateException.class, () -> donations.donate(DonationType.IN_KIND, blankets));
        assertTrue(donations.getHistory(donor).isEmpty());

        inKind.activate();
        assertEquals(10.0, donations.donate(DonationType.IN_KIND, blankets).amount());
    }
}
