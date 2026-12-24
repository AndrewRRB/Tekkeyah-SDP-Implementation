package com.tekkeyah.pattern.state;

import com.tekkeyah.model.entity.DonationPayment;
import com.tekkeyah.model.entity.Payment;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.pattern.strategy.CashPayment;
import com.tekkeyah.repository.PaymentRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Only the status word is saved; the state object must come back with it. */
@SpringBootTest
@Transactional
class PaymentStateReloadTest {

    @Autowired private PaymentRepository payments;
    @Autowired private EntityManager entityManager;

    private Payment reload(Payment payment) {
        entityManager.flush();
        entityManager.clear(); // the next read comes from the database, not from memory
        Payment loaded = payments.findById(payment.getPaymentID()).orElseThrow();
        assertNotSame(payment, loaded);
        loaded.setMethod(new CashPayment()); // the strategy is not saved either
        return loaded;
    }

    @Test
    void remembersItsStateAfterAReload() {
        Payment payment = new DonationPayment(75, new CashPayment());
        payment.process();

        Payment paid = reload(payments.save(payment));
        assertEquals(PaymentStatus.COMPLETED, paid.getStatus());
        assertThrows(IllegalStateException.class, paid::process);
        assertTrue(paid.refund());

        Payment refunded = reload(paid);
        assertEquals(PaymentStatus.REFUNDED, refunded.getStatus());
        assertThrows(IllegalStateException.class, refunded::refund);
    }
}
