package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.springframework.http.HttpMethod.DELETE;
import static org.springframework.http.HttpMethod.GET;
import static org.springframework.http.HttpMethod.POST;
import static org.springframework.http.HttpMethod.PUT;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A deleted account cannot keep using its old login token. */
@SpringBootTest
@AutoConfigureMockMvc
class DeletedAccountTokenTest {

    private static final String PASSWORD = "correct-horse";

    @Autowired private MockMvc mvc;

    private String email;
    private int id;

    /** Signs up a new donor and returns their login token. */
    private String signUp() throws Exception {
        email = "donor-" + UUID.randomUUID() + "@example.com";
        String json = call(POST, "/api/auth/signup", "", """
                {"fullName":"Test Donor","email":"%s","password":"%s","countryCode":"+20",
                 "phone":"010 1234 5678","role":"DONOR"}""".formatted(email, PASSWORD))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        id = JsonPath.read(json, "$.id");
        return JsonPath.read(json, "$.token");
    }

    private String logIn() throws Exception {
        String json = call(POST, "/api/auth/login", "",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, PASSWORD))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return JsonPath.read(json, "$.token");
    }

    private ResultActions call(HttpMethod method, String url, String token, String body) throws Exception {
        return mvc.perform(request(method, url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    @Test
    void deletedDonorsTokenStopsWorking() throws Exception {
        String token = signUp();
        // A donation means the account is anonymised (row kept), not removed
        call(POST, "/api/donations/meal", token,
                "{\"donorId\":%d,\"mealName\":\"Koshary\",\"mealWeight\":1,\"mealCost\":20}".formatted(id))
                .andExpect(status().isCreated());

        call(DELETE, "/api/account/" + id, token, "{\"password\":\"%s\"}".formatted(PASSWORD))
                .andExpect(status().isNoContent());

        call(GET, "/api/account/" + id, token, "").andExpect(status().isUnauthorized());
        call(GET, "/api/donations/history?donorId=" + id, token, "").andExpect(status().isUnauthorized());
    }
}
