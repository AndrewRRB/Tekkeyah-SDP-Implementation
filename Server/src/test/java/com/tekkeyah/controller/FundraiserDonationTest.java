package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import com.tekkeyah.model.entity.*;
import com.tekkeyah.pattern.adapter.PaymentGateway;
import com.tekkeyah.repository.EventRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Donations meet events: money given to a fundraiser counts towards its target. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FundraiserDonationTest {

    @Autowired private MockMvc mvc;
    @Autowired private EventRepository events;
    @Autowired private UserRepository users;
    @Autowired private LoginTokens loginTokens;
    @MockitoSpyBean private PaymentGateway gateway;

    private int donorId;
    private Fundraiser winter;

    @BeforeEach
    void setUp() {
        donorId = users.save(new User("Dina", "dina@fundraiser.test", null, null)).getUserID();
        winter = saved(new Fundraiser());
        winter.setFundTarget(100);
    }

    private <E extends Event> E saved(E event) {
        event.setTitle("Winter Drive");
        event.setCapacity(5);
        event.setStartDateTime(LocalDateTime.now().plusDays(7));
        return events.save(event);
    }

    private ResultActions give(String kind, String fields) throws Exception {
        return mvc.perform(post("/api/donations/" + kind)
                .header("Authorization", "Bearer " + loginTokens.issue(donorId))
                .contentType(MediaType.APPLICATION_JSON)
                .content(("{'donorId':" + donorId + "," + fields + "}").replace('\'', '"')));
    }

    private ResultActions giveMoney(double amount, Event event) throws Exception {
        return give("monetary", "'amount':" + amount + ",'paymentMethod':'CARD','fundraiserId':" + event.getEventID());
    }

    @Test
    void aDonationRaisesTheFundraiserAndIsNamedOnTheReceipt() throws Exception {
        String json = giveMoney(40, winter).andExpect(status().isCreated())
                .andExpect(jsonPath("$.description", containsString("Winter Drive")))
                .andExpect(jsonPath("$.fundraiser").value(winter.getTitle()))
                .andReturn().getResponse().getContentAsString();
        mvc.perform(get("/api/events/" + winter.getEventID())).andExpect(jsonPath("$.amountRaised").value(40.0));
        mvc.perform(get("/api/donations/" + JsonPath.read(json, "$.donationId") + "/receipt")
                        .header("Authorization", "Bearer " + loginTokens.issue(donorId)))
                .andExpect(content().string(containsString("Monetary gift to Winter Drive")));
    }

    @Test
    void theTargetIsAnnouncedOnlyWhenItIsCrossed() {
        int[] messages = {0};
        winter.attach((source, message) -> messages[0]++);
        winter.recordDonation(60);
        assertEquals(0, messages[0]);
        winter.recordDonation(60);
        winter.recordDonation(60);
        assertEquals(1, messages[0]);
    }

    @Test
    void aWrongFundraiserIsRefusedBeforeAnyMoneyMoves() throws Exception {
        giveMoney(40, saved(new Workshop())).andExpect(status().isBadRequest());
        winter.cancel("rain");
        giveMoney(40, winter).andExpect(status().isConflict());
        give("meal", "'mealName':'Soup','mealWeight':3,'mealCost':10,'fundraiserId':" + winter.getEventID())
                .andExpect(status().isBadRequest());
        verify(gateway, never()).charge(anyDouble(), any());
    }

    @Test
    void anUnverifiedBeneficiaryCannotBeChosen() throws Exception {
        User bassem = new User("Bassem", "bassem@fundraiser.test", null, null);
        BeneficiaryProfile profile = bassem.becomeBeneficiary();
        users.save(bassem);
        String gift = "'amount':10,'paymentMethod':'CARD','beneficiaryId':" + bassem.getUserID();
        give("monetary", gift).andExpect(status().isConflict());
        verify(gateway, never()).charge(anyDouble(), any());
        profile.setVerified(true);
        give("monetary", gift).andExpect(status().isCreated());
    }

    @Test
    void thePublicTotalsAreTheSavedOnes() throws Exception {
        String before = stats();
        give("monetary", "'amount':25,'paymentMethod':'CASH'").andExpect(status().isCreated());
        give("meal", "'mealName':'Soup','mealWeight':3,'mealCost':10").andExpect(status().isCreated());
        String after = stats();
        assertEquals(25, number(after, "totalFunds") - number(before, "totalFunds"), 0.001);
        assertEquals(3, number(after, "foodKg") - number(before, "foodKg"), 0.001);
        assertEquals(2, number(after, "donations") - number(before, "donations"), 0.001);
    }

    private String stats() throws Exception {
        return mvc.perform(get("/api/ledger/stats")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
    }

    private static double number(String json, String field) {
        return ((Number) JsonPath.read(json, "$." + field)).doubleValue();
    }
}
