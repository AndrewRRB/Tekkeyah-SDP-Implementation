package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.service.RealUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Over HTTP, on H2. Not transactional on purpose: each request commits, as in
 * real life, so undo has to work on rows saved by an earlier request.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AdminControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserRepository userRepository;
    @Autowired private RealUserService users;
    @Autowired private LoginTokens loginTokens;

    private String admin;
    private String city;

    @BeforeEach
    void setUp() {
        long n = System.nanoTime();
        admin = loginTokens.issue(userRepository.save(new Admin("Admin", "admin" + n + "@example.com", null, null)).getUserID());
        city = "City " + n;
    }

    private ResultActions call(HttpMethod method, String path, String token, String body) throws Exception {
        return mvc.perform(request(method, "/api/admin" + path).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body.replace('\'', '"')));
    }

    private ResultActions addCity(String name) throws Exception {
        return call(POST, "/lookups", admin, "{'type':'CITY','name':'" + name + "','description':'first',"
                + "'details':{'governorate':'Giza','latitude':'30','longitude':'31'}}");
    }

    private ResultActions cities() throws Exception {
        return call(GET, "/lookups?type=CITY", admin, "");
    }

    private int idOf(String name) throws Exception {
        List<Integer> ids = JsonPath.read(cities().andReturn().getResponse().getContentAsString(),
                "$[?(@.name=='" + name + "')].id");
        assertEquals(1, ids.size(), name);
        return ids.get(0);
    }

    private ResultActions undo() throws Exception { return call(POST, "/undo", admin, ""); }

    private ResultActions redo() throws Exception { return call(POST, "/redo", admin, ""); }

    @Test
    void deletesALookupThenUndoesIt() throws Exception {
        addCity(city).andExpect(status().isCreated());
        int id = idOf(city);

        call(DELETE, "/lookups/" + id, admin, "").andExpect(status().isOk())
                .andExpect(jsonPath("$.done[0]").value("Delete city \"" + city + "\""));
        cities().andExpect(jsonPath("$[*].name", not(hasItem(city))));

        undo().andExpect(status().isOk())
                .andExpect(jsonPath("$.undone", contains("Delete city \"" + city + "\"")));
        assertEquals(id, idOf(city)); // the same row, not a copy

        redo().andExpect(status().isOk());
        cities().andExpect(jsonPath("$[*].name", not(hasItem(city))));
    }

    @Test
    void addAndRedoAddKeepTheSameRow() throws Exception {
        addCity(city);
        int id = idOf(city);
        undo().andExpect(jsonPath("$.done", empty()));
        cities().andExpect(jsonPath("$[*].name", not(hasItem(city))));
        redo();
        assertEquals(id, idOf(city));
    }

    @Test
    void updateAndDeactivateAreUndoneOneByOne() throws Exception {
        addCity(city);
        int id = idOf(city);
        String entry = "$[?(@.id==" + id + ")]";
        call(PUT, "/lookups/" + id, admin, "{'name':'" + city + " new','description':'second'}").andExpect(status().isOk());
        call(POST, "/lookups/" + id + "/deactivate", admin, "").andExpect(status().isOk());
        cities().andExpect(jsonPath(entry + ".active").value(false))
                .andExpect(jsonPath(entry + ".description").value("second"));

        undo();
        cities().andExpect(jsonPath(entry + ".active").value(true))
                .andExpect(jsonPath(entry + ".name").value(city + " new"));
        undo();
        cities().andExpect(jsonPath(entry + ".name").value(city))
                .andExpect(jsonPath(entry + ".description").value("first"));
    }

    @Test
    void verifiesABeneficiaryThenUndoesIt() throws Exception {
        long n = System.nanoTime();
        int userId = users.createUser("Bassem " + n, "b" + n + "@example.com", "+20", "01111234567",
                NotificationChannel.EMAIL).id();
        users.becomeBeneficiary(userId);
        String person = "$[?(@.name=='Bassem " + n + "')]";
        List<Integer> ids = JsonPath.read(call(GET, "/beneficiaries", admin, "").andReturn().getResponse()
                .getContentAsString(), person + ".id");

        call(POST, "/beneficiaries/" + ids.get(0) + "/verify", admin, "").andExpect(status().isOk());
        call(GET, "/beneficiaries", admin, "").andExpect(jsonPath(person + ".verified").value(true));
        call(POST, "/beneficiaries/" + ids.get(0) + "/verify", admin, "").andExpect(status().isConflict());
        undo();
        call(GET, "/beneficiaries", admin, "").andExpect(jsonPath(person + ".verified").value(false));

        redo();
        users.deleteUser(userId);
        undo().andExpect(status().isOk()); // the account is gone: nothing left to reverse
    }

    @Test
    void entryInUseIsNotDeletedAndNotRecorded() throws Exception {
        String channels = call(GET, "/lookups?type=NOTIFICATION_CHANNEL", admin, "").andReturn().getResponse().getContentAsString();
        List<Integer> email = JsonPath.read(channels, "$[?(@.details.kind=='EMAIL')].id"); // the admin itself uses it
        call(DELETE, "/lookups/" + email.get(0), admin, "").andExpect(status().isConflict())
                .andExpect(jsonPath("$.error", containsString("in use")));
        call(GET, "/history", admin, "").andExpect(jsonPath("$.done", empty()));
    }

    @Test
    void undoIsRefusedWhileTheNameIsTakenAndWorksAfterwards() throws Exception {
        addCity(city);
        call(DELETE, "/lookups/" + idOf(city), admin, "");
        String other = loginTokens.issue(userRepository.save(
                new Admin("Other", "other" + System.nanoTime() + "@example.com", null, null)).getUserID());
        call(POST, "/lookups", other, "{'type':'CITY','name':'" + city
                + "','details':{'governorate':'Giza','latitude':'30','longitude':'31'}}").andExpect(status().isCreated());

        undo().andExpect(status().isConflict());
        call(POST, "/undo", other, "").andExpect(status().isOk());
        undo().andExpect(status().isOk());
    }

    @Test
    void badInputIsRefused() throws Exception {
        addCity(" ").andExpect(status().isBadRequest());
        call(POST, "/lookups", admin, "{'type':'CITY','name':'X'}").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("governorate is required"));
        call(GET, "/lookups?type=PLANET", admin, "").andExpect(status().isBadRequest());
        call(DELETE, "/lookups/999999", admin, "").andExpect(status().isNotFound());
        undo().andExpect(status().isConflict());
    }

    @Test
    void onlyAdminsGetIn() throws Exception {
        long n = System.nanoTime();
        String donor = loginTokens.issue(users.createUser("Donor", "d" + n + "@example.com", "+20", "01001234567",
                NotificationChannel.EMAIL).id());
        for (String path : List.of("/lookup-types", "/lookups?type=CITY", "/beneficiaries", "/history")) {
            call(GET, path, donor, "").andExpect(status().isForbidden());
            call(GET, path, "made-up", "").andExpect(status().isUnauthorized());
        }
        call(POST, "/undo", donor, "").andExpect(status().isForbidden());
        call(DELETE, "/lookups/1", donor, "").andExpect(status().isForbidden());
    }
}
