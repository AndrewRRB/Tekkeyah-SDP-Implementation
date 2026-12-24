package com.tekkeyah.model;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.DonationType;
import com.tekkeyah.model.entity.DonorProfile;
import com.tekkeyah.model.entity.InKindDonation;
import com.tekkeyah.model.entity.MealDonation;
import com.tekkeyah.model.entity.MonetaryDonation;
import com.tekkeyah.model.entity.PaymentMethod;
import com.tekkeyah.model.entity.Receipt;
import com.tekkeyah.model.entity.TaxDocument;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.InKindDonationCreator;
import com.tekkeyah.pattern.factory.MealDonationCreator;
import com.tekkeyah.pattern.factory.MonetaryDonationCreator;
import com.tekkeyah.pattern.observer.Subject;
import com.tekkeyah.pattern.adapter.SandboxPaymentGateway;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.CashPayment;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Observer;

import static org.junit.jupiter.api.Assertions.*;

@SuppressWarnings("deprecation")
class DonationTest {

    private static DonationPayment paidPayment(double amount) {
        CardPayment card = new CardPayment("4242");
        card.setGateway(new SandboxPaymentGateway());
        DonationPayment p = new DonationPayment(amount, card);
        p.process();
        return p;
    }

    private static DonorProfile donor(String name) {
        return new User(name, name.toLowerCase() + "@example.com", null, null).becomeDonor();
    }

    private static DonationType type(String kind, boolean requiresPayment) {
        return new DonationType(kind, kind, null, requiresPayment);
    }

    // ---------------------------- Factory Method ---------------------------

    @Test
    void eachCreatorBuildsItsOwnProduct() {
        assertInstanceOf(MonetaryDonation.class, new MonetaryDonationCreator(50, paidPayment(50)).createDonation());
        assertInstanceOf(MealDonation.class, new MealDonationCreator("Rice", 10, 120).createDonation());
        assertInstanceOf(InKindDonation.class, new InKindDonationCreator(List.of("Blanket"), 300).createDonation());
    }

    @Test
    void donationTypePicksTheMatchingCreator() {
        DonationRequest req = new DonationRequest(1, null, 75.0, "CARD", "Soup", 4.0, 60.0, List.of("Heater"), 90.0);
        assertInstanceOf(MonetaryDonationCreator.class, type(DonationType.MONETARY, true).getCreator(req, paidPayment(75)));
        assertInstanceOf(MealDonationCreator.class, type(DonationType.MEAL, false).getCreator(req, null));
        assertInstanceOf(InKindDonationCreator.class, type(DonationType.IN_KIND, false).getCreator(req, null));
        assertThrows(IllegalStateException.class, () -> type("CRYPTO", false).getCreator(req, null));
    }

    @Test
    void makeDonationAttachesProcessesAndIssuesOneReceipt() {
        List<String> messages = new ArrayList<>();
        Observer spy = (source, msg) -> messages.add(String.valueOf(msg));

        DonationCreator creator = new MealDonationCreator("Lamb & rice", 12.5, 350);
        creator.setObserver(spy);
        Donation d = creator.makeDonation();

        assertEquals(1, messages.size(), "process() notifies the attached observer once");
        assertTrue(messages.get(0).contains("Lamb & rice"));
        Receipt first = d.getReceipt();
        assertNotNull(first);
        assertSame(first, d.generateReceipt(), "a second call must not issue a second receipt");
    }

    @Test
    void donationIsASubjectAndDetachStopsNotifications() {
        List<String> messages = new ArrayList<>();
        Observer spy = (source, msg) -> messages.add(String.valueOf(msg));
        Donation d = new MealDonationCreator("Bread", 2, 20).createDonation();

        assertInstanceOf(Subject.class, d);
        d.attach(spy);
        d.notifyObservers("first");
        d.detach(spy);
        d.notifyObservers("second");

        assertEquals(List.of("first"), messages);
    }

    @Test
    void creatorsRejectInvalidInput() {
        assertThrows(IllegalArgumentException.class, () -> new MonetaryDonationCreator(0, paidPayment(1)));
        assertThrows(IllegalArgumentException.class, () -> new MonetaryDonationCreator(10, null));
        assertThrows(IllegalArgumentException.class, () -> new MealDonationCreator("x", 0, 10));
        assertThrows(IllegalArgumentException.class, () -> new InKindDonationCreator(List.of(" "), 10));
    }

    @Test
    void monetaryDonationRefusesAnUnpaidPayment() {
        DonationPayment declined = new DonationPayment(-5, new CashPayment("desk"));
        declined.process(); // CashPayment refuses amount <= 0 -> FAILED
        Donation d = new MonetaryDonationCreator(5, declined).createDonation();
        assertThrows(IllegalStateException.class, d::process);
    }

    // ------------------------------- Donor ---------------------------------

    @Test
    void donorProfileLinksDonationAndKeepsTotal() {
        DonorProfile donor = donor("Mona");
        Donation a = donor.donate(new MonetaryDonationCreator(100, paidPayment(100)));
        donor.donate(new InKindDonationCreator(List.of("Blanket", "Heater"), 250));

        assertSame(donor, a.getDonor());
        assertEquals(2, donor.getDonations().size());
        assertEquals(2, donor.getReceipts().size());
        assertEquals(350, donor.getTotalDonated(), 1e-9);
    }

    // --------------------------- Template Method ---------------------------

    @Test
    void receiptFollowsTheTemplateOrder() {
        DonorProfile donor = donor("Omar");
        Donation d = donor.donate(new MealDonationCreator("Soup", 3, 40));
        String doc = d.getReceipt().generate();

        int header = doc.indexOf("Donation Receipt");
        int body = doc.indexOf("Donation type: Meal");
        int footer = doc.indexOf("tax-deductible");
        assertTrue(header >= 0 && header < body && body < footer, doc);
        assertTrue(doc.contains("Omar"));
    }

    @Test
    void taxDocumentTotalsItsReceipts() {
        DonorProfile donor = donor("Sara");
        Receipt r1 = donor.donate(new MonetaryDonationCreator(200, paidPayment(200))).getReceipt();
        Receipt r2 = donor.donate(new MealDonationCreator("Bread", 5, 50)).getReceipt();

        TaxDocument t = new TaxDocument(donor, 2026, List.of(r1, r2));
        assertEquals(250, t.getTotalDeductible(), 1e-9);
        String doc = t.generate();
        assertTrue(doc.contains("Tax year: 2026"));
        assertTrue(doc.indexOf("Tax year") < doc.indexOf("Total deductible"));
        assertThrows(IllegalArgumentException.class, () -> new TaxDocument(donor, 2026, List.of()));
    }

    // ------------------------------ Strategy -------------------------------

    @Test
    void paymentMethodAcceptsClientLabels() {
        assertEquals(PaymentMethod.CARD, PaymentMethod.kindFrom("Credit / Debit Card"));
        assertEquals(PaymentMethod.CASH, PaymentMethod.kindFrom("Cash Payment"));
        assertEquals(PaymentMethod.CHECK, PaymentMethod.kindFrom("check"));
        assertEquals(PaymentMethod.CARD, PaymentMethod.kindFrom(null));
        assertThrows(IllegalArgumentException.class, () -> PaymentMethod.kindFrom("bitcoin"));
    }
}
