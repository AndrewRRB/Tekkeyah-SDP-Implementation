package com.tekkeyah.controller;

import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.service.LookupTableService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.*;
import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** What an admin switches off in the lookup tables is off in every other module too. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class LookupUseTest {

    @Autowired private MockMvc mvc;
    @Autowired private LookupTableService lookups;
    @Autowired private UserRepository users;
    @Autowired private LoginTokens loginTokens;

    private int userId;
    private String user;
    private String admin;

    @BeforeEach
    void people() {
        userId = users.save(new User("Mona", "mona@lookups.test", null, null)).getUserID();
        user = loginTokens.issue(userId);
        admin = loginTokens.issue(users.save(new Admin("Adam", "adam@lookups.test", null, null)).getUserID());
    }

    private void switchOff(String type, String kind) {
        LookupEntry entry = lookups.findAll(type, false).stream()
                .filter(e -> kind.equals(e.getKind())).findFirst().orElseThrow();
        entry.deactivate();
        lookups.save(entry);
    }

    private ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        return mvc.perform(request(method, "/api" + path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.replace('\'', '"')));
    }

    private ResultActions donate(String method) throws Exception {
        return call(POST, "/donations/monetary", user,
                "{'donorId':" + userId + ",'amount':20,'paymentMethod':'" + method + "'}");
    }

    @Test
    void formsListOnlyActiveEntriesWithoutALogin() throws Exception {
        switchOff("NOTIFICATION_CHANNEL", "SMS");
        mvc.perform(request(GET, "/api/lookups/NOTIFICATION_CHANNEL")).andExpect(status().isOk())
                .andExpect(jsonPath("$[*].kind", hasItem("EMAIL")))
                .andExpect(jsonPath("$[*].kind", not(hasItem("SMS"))));
        mvc.perform(request(GET, "/api/lookups/SKILL")).andExpect(jsonPath("$[*].kind", hasItem("FIRST_AID")));
        mvc.perform(request(GET, "/api/lookups/PLANET")).andExpect(status().isBadRequest());
    }

    @Test
    void paymentMethodAndDonationTypeCanBeSwitchedOff() throws Exception {
        donate("CASH").andExpect(status().isCreated());
        switchOff("PAYMENT_METHOD", "CASH");
        donate("CASH").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value("Payment method \"cash\" is not available right now"));
        donate("CARD").andExpect(status().isCreated());
        switchOff("DONATION_TYPE", "MONETARY");
        donate("CARD").andExpect(status().isConflict());
    }

    @Test
    void eventTypeCanBeSwitchedOff() throws Exception {
        String event = "{'type':'%s','title':'T','capacity':5,'ticketPrice':0,'fundTarget':0}";
        switchOff("EVENT_TYPE", "OUTREACH");
        call(POST, "/events", admin, event.formatted("OUTREACH")).andExpect(status().isConflict());
        call(POST, "/events", admin, event.formatted("WORKSHOP")).andExpect(status().isCreated());
        call(POST, "/events", admin, event.formatted("PARTY")).andExpect(status().isBadRequest());
    }

    @Test
    void channelAndSkillCanBeSwitchedOff() throws Exception {
        switchOff("NOTIFICATION_CHANNEL", "SMS");
        call(PUT, "/account/" + userId + "/channel", user, "{'channel':'SMS'}").andExpect(status().isConflict());
        call(PUT, "/account/" + userId + "/channel", user, "{'channel':'WHATSAPP'}").andExpect(status().isOk());

        call(POST, "/users/" + userId + "/volunteer", user, "").andExpect(status().isOk());
        String skills = "/users/" + userId + "/volunteer/skills";
        call(PUT, skills, user, "{'skills':['COOKING']}").andExpect(status().isOk());
        switchOff("SKILL", "COOKING");
        switchOff("SKILL", "DRIVING");
        call(PUT, skills, user, "{'skills':['COOKING','TEACHING']}").andExpect(status().isOk()); // already had it
        call(PUT, skills, user, "{'skills':['DRIVING']}").andExpect(status().isConflict());
    }
}
