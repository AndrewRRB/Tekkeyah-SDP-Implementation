package com.tekkeyah.controller;

import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.entity.Workshop;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * What the browser gets back when money is involved. Not @Transactional: the
 * rollback after a declined card or a refused refund must be the app's own.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PaymentHttpTest {

    private static final String GOOD_CARD = "'paymentMethod':'CARD','cardToken':'tok_4242','cardLastFour':'4242'";
    private static final String DECLINED_CARD = "'paymentMethod':'CARD','cardToken':'tok_declined','cardLastFour':'0002'";

    @Autowired private MockMvc mvc;
    @Autowired private EventRepository events;
    @Autowired private UserRepository users;
    @Autowired private LoginTokens loginTokens;
    @MockitoSpyBean private PaymentGateway gateway; // the sandbox, but a test can make it refuse

    private int userId;
    private int adminId;

    @BeforeEach
    void people() {
        long n = System.nanoTime();
        userId = users.save(new User("Mona", "mona" + n + "@example.com", null, null)).getUserID();
        adminId = users.save(new Admin("Adam", "adam" + n + "@example.com", null, null)).getUserID();
    }

    private String as(int id) {
        return "Bearer " + loginTokens.issue(id);
    }

    private int event(double price) {
        Event event = new Workshop();
        event.setTitle("Cooking");
        event.setCapacity(5);
        event.setTicketPrice(price);
        event.setStartDateTime(LocalDateTime.now().plusDays(7));
        return events.save(event).getEventID();
    }

    private ResultActions register(int eventId, String card) throws Exception {
        return mvc.perform(post("/api/events/" + eventId + "/registrations")
                .header(HttpHeaders.AUTHORIZATION, as(userId)).contentType(MediaType.APPLICATION_JSON)
                .content(("{'userId':" + userId + (card.isEmpty() ? "" : "," + card) + "}").replace('\'', '"')));
    }

    private ResultActions registrations(int eventId) throws Exception {
        return mvc.perform(get("/api/events/" + eventId + "/registrations")
                .header(HttpHeaders.AUTHORIZATION, as(adminId))).andExpect(status().isOk());
    }

    private ResultActions donate(String card) throws Exception {
        return mvc.perform(post("/api/donations/monetary")
                .header(HttpHeaders.AUTHORIZATION, as(userId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(("{'donorId':" + userId + ",'amount':75," + card + "}").replace('\'', '"')));
    }

    private void theBankRefusesRefunds() {
        doReturn(false).when(gateway).refund(any(), anyDouble());
    }

    @Test
    void paidTicketShowsItsStatusEverywhere() throws Exception {
        int id = event(75);
        register(id, GOOD_CARD).andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value("COMPLETED"));
        registrations(id).andExpect(jsonPath("$[0].paymentStatus").value("COMPLETED"));
        mvc.perform(get("/api/events/registered/" + userId).header(HttpHeaders.AUTHORIZATION, as(userId)))
                .andExpect(jsonPath("$[0].registration.paymentStatus").value("COMPLETED"));
        verify(gateway).charge(75, "tok_4242");
    }

    @Test
    void freeEventHasNoPaymentStatus() throws Exception {
        register(event(0), "").andExpect(status().isCreated())
                .andExpect(jsonPath("$.paymentStatus").value(nullValue()));
    }

    @Test
    void declinedTicketIs402KeepsNoSeatAndCanBeRetried() throws Exception {
        int id = event(75);
        register(id, DECLINED_CARD).andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.error").value(containsString("declined")));
        registrations(id).andExpect(jsonPath("$", hasSize(0)));

        register(id, GOOD_CARD).andExpect(status().isCreated());
        registrations(id).andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void refusedRefundKeepsTheRegistration() throws Exception {
        int id = event(75);
        register(id, GOOD_CARD).andExpect(status().isCreated());
        theBankRefusesRefunds();
        mvc.perform(delete("/api/events/" + id + "/registrations/" + userId)
                        .header(HttpHeaders.AUTHORIZATION, as(userId)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("refused the refund")));
        registrations(id).andExpect(jsonPath("$[0].paymentStatus").value("COMPLETED"));
    }

    @Test
    void cancelledEventRefundsItsTickets() throws Exception {
        int id = event(75);
        register(id, GOOD_CARD).andExpect(status().isCreated());
        cancelEvent(id).andExpect(jsonPath("$.failedRefunds").value(0));
        registrations(id).andExpect(jsonPath("$[0].paymentStatus").value("REFUNDED"));
    }

    @Test
    void cancelledEventCountsRefusedRefunds() throws Exception {
        int id = event(75);
        register(id, GOOD_CARD).andExpect(status().isCreated());
        theBankRefusesRefunds();
        cancelEvent(id).andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.failedRefunds").value(1));
        registrations(id).andExpect(jsonPath("$[0].paymentStatus").value("COMPLETED"));
    }

    private ResultActions cancelEvent(int id) throws Exception {
        return mvc.perform(put("/api/events/" + id + "/cancel").header(HttpHeaders.AUTHORIZATION, as(adminId))
                .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"rain\"}"))
                .andExpect(status().isOk());
    }

    @Test
    void donationUsesTheTokenAndADeclineIs402() throws Exception {
        donate(GOOD_CARD).andExpect(status().isCreated());
        verify(gateway).charge(75, "tok_4242");

        donate(DECLINED_CARD).andExpect(status().isPaymentRequired());
        mvc.perform(get("/api/donations/history").param("donorId", String.valueOf(userId))
                        .header(HttpHeaders.AUTHORIZATION, as(userId)))
                .andExpect(jsonPath("$", hasSize(1)));
    }

    @Test
    void aFullCardNumberIsRefused() throws Exception {
        String fullNumber = "'paymentMethod':'CARD','cardToken':'tok_4242','cardLastFour':'4242424242424242'";
        register(event(75), fullNumber).andExpect(status().isBadRequest());
        donate(fullNumber).andExpect(status().isBadRequest());
        verify(gateway, never()).charge(anyDouble(), any()); // refused before any money moved
    }
}
