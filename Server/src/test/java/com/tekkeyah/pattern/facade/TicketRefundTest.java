package com.tekkeyah.pattern.facade;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.PaymentStatus;
import com.tekkeyah.model.entity.TicketPayment;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.entity.Workshop;
import com.tekkeyah.model.enums.PaymentMethod;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.TicketPaymentRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.service.UserService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Buy now, refund later: everything a refund needs must come back from the database. */
@SpringBootTest
@Transactional
class TicketRefundTest {

    @Autowired private EventServiceFacade facade;
    @Autowired private UserService userService;
    @Autowired private EventRepository events;
    @Autowired private UserRepository users;
    @Autowired private TicketPaymentRepository payments;
    @Autowired private EntityManager entityManager;

    private int eventId;
    private int userId;

    @BeforeEach
    void aPaidEventAndAUser() {
        Event event = new Workshop();
        event.setTitle("Cooking");
        event.setCapacity(5);
        event.setTicketPrice(75);
        event.setStartDateTime(LocalDateTime.now().plusDays(7));
        eventId = events.save(event).getEventID();
        userId = users.save(new User("Mona", "refund-test@example.com", null, null)).getUserID();
    }

    private TicketPayment buyThenReload(PaymentMethod method) {
        facade.registerForEvent(userService, eventId, userId, method, "tok_4242", null);
        forgetMemory();
        return payment();
    }

    private void forgetMemory() {
        entityManager.flush();
        entityManager.clear();
    }

    private TicketPayment payment() {
        return payments.findAll().stream()
                .filter(p -> p.getParticularEvent().getEventID() == eventId).findFirst().orElseThrow();
    }

    @ParameterizedTest
    @EnumSource(PaymentMethod.class)
    void cancellingTheRegistrationRefundsIt(PaymentMethod method) {
        assertEquals(PaymentStatus.COMPLETED, buyThenReload(method).getStatus());
        forgetMemory();
        facade.cancelRegistration(eventId, userId);
        forgetMemory();
        assertEquals(PaymentStatus.REFUNDED, payment().getStatus());
    }

    @Test
    void cancellingTheEventRefundsIt() {
        assertNotNull(buyThenReload(PaymentMethod.CARD).getTransactionRef());
        forgetMemory();
        facade.cancelEvent(userService, eventId, "rain");
        forgetMemory();
        assertEquals(PaymentStatus.REFUNDED, payment().getStatus());
    }
}
