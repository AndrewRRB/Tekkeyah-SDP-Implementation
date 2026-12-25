package com.tekkeyah.service;

import com.tekkeyah.config.LookupSeeder;
import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.enums.DonationType;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.lookup.LookupEntry;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** The donation_types rows, and the donation facade that checks them. H2, rolled back. */
@SpringBootTest
@Transactional
class DonationTypeLookupTest {

    @Autowired private LookupTableService lookups;
    @Autowired private LookupSeeder seeder;
    @Autowired private DonationServiceFacade donations;
    @Autowired private UserService users;
    @Autowired private EntityManager em;

    private LookupEntry row(DonationType type) {
        return lookups.findAll("DONATION_TYPE", true).stream()
                .filter(e -> type.name().equals(e.getKind())).findFirst().orElseThrow();
    }

    @Test
    void starterRowsKeepAdminChangesOnRestart() {
        int rows = lookups.findAll("DONATION_TYPE", true).size();
        assertEquals(DonationType.values().length, rows);

        LookupEntry meal = row(DonationType.MEAL);
        meal.rename("Hot meals");
        meal.deactivate();
        lookups.save(meal);
        em.clear();
        seeder.run(null); // what a restart does

        LookupEntry reloaded = row(DonationType.MEAL);
        assertEquals(rows, lookups.findAll("DONATION_TYPE", true).size());
        assertEquals("Hot meals", reloaded.getName());
        assertFalse(reloaded.isActive());
    }

    @Test
    void deactivatedTypeCannotBeUsedUntilReactivated() {
        int donor = users.createUser("Lookup Lina", "lina" + System.nanoTime() + "@example.com", "+20", "01001234567",
                NotificationChannel.EMAIL).id();
        DonationRequest blankets = new DonationRequest(donor, null, null, null, null, null, null,
                List.of("Blanket"), 10.0, null, null, null);

        LookupEntry inKind = row(DonationType.IN_KIND);
        inKind.deactivate();
        lookups.save(inKind);
        assertThrows(IllegalStateException.class, () -> donations.donate(users, DonationType.IN_KIND, blankets));
        assertTrue(donations.getHistory(users, donor).isEmpty());

        inKind.activate();
        lookups.save(inKind);
        assertEquals(10.0, donations.donate(users, DonationType.IN_KIND, blankets).amount());
    }
}
