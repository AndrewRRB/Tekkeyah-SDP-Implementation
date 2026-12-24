package com.tekkeyah.service;

import com.tekkeyah.config.LookupSeeder;
import com.tekkeyah.model.DTO.CreateEventRequest;
import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.entity.PaymentMethod;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.TicketPayment;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.pattern.facade.EventServiceFacade;
import com.tekkeyah.pattern.strategy.CashPayment;
import com.tekkeyah.repository.DonationTypeRepository;
import com.tekkeyah.repository.PaymentMethodRepository;
import com.tekkeyah.repository.TicketPaymentRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** DonationType and PaymentMethod as database rows, and the two facades that use them. H2, rolled back. */
@SpringBootTest
@Transactional
class LookupTableTest {

    @Autowired private LookupTableService lookups;
    @Autowired private LookupSeeder seeder;
    @Autowired private DonationTypeRepository donationTypes;
    @Autowired private PaymentMethodRepository paymentMethods;
    @Autowired private DonationServiceFacade donations;
    @Autowired private EventServiceFacade events;
    @Autowired private TicketPaymentRepository ticketPayments;
    @Autowired private UserService users;
    @Autowired private EntityManager em;

    private int newUser() {
        return users.createUser("Lookup Lina", "lina" + System.nanoTime() + "@example.com", "+20", "01001234567",
                NotificationChannel.EMAIL).id();
    }

    private static DonationRequest money(int donorId, String method) {
        return new DonationRequest(donorId, null, 40.0, method, null, null, null, null, null);
    }

    @Test
    void starterRowsExistAndKeepAdminChangesOnRestart() {
        assertEquals(3, donationTypes.count());
        assertEquals(3, paymentMethods.count());
        assertTrue(lookups.donationType(DonationType.MONETARY).requiresPayment());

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
    void deactivatedRowsCannotBeUsedUntilReactivated() {
        int donor = newUser();
        PaymentMethod cash = lookups.paymentMethod("CASH");
        cash.deactivate();
        assertThrows(IllegalStateException.class, () -> donations.donate(DonationType.MONETARY, money(donor, "CASH")));
        cash.activate();
        assertEquals("CashPayment", donations.donate(DonationType.MONETARY, money(donor, "CASH")).paymentMethod());

        lookups.donationType(DonationType.IN_KIND).deactivate();
        assertThrows(IllegalStateException.class, () -> donations.donate(DonationType.IN_KIND,
                new DonationRequest(donor, null, null, null, null, null, null, List.of("Blanket"), 10.0)));
    }

    @Test
    void unknownPaymentMethodIsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> lookups.paymentMethod("bitcoin"));
    }

    @Test
    void historyStillShowsThePaymentMethodAfterReloading() {
        int donor = newUser();
        donations.donate(DonationType.MONETARY, money(donor, "CHECK"));
        em.flush();
        em.clear();
        assertEquals("CheckPayment", donations.getHistory(donor).get(0).paymentMethod());
    }

    private int newEvent() {
        LocalDateTime start = LocalDateTime.now().plusDays(7);
        return events.scheduleEvent(new CreateEventRequest("WORKSHOP", "Cooking class", null, start,
                start.plusHours(2), 10, 25, 0, null, "Cooking", "Chef Amal")).id();
    }

    @Test
    void cardTicketIsRefundedThroughTheGatewayAfterReloading() {
        int event = newEvent();
        int payer = newUser();
        events.registerForEvent(event, payer, "CARD");
        em.flush();
        em.clear();

        TicketPayment paid = ticketPayments.findAll().stream()
                .filter(p -> p.getParticularEvent().getEventID() == event).findFirst().orElseThrow();
        assertTrue(paid.getTransactionRef().startsWith("SBX-"));
        assertSame(paid.getCompletedState().getStatus(), paid.getStatus());

        events.cancelRegistration(event, payer);
        em.flush();
        em.clear();
        TicketPayment reloaded = ticketPayments.findById(paid.getPaymentID()).orElseThrow();
        assertEquals(PaymentStatus.REFUNDED, reloaded.getStatus());
        assertThrows(IllegalStateException.class, reloaded::refund); // the state came back too
    }

    @Test
    void eventTicketUsesThePaymentMethodRowToPayAndRefund() {
        int event = newEvent();
        int payer = newUser();
        events.registerForEvent(event, payer, "CASH");
        em.flush();
        em.clear();

        TicketPayment paid = ticketPayments.findAll().stream()
                .filter(p -> p.getParticularEvent().getEventID() == event).findFirst().orElseThrow();
        assertEquals(PaymentStatus.COMPLETED, paid.getStatus());
        assertInstanceOf(CashPayment.class, paid.getPaymentMethod().getStrategy());

        events.cancelRegistration(event, payer);
        assertEquals(PaymentStatus.REFUNDED, paid.getStatus());
    }
}
