package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Over HTTP: login token -> UserServiceProxy -> RealUserService -> database (H2). */
@SpringBootTest
@AutoConfigureMockMvc
class AccountAccessTest {

    private static final String PASSWORD = "correct-horse";

    private record Account(int id, String email, String token) {}

    @Autowired private MockMvc mvc;

    private Account a;
    private Account b;

    @BeforeEach
    void twoDonors() throws Exception {
        a = signUp();
        b = signUp();
    }

    private Account signUp() throws Exception {
        String email = "donor-" + UUID.randomUUID() + "@example.com";
        String json = call(POST, "/api/auth/signup", "", """
                {"fullName":"Test Donor","email":"%s","password":"%s","countryCode":"+20",
                 "phone":"010 1234 5678","role":"DONOR"}""".formatted(email, PASSWORD))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.phone").value("+201012345678"))
                .andReturn().getResponse().getContentAsString();
        return new Account(JsonPath.read(json, "$.id"), email, JsonPath.read(json, "$.token"));
    }

    private ResultActions call(HttpMethod method, String url, String token, String body) throws Exception {
        return mvc.perform(request(method, url).header("Authorization", "Bearer " + token)
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    private ResultActions login(String email, String password) throws Exception {
        return call(POST, "/api/auth/login", "",
                "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    @Test
    void donorOnlyReachesOwnAccount() throws Exception {
        call(GET, "/api/account/" + a.id(), a.token(), "").andExpect(status().isOk());
        call(GET, "/api/account/" + b.id(), a.token(), "").andExpect(status().isForbidden());
        call(GET, "/api/users/" + b.id(), a.token(), "").andExpect(status().isForbidden());
        call(GET, "/api/users", a.token(), "").andExpect(status().isForbidden());
    }

    @Test
    void notLoggedInIs401() throws Exception {
        mvc.perform(request(GET, "/api/account/" + a.id())).andExpect(status().isUnauthorized());
        call(GET, "/api/account/" + a.id(), "made-up", "").andExpect(status().isUnauthorized());
    }

    @Test
    void accountPageOperations() throws Exception {
        String url = "/api/account/" + a.id();
        call(PUT, url + "/profile", a.token(), """
                {"fullName":"New Name","email":"%s","countryCode":"+966","phone":"050 123 4567"}"""
                .formatted(a.email())).andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("+966501234567"));
        call(PUT, url + "/channel", a.token(), "{\"channel\":\"SMS\"}").andExpect(status().isOk());

        String passwords = "{\"currentPassword\":\"%s\",\"newPassword\":\"brand-new-pw\"}";
        call(PUT, url + "/password", a.token(), passwords.formatted("wrong")).andExpect(status().isBadRequest());
        call(PUT, url + "/password", a.token(), passwords.formatted(PASSWORD)).andExpect(status().isNoContent());
        login(a.email(), "brand-new-pw").andExpect(status().isOk()).andExpect(jsonPath("$.token").isString());

        call(DELETE, url, a.token(), "{\"password\":\"wrong\"}").andExpect(status().isBadRequest());
        call(DELETE, url, a.token(), "{\"password\":\"brand-new-pw\"}").andExpect(status().isNoContent());
        call(GET, url, a.token(), "").andExpect(status().isUnauthorized());
    }

    @Test
    void donorOnlyReachesOwnDonations() throws Exception {
        String meal = "{\"userId\":%s,\"name\":\"Koshary\",\"mealWeight\":1,\"mealCost\":20}";
        call(POST, "/api/donations/meal", a.token(), meal.formatted(b.id())).andExpect(status().isForbidden());
        call(POST, "/api/donations/meal", a.token(), meal.formatted("null")).andExpect(status().isBadRequest());
        call(POST, "/api/donations/monetary", a.token(), "{\"userId\":%d,\"amount\":5}".formatted(b.id()))
                .andExpect(status().isForbidden());
        call(POST, "/api/donations/in-kind", a.token(), "{\"userId\":%d,\"items\":[\"rice\"],\"estimatedValue\":5}".formatted(b.id()))
                .andExpect(status().isForbidden());
        String json = call(POST, "/api/donations/meal", b.token(), meal.formatted(b.id()))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        String donation = "/api/donations/" + JsonPath.read(json, "$.donationId");

        call(GET, donation, b.token(), "").andExpect(status().isOk());
        call(GET, donation, a.token(), "").andExpect(status().isForbidden());
        call(GET, "/api/donations?userId=" + a.id(), a.token(), "").andExpect(status().isOk());
        call(GET, "/api/donations?userId=" + b.id(), a.token(), "").andExpect(status().isForbidden());
        mvc.perform(request(GET, "/api/donations?userId=" + b.id())).andExpect(status().isUnauthorized());
        mvc.perform(request(GET, donation)).andExpect(status().isUnauthorized());
    }
}
