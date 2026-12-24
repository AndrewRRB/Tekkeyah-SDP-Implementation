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

import static org.springframework.http.HttpMethod.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Who may use the volunteer, task and program endpoints, decided by the login token. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class VolunteerAccessTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository users;
    @Autowired private LoginTokens loginTokens;

    private String admin;
    private String mona;
    private String omar;
    private int monaId;
    private int taskId;

    @BeforeEach
    void setUp() throws Exception {
        admin = loginTokens.issue(users.save(new Admin("Adam", "adam@volunteers.test", null, null)).getUserID());
        User m = new User("Mona", "mona@volunteers.test", null, null);
        m.becomeVolunteer();
        monaId = users.save(m).getUserID();
        mona = loginTokens.issue(monaId);
        omar = loginTokens.issue(users.save(new User("Omar", "omar@volunteers.test", null, null)).getUserID());

        call(PUT, "/api/volunteers/" + monaId + "/skills", mona, "{\"skills\":[\"COOKING\"]}").andExpect(status().isOk());
        String json = call(POST, "/api/tasks", admin, "{\"title\":\"Cook lunch\",\"requiredSkills\":[\"COOKING\"],\"slots\":2}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        taskId = JsonPath.read(json, "$.id");
    }

    private ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        return mvc.perform(request(method, path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void volunteersOnlyChangeTheirOwnProfile() throws Exception {
        String me = "/api/volunteers/" + monaId;
        call(GET, me, "made-up", "").andExpect(status().isUnauthorized());
        call(GET, me, omar, "").andExpect(status().isForbidden());
        call(PUT, me + "/availability", omar, "{\"available\":false}").andExpect(status().isForbidden());
        call(PUT, me + "/preferences", mona, "{\"eventTypes\":[\"Workshop\"]}")
                .andExpect(jsonPath("$.preferredEventTypes[0]").value("Workshop"));
        call(GET, me, admin, "").andExpect(jsonPath("$.roleTitle").value("Volunteer, Cook"));

        call(GET, "/api/volunteers", mona, "").andExpect(status().isForbidden());
        call(GET, "/api/volunteers", admin, "").andExpect(status().isOk());
    }

    @Test
    void onlyAnAdminRunsTasks() throws Exception {
        String task = "/api/tasks/" + taskId;
        call(POST, "/api/tasks", mona, "{\"title\":\"x\",\"slots\":1}").andExpect(status().isForbidden());
        call(GET, task + "/eligible", mona, "").andExpect(status().isForbidden());
        call(POST, task + "/notify", mona, "").andExpect(status().isForbidden());
        call(POST, task + "/complete", mona, "").andExpect(status().isForbidden());
        call(GET, "/api/tasks", "made-up", "").andExpect(status().isUnauthorized());

        call(GET, task + "/eligible", admin, "").andExpect(jsonPath("$[0].userId").value(monaId));
    }

    @Test
    void volunteersOnlySignThemselvesUp() throws Exception {
        String signups = "/api/tasks/" + taskId + "/signups";
        String body = "{\"volunteerUserId\":" + monaId + ",\"start\":\"2099-01-01T10:00\",\"end\":\"2099-01-01T12:00\"}";
        call(POST, signups, omar, body).andExpect(status().isForbidden());
        call(POST, signups, mona, body).andExpect(status().isCreated());
        call(DELETE, signups + "/" + monaId, omar, "").andExpect(status().isForbidden());
        call(DELETE, signups + "/" + monaId, mona, "").andExpect(status().isOk());
    }

    @Test
    void aShiftShowsThatItsEventWasCancelledAndRefunded() throws Exception {
        int paid = createEventWithShift(20, "2099-03-01");
        int free = createEventWithShift(0, "2099-04-01");
        call(POST, "/api/events/" + paid + "/registrations", mona, "{\"userId\":" + monaId + ",\"paymentMethod\":\"CASH\"}")
                .andExpect(status().isCreated());
        call(POST, "/api/events/" + free + "/registrations", mona, "{\"userId\":" + monaId + "}")
                .andExpect(status().isCreated());

        String shifts = "/api/volunteers/" + monaId + "/shifts";
        call(GET, shifts, mona, "").andExpect(jsonPath("$[0].cancelled").value(false))
                .andExpect(jsonPath("$[0].paymentStatus").value("COMPLETED"));

        call(PUT, "/api/events/" + paid + "/cancel", admin, "{}").andExpect(status().isOk());
        call(PUT, "/api/events/" + free + "/cancel", admin, "{}").andExpect(status().isOk());
        call(GET, shifts, mona, "")
                .andExpect(jsonPath("$[0].cancelled").value(true))
                .andExpect(jsonPath("$[0].paymentStatus").value("REFUNDED"))
                .andExpect(jsonPath("$[1].cancelled").value(true))
                .andExpect(jsonPath("$[1].paymentStatus").isEmpty());
    }

    @Test
    void aCancelledEventsTaskIsClosedAndFreesTheVolunteer() throws Exception {
        int event = createEventWithShift(0, "2099-05-01");
        String me = "/api/volunteers/" + monaId;
        int task = JsonPath.read(call(GET, me + "/shifts", mona, "").andReturn().getResponse().getContentAsString(), "$[0].taskId");
        call(PUT, "/api/events/" + event + "/cancel", admin, "{}").andExpect(status().isOk());

        call(POST, "/api/tasks/" + task + "/complete", admin, "").andExpect(status().isConflict());
        call(GET, me, mona, "").andExpect(jsonPath("$.totalHours").value(0.0));

        createEventWithShift(0, "2099-05-01"); // same hours: the cancelled shift is not in the way

        String signups = "/api/tasks/" + task + "/signups";
        call(DELETE, signups + "/" + monaId, mona, "").andExpect(status().isOk());
        call(GET, me + "/opportunities", mona, "").andExpect(jsonPath("$[?(@.id == " + task + ")]").isEmpty());
        call(POST, signups, mona, "{\"volunteerUserId\":" + monaId + ",\"start\":\"2099-06-01T10:00\",\"end\":\"2099-06-01T12:00\"}")
                .andExpect(status().isConflict());
    }

    /** A workshop on that day, with one task that Mona signed up for. */
    private int createEventWithShift(double price, String day) throws Exception {
        int event = JsonPath.read(call(POST, "/api/events", admin, """
                {"type":"WORKSHOP","title":"Baking","capacity":5,"ticketPrice":%s,"fundTarget":0,"topic":"Bread","instructor":"Sara",
                 "startDateTime":"%sT10:00","endDateTime":"%sT12:00"}""".formatted(price, day, day))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        int task = JsonPath.read(call(POST, "/api/tasks", admin,
                "{\"title\":\"Help\",\"slots\":1,\"eventId\":" + event + "}")
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString(), "$.id");
        call(POST, "/api/tasks/" + task + "/signups", mona, "{\"volunteerUserId\":" + monaId + "}")
                .andExpect(status().isCreated());
        return event;
    }

    @Test
    void programsAreForAdmins() throws Exception {
        call(POST, "/api/programs", mona, "{\"name\":\"Parcels\"}").andExpect(status().isForbidden());
        call(GET, "/api/distributions", mona, "").andExpect(status().isForbidden());
        call(POST, "/api/programs", admin, "{\"name\":\"Parcels\"}").andExpect(status().isCreated());
    }
}
