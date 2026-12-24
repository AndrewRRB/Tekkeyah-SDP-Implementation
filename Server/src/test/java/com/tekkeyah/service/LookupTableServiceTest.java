package com.tekkeyah.service;

import com.tekkeyah.exception.DuplicateResourceException;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.model.lookup.City;
import com.tekkeyah.model.lookup.EventType;
import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.model.lookup.LookupType;
import com.tekkeyah.model.lookup.PaymentMethod;
import com.tekkeyah.pattern.strategy.CardPayment;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The lookup tables themselves, on H2. Each test is rolled back. */
@SpringBootTest
@Transactional
class LookupTableServiceTest {

    @Autowired private LookupTableService service;
    @Autowired private UserService users;

    private LookupEntry named(String type, String name) {
        return service.findAll(type, true).stream().filter(e -> e.getName().equals(name)).findFirst().orElseThrow();
    }

    private boolean listed(String type, String name, boolean includeInactive) {
        return service.findAll(type, includeInactive).stream().anyMatch(e -> e.getName().equals(name));
    }

    @Test
    void everyTableStartsWithValues() {
        for (LookupType type : LookupType.values()) {
            assertFalse(service.findAll(type.name(), false).isEmpty(), type.name());
        }
    }

    @Test
    void inactiveEntriesAreOnlyListedForTheAdmin() {
        LookupEntry giza = named("CITY", "Giza");
        giza.deactivate();
        service.save(giza);
        assertFalse(listed("CITY", "Giza", false));
        assertTrue(listed("CITY", "Giza", true));
    }

    @Test
    void removedEntryDisappearsAndRestoreBringsItBack() {
        LookupEntry giza = named("CITY", "Giza");
        assertTrue(service.remove(giza));
        assertFalse(listed("CITY", "Giza", true));
        service.restore(giza);
        assertTrue(listed("CITY", "Giza", false));
    }

    @Test
    void entryThatSavedRecordsUseIsNotRemoved() {
        users.createUser("Sms User", "sms" + System.nanoTime() + "@example.com", "+20", "01001234567",
                NotificationChannel.SMS);
        LookupEntry sms = named("NOTIFICATION_CHANNEL", "SMS");
        assertFalse(service.remove(sms));
        assertTrue(sms.isInUse());
        assertTrue(listed("NOTIFICATION_CHANNEL", "SMS", false));
    }

    @Test
    void everyTableCanAnswerWhetherAnEntryIsInUse() {
        for (LookupType type : LookupType.values()) {
            service.findAll(type.name(), true).forEach(service::remove); // must not throw
        }
    }

    @Test
    void namesAreUniquePerTable() {
        assertThrows(DuplicateResourceException.class, () -> service.save(new City("giza", "", "Giza", 30, 31)));
        service.save(new EventType("Giza", "", "OUTREACH", false, 10)); // another table, so allowed
    }

    @Test
    void formValuesAreChecked() {
        assertThrows(IllegalArgumentException.class,
                () -> LookupType.CITY.create("Aswan", "", Map.of("governorate", "Aswan", "latitude", "north", "longitude", "32")));
        assertThrows(IllegalArgumentException.class,
                () -> LookupType.EVENT_TYPE.create("Party", "", Map.of("kind", "PARTY", "defaultCapacity", "5")));
        assertThrows(IllegalArgumentException.class, () -> LookupType.from("PLANETS"));
    }

    @Test
    void valuesKeepTheirBehaviour() {
        assertInstanceOf(CardPayment.class, ((PaymentMethod) named("PAYMENT_METHOD", "Credit or debit card")).getStrategy());
        double km = ((City) named("CITY", "Cairo")).distanceTo((City) named("CITY", "Alexandria"));
        assertEquals(180, km, 10);
    }
}
