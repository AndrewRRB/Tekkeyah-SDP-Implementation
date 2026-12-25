package com.tekkeyah.service;

import com.tekkeyah.model.DTO.DonationRequest;
import com.tekkeyah.model.DTO.DonationResponse;
import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.MonetaryDonation;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.enums.DonationType;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.pattern.strategy.CardPayment;
import com.tekkeyah.repository.DonationRepository;
import com.tekkeyah.repository.PaymentRepository;
import com.tekkeyah.repository.UserRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** Donate, forget everything in memory, and check what the database remembers. */
@SpringBootTest
@Transactional
class DonationPaymentReloadTest {

    @Autowired private DonationServiceFacade facade;
    @Autowired private UserService userService;
    @Autowired private DonationRepository donations;
    @Autowired private PaymentRepository payments;
    @Autowired private UserRepository users;
    @Autowired private EntityManager entityManager;

    private int donorId;

    @BeforeEach
    void aDonor() {
        donorId = users.save(new User("Dina", "reload-test@example.com", null, null)).getUserID();
    }

    private MonetaryDonation donateThenReload(String method) {
        DonationResponse made = facade.donate(userService, DonationType.MONETARY,
                new DonationRequest(donorId, null, 75.0, method, null, null, null, null, null, null, null, null));
        forgetMemory();
        return (MonetaryDonation) donations.findById(made.donationId()).orElseThrow();
    }

    private void forgetMemory() {
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void cardDonationKeepsItsMethodAndPrintsTheBankReference() {
        MonetaryDonation donation = donateThenReload("CARD");
        String bankRef = donation.getPayment().getTransactionRef();

        assertEquals(PaymentMethod.CARD, donation.getPayment().getPaymentMethod());
        assertTrue(bankRef.startsWith("SBX-"));
        assertEquals(bankRef, donation.getTransactionRefID());
        assertTrue(facade.getReceiptDocument(donation.getDonationID()).contains(bankRef));
        assertEquals("CardPayment", facade.getHistory(userService, donorId).get(0).paymentMethod());
    }

    @Test
    void cashDonationHasNoBankReferenceButStillPrintsOne() {
        MonetaryDonation donation = donateThenReload("CASH");

        assertEquals(PaymentMethod.CASH, donation.getPayment().getPaymentMethod());
        assertNull(donation.getPayment().getTransactionRef());
        assertTrue(donation.getTransactionRefID().startsWith("TXN-"));
        assertEquals("CashPayment", facade.getHistory(userService, donorId).get(0).paymentMethod());
    }

    @Test
    void lastFourDigitsAreSaved() {
        DonationPayment payment = new DonationPayment(75, new CardPayment());
        payment.setCardLastFour("4242");
        int id = payments.save(payment).getPaymentID();
        forgetMemory();
        assertEquals("4242", payments.findById(id).orElseThrow().getCardLastFour());
    }

    @Test
    void refundedOnceWithTheSavedReferenceThenRefused() {
        DonationPayment payment = donateThenReload("CARD").getPayment();
        int id = payment.getPaymentID();
        String bankRef = payment.getTransactionRef();
        BankLog bank = new BankLog();

        assertTrue(withCard(payment, bank).refund());
        forgetMemory();

        DonationPayment reloaded = (DonationPayment) payments.findById(id).orElseThrow();
        assertEquals(PaymentStatus.REFUNDED, reloaded.getStatus());
        withCard(reloaded, bank);
        assertThrows(IllegalStateException.class, reloaded::refund);
        assertEquals(List.of(bankRef + " 75.0"), bank.refunds); // the bank heard about it once
    }

    /** The strategy is not saved, so give the loaded payment a new one. */
    private static DonationPayment withCard(DonationPayment payment, PaymentGateway bank) {
        CardPayment card = new CardPayment(bank);
        card.setTransactionRef(payment.getTransactionRef());
        payment.setMethod(card);
        return payment;
    }

    /** Writes down every refund it is asked for. */
    private static class BankLog implements PaymentGateway {
        final List<String> refunds = new ArrayList<>();

        @Override
        public String charge(double amount, String cardToken) {
            throw new AssertionError("no charge expected");
        }

        @Override
        public boolean refund(String transactionRef, double amount) {
            refunds.add(transactionRef + " " + amount);
            return true;
        }
    }
}
