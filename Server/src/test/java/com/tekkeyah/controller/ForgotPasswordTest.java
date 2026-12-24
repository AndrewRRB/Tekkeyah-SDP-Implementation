package com.tekkeyah.controller;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Forgot password over HTTP. The code is read from the simulated message in the console. */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ForgotPasswordTest {

    private static final String OLD = "old-password";
    private static final String NEW = "new-password";
    private static final Pattern CODE = Pattern.compile("reset code is ([0-9]{6})");

    @Autowired private MockMvc mvc;

    private final String email = "forgot-" + UUID.randomUUID() + "@example.com";

    private ResultActions send(String path, String json) throws Exception {
        return mvc.perform(post("/api/auth/" + path).contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private String signUp(String channel) throws Exception {
        return send("signup", """
                {"fullName":"Forgetful Farah","email":"%s","password":"%s","countryCode":"+20",
                 "phone":"01012345678","channel":"%s","role":"DONOR"}""".formatted(email, OLD, channel))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
    }

    private ResultActions login(String password) throws Exception {
        return send("login", "{\"email\":\"%s\",\"password\":\"%s\"}".formatted(email, password));
    }

    private ResultActions forgot(String address) throws Exception {
        return send("forgot-password", "{\"email\":\"%s\"}".formatted(address));
    }

    private ResultActions reset(String code, String password) throws Exception {
        return send("reset-password", "{\"email\":\"%s\",\"code\":\"%s\",\"newPassword\":\"%s\"}"
                .formatted(email, code, password));
    }

    /** The console line that carried the latest code. */
    private static Matcher lastCode(CapturedOutput out) {
        String line = out.getOut().lines().filter(l -> l.contains("reset code is")).reduce((a, b) -> b).orElseThrow();
        Matcher m = CODE.matcher(line);
        assertTrue(m.find());
        return m;
    }

    @Test
    void codeChangesThePasswordAndEndsOpenLogins(CapturedOutput out) throws Exception {
        String account = signUp("SMS");
        String url = "/api/account/" + JsonPath.<Integer>read(account, "$.id");
        String bearer = "Bearer " + JsonPath.<String>read(account, "$.token");
        mvc.perform(get(url).header("Authorization", bearer)).andExpect(status().isOk());

        forgot(" " + email.toUpperCase() + " ").andExpect(status().isNoContent());
        assertTrue(out.getOut().contains("[SMS SENT] To: +201012345678 | Message: Your Tekkeyah password reset code"));
        String code = lastCode(out).group(1);

        reset(code, "short").andExpect(status().isBadRequest()); // does not use up the code
        reset(code, NEW).andExpect(status().isNoContent());

        login(OLD).andExpect(status().isUnauthorized());
        login(NEW).andExpect(status().isOk());
        mvc.perform(get(url).header("Authorization", bearer)).andExpect(status().isUnauthorized());
        reset(code, "another-password").andExpect(status().isBadRequest());
    }

    @Test
    void wrongTriesCountAcrossRequests(CapturedOutput out) throws Exception {
        signUp("EMAIL");
        forgot(email).andExpect(status().isNoContent());
        String code = lastCode(out).group(1);
        String wrong = code.equals("000000") ? "000001" : "000000";
        for (int i = 0; i < 5; i++) {
            reset(wrong, NEW).andExpect(status().isBadRequest());
        }
        reset(code, NEW).andExpect(status().isBadRequest());
        login(OLD).andExpect(status().isOk());
    }

    @Test
    void unknownEmailGetsTheSameAnswerAndNoMessage(CapturedOutput out) throws Exception {
        forgot("nobody-" + email).andExpect(status().isNoContent());
        assertFalse(out.getOut().contains("reset code is"));
        reset("123456", NEW).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("the code is wrong or has expired"));
    }

    @Test
    void socialMediaUsersGetTheCodeByEmail(CapturedOutput out) throws Exception {
        signUp("SOCIAL_MEDIA");
        forgot(email).andExpect(status().isNoContent());
        assertTrue(out.getOut().contains("[EMAIL SENT] To: " + email + " | Message: Your Tekkeyah password reset code"));
    }
}
