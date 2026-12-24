package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.entity.User;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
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

import java.time.LocalDateTime;
import java.util.List;

import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who may do what with events, decided by the login token. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EventAccessTest {

    private static final String WORKSHOP = """
            {"type":"WORKSHOP","title":"Baking","capacity":5,"ticketPrice":0,"fundTarget":0,"topic":"Bread","instructor":"Sara",
             "startDateTime":"2099-01-01T10:00","endDateTime":"2099-01-01T12:00"}""";

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private LoginTokens loginTokens;

    private String admin;
    private String mona;
    private String omar;
    private int monaId;
    private int eventId;

    @BeforeEach
    void setUp() throws Exception {
        admin = loginTokens.issue(users.save(new Admin("Adam", "adam@events.test", null, null)).getUserID());
        monaId = users.save(new User("Mona", "mona@events.test", null, null)).getUserID();
        mona = loginTokens.issue(monaId);
        omar = loginTokens.issue(users.save(new User("Omar", "omar@events.test", null, null)).getUserID());
        String json = call(POST, "", admin, WORKSHOP).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        eventId = JsonPath.read(json, "$.id");
    }

    private ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        return mvc.perform(request(method, "/api/events" + path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void onlyAnAdminRunsEvents() throws Exception {
        String event = "/" + eventId;
        for (String path : List.of("/start", "/complete", "/cancel", "/registrations/" + monaId + "/attendance")) {
            call(PUT, event + path, mona, "{}").andExpect(status().isForbidden());
            call(PUT, event + path, "made-up", "{}").andExpect(status().isUnauthorized());
        }
        call(POST, "", mona, WORKSHOP).andExpect(status().isForbidden());
        call(POST, event + "/reminders", mona, "").andExpect(status().isForbidden());
        call(GET, event + "/registrations", mona, "").andExpect(status().isForbidden());
    }

    @Test
    void theOldUserIdHeaderNoLongerCounts() throws Exception {
        mvc.perform(request(POST, "/api/events").header("X-User-Id", loginTokens.userIdFor(admin))
                .contentType(MediaType.APPLICATION_JSON).content(WORKSHOP)).andExpect(status().isUnauthorized());
    }

    @Test
    void usersOnlyRegisterAndCancelForThemselves() throws Exception {
        String registrations = "/" + eventId + "/registrations";
        String body = "{\"userId\":" + monaId + "}";
        call(POST, registrations, omar, body).andExpect(status().isForbidden());
        call(POST, registrations, mona, body).andExpect(status().isCreated());

        call(GET, "/registered/" + monaId, omar, "").andExpect(status().isForbidden());
        call(GET, "/registered/" + monaId, mona, "").andExpect(jsonPath("$[0].event.id").value(eventId));

        call(DELETE, registrations + "/" + monaId, omar, "").andExpect(status().isForbidden());
        call(DELETE, registrations + "/" + monaId, mona, "").andExpect(status().isNoContent());
    }

    @Test
    void anEventNotStartedOnTimeCanStillBeFoundAndJoined() throws Exception {
        int late = createWorkshop(LocalDateTime.now().minusHours(1), LocalDateTime.now().plusHours(1));
        int over = createWorkshop(LocalDateTime.now().minusHours(2), LocalDateTime.now().minusHours(1));

        call(GET, "/upcoming", mona, "")
                .andExpect(jsonPath("$[?(@.id == " + late + ")]").isNotEmpty())
                .andExpect(jsonPath("$[?(@.id == " + over + ")]").isEmpty());
        call(POST, "/" + late + "/registrations", mona, "{\"userId\":" + monaId + "}").andExpect(status().isCreated());
    }

    private int createWorkshop(LocalDateTime start, LocalDateTime end) throws Exception {
        String body = WORKSHOP.replace("2099-01-01T10:00", start.toString()).replace("2099-01-01T12:00", end.toString());
        return JsonPath.read(call(POST, "", admin, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString(), "$.id");
    }

    @Test
    void anyoneCanBrowse() throws Exception {
        for (String path : List.of("", "/upcoming", "/" + eventId)) {
            mvc.perform(request(GET, "/api/events" + path)).andExpect(status().isOk());
        }
    }
}
