package com.tekkeyah.model;

import com.tekkeyah.model.entity.Donation;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.DonorProfile;
import com.tekkeyah.model.entity.InKindDonation;
import com.tekkeyah.model.entity.MealDonation;
import com.tekkeyah.model.entity.MonetaryDonation;
import com.tekkeyah.model.entity.Receipt;
import com.tekkeyah.model.entity.TaxDocument;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.factory.DonationCreator;
import com.tekkeyah.pattern.factory.InKindDonationCreator;
import com.tekkeyah.pattern.factory.MealDonationCreator;
import com.tekkeyah.pattern.factory.MonetaryDonationCreator;
import com.tekkeyah.pattern.observer.Subject;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.pattern.strategy.CashPayment;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Observer;

import static org.junit.jupiter.api.Assertions.*;

/** Factory Method, Observer and Template Method on the donation classes (no Spring). */
@SuppressWarnings("deprecation")
class DonationTest {

    private static DonationPayment paid(double amount) {
        DonationPayment p = new DonationPayment(amount, new CardPayment("4242"));
        p.process();
        return p;
    }

    private static DonorProfile donor(String name) {
        return new User(name, name.toLowerCase() + "@example.com", null, null).becomeDonor();
    }

    @Test
    void eachCreatorBuildsItsOwnProduct() {
        assertInstanceOf(MonetaryDonation.class, new MonetaryDonationCreator(50, paid(50)).createDonation());
        assertInstanceOf(MealDonation.class, new MealDonationCreator("Rice", 10, 120).createDonation());
        assertInstanceOf(InKindDonation.class, new InKindDonationCreator(new String[]{"Blanket"}, 300).createDonation());
    }

    @Test
    void makeDonationNotifiesTheObserverAndIssuesOneReceipt() {
        List<String> messages = new ArrayList<>();
        Observer spy = (source, msg) -> messages.add(String.valueOf(msg));

        DonationCreator creator = new MealDonationCreator("Lamb & rice", 12.5, 350);
        creator.setObserver(spy);
        Donation d = creator.makeDonation();

        assertEquals(1, messages.size());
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
    void monetaryDonationIsLinkedToItsPaymentAndRefusesAnUnpaidOne() {
        DonationPayment payment = paid(75);
        MonetaryDonation ok = (MonetaryDonation) new MonetaryDonationCreator(75, payment).createDonation();
        ok.process();
        assertSame(payment, ok.getPayment());
        assertTrue(ok.getTransactionRefID().startsWith("PAY-"));

        DonationPayment declined = new DonationPayment(-5, new CashPayment("desk"));
        declined.process(); // CashPayment refuses amount <= 0 -> FAILED
        Donation bad = new MonetaryDonationCreator(5, declined).createDonation();
        assertThrows(IllegalStateException.class, bad::process);
    }

    @Test
    void donorProfileDonateLinksDonationAndKeepsTotal() {
        DonorProfile donor = donor("Mona");
        Donation a = donor.donate(new MonetaryDonationCreator(100, paid(100)));
        donor.donate(new InKindDonationCreator(new String[]{"Blanket", "Heater"}, 250));

        assertSame(donor, a.getDonor());
        assertEquals(2, donor.getDonations().size());
        assertEquals(2, donor.getReceipts().size());
        assertEquals(350, donor.getTotalDonated(), 1e-9);
    }

    @Test
    void beneficiaryReceiveLinksBothSides() {
        var beneficiary = new User("Bassem", "bassem@example.com", null, null).becomeBeneficiary();
        Donation d = new MealDonationCreator("Soup", 3, 40).createDonation();
        beneficiary.receive(d);
        assertSame(beneficiary, d.getBeneficiary());
        assertEquals(List.of(d), beneficiary.getReceivedDonations());
    }

    @Test
    void receiptFollowsTheTemplateOrder() {
        DonorProfile donor = donor("Omar");
        String doc = donor.donate(new MealDonationCreator("Soup", 3, 40)).getReceipt().generate();

        int header = doc.indexOf("Donation Receipt");
        int body = doc.indexOf("Donation type: Meal");
        int footer = doc.indexOf("tax-deductible");
        assertTrue(header >= 0 && header < body && body < footer, doc);
        assertTrue(doc.contains("Omar"));
    }

    @Test
    void taxDocumentTotalsItsReceipts() {
        DonorProfile donor = donor("Sara");
        Receipt r1 = donor.donate(new MonetaryDonationCreator(200, paid(200))).getReceipt();
        Receipt r2 = donor.donate(new MealDonationCreator("Bread", 5, 50)).getReceipt();

        TaxDocument t = new TaxDocument(donor, 2026, List.of(r1, r2));
        assertEquals(250, t.getTotalDeductible(), 1e-9);
        String doc = t.generate();
        assertTrue(doc.indexOf("Tax year: 2026") < doc.indexOf("Total deductible"), doc);
        assertThrows(IllegalArgumentException.class, () -> new TaxDocument(donor, 2026, List.of()));
    }
}
