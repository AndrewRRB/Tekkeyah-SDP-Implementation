package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import com.tekkeyah.model.entity.*;
import com.tekkeyah.repository.DonationRepository;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.service.DonationServiceFacade;
import com.tekkeyah.util.PasswordHasher;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Deleting an account must not delete the charity's records.
 * Not rolled back: the foreign keys are only checked when the transaction ends.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AccountDeletionTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private EventRepository events;
    @Autowired private DonationRepository donations;
    @Autowired private DonationServiceFacade donationService;
    @Autowired private LoginTokens loginTokens;
    @Autowired private PasswordHasher hasher;

    private String email;
    private int userId;
    private String user;
    private String admin;
    private Integer eventId;

    @BeforeEach
    void people() {
        long n = System.nanoTime();
        email = "leaver" + n + "@example.com";
        User leaver = new User("Layla Leaver", email, "+201001234567", null);
        leaver.setPasswordHash(hasher.hash("password1"));
        leaver.becomeVolunteer();
        userId = users.save(leaver).getUserID();
        user = loginTokens.issue(userId);
        admin = loginTokens.issue(users.save(new Admin("Adam", "adam" + n + "@example.com", null, null)).getUserID());
    }

    /** The other tests share this database, and H2 allows only one registration without a ticket. */
    @AfterEach
    void removeEvent() {
        if (eventId != null) {
            events.deleteById(eventId); // its registrations go with it
        }
    }

    private ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        return mvc.perform(request(method, "/api" + path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.replace('\'', '"')));
    }

    private int donate() throws Exception {
        String json = call(POST, "/donations/monetary", user, "{'donorId':" + userId + ",'amount':20,'paymentMethod':'CASH'}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.donationId");
    }

    private ResultActions deleteAccount() throws Exception {
        return call(DELETE, "/account/" + userId, user, "{'password':'password1'}");
    }

    private void assertGone() throws Exception {
        call(GET, "/account/" + userId, user, "").andExpect(status().isUnauthorized());
        call(POST, "/auth/login", "", "{'email':'" + email + "','password':'password1'}").andExpect(status().isUnauthorized());
        call(GET, "/users", admin, "").andExpect(jsonPath("$[*].id", not(hasItem(userId))));
        assertFalse(users.existsByEmail(email)); // free to sign up with again
    }

    @Test
    void anAccountWithoutRecordsIsRemoved() throws Exception {
        deleteAccount().andExpect(status().is2xxSuccessful());
        assertGone();
        assertFalse(users.existsById(userId));
    }

    @Test
    void donationsAndTaxDocumentsStayWithoutTheName() throws Exception {
        int donationId = donate();
        call(POST, "/donations/tax-documents", user, "{'donorId':" + userId + ",'year':" + LocalDateTime.now().getYear() + "}")
                .andExpect(status().isCreated());

        deleteAccount().andExpect(status().is2xxSuccessful());

        assertGone();
        assertTrue(donations.existsById(donationId));
        User left = users.findById(userId).orElseThrow();
        assertEquals("Deleted user", left.getName());
        assertNull(left.getPhone());
        assertNull(left.getPasswordHash());
        String receipt = donationService.getReceiptDocument(donationId);
        assertTrue(receipt.contains("Deleted user") && !receipt.contains("Layla"));
    }

    @Test
    void anUpcomingEventIsCancelledFirstAndAPastOneKeepsItsAttendance() throws Exception {
        Event event = new Workshop();
        event.setTitle("Baking");
        event.setCapacity(5);
        event.setStartDateTime(LocalDateTime.now().plusDays(7));
        eventId = events.save(event).getEventID();
        call(POST, "/events/" + eventId + "/registrations", user, "{'userId':" + userId + "}").andExpect(status().isCreated());

        deleteAccount().andExpect(status().isConflict()).andExpect(jsonPath("$.error", containsString("Baking")));
        call(DELETE, "/users/" + userId, admin, "").andExpect(status().isConflict());

        call(PUT, "/events/" + eventId + "/start", admin, "").andExpect(status().isOk());
        call(PUT, "/events/" + eventId + "/registrations/" + userId + "/attendance", admin, "").andExpect(status().isOk());
        call(PUT, "/events/" + eventId + "/complete", admin, "").andExpect(status().isOk());

        call(DELETE, "/users/" + userId, admin, "").andExpect(status().is2xxSuccessful());
        assertGone();
        call(GET, "/events/" + eventId + "/registrations", admin, "")
                .andExpect(jsonPath("$[0].attended").value(true));
    }
}
