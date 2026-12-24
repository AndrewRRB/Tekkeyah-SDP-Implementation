package com.tekkeyah.controller;

import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.repository.BeneficiaryProfileRepository;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.security.LoginTokens;
import com.tekkeyah.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Full stack on H2: controller -> DonationServiceFacade -> creators, payment,
 * JPA. Each test runs in a transaction that is rolled back.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DonationControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserService users;
    @Autowired private LoginTokens loginTokens;
    @Autowired private UserRepository userRepository;
    @Autowired private BeneficiaryProfileRepository beneficiaries;

    private int donorId;
    private int beneficiaryId;
    private String token;

    @BeforeEach
    void setUp() {
        long n = System.nanoTime();
        donorId = users.createUser("Donor Dina", "dina" + n + "@example.com", "+20", "01001234567", NotificationChannel.EMAIL).id();
        beneficiaryId = users.createUser("Beneficiary Bassem", "bassem" + n + "@example.com", "+20", "01111234567", NotificationChannel.SMS).id();
        users.becomeBeneficiary(beneficiaryId);
        verify(beneficiaryId);
        token = "Bearer " + loginTokens.issue(donorId);
    }

    private void verify(int userId) {
        var profile = userRepository.findById(userId).orElseThrow().getBeneficiaryProfile();
        profile.setVerified(true);
        beneficiaries.save(profile);
    }

    private static String json(String s) {
        return s.replace('\'', '"');
    }

    @Test
    void monetaryDonationIsPaidReceiptedAndCounted() throws Exception {
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'beneficiaryId':" + beneficiaryId
                                + ",'amount':250,'paymentMethod':'Credit / Debit Card'}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.donationType").value("Monetary"))
                .andExpect(jsonPath("$.amount").value(250.0))
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.paymentMethod").value("CardPayment"))
                .andExpect(jsonPath("$.beneficiary").value("Beneficiary Bassem"))
                .andExpect(jsonPath("$.receiptNumber", startsWith("TK-")));

        mvc.perform(get("/api/users/" + donorId).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(jsonPath("$.donor").value(true))
                .andExpect(jsonPath("$.totalDonated").value(250.0));
    }

    @Test
    void historyReceiptAndTaxDocumentCoverAllThreeTypes() throws Exception {
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'amount':100,'paymentMethod':'CASH'}")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/donations/meal").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'mealName':'Lentil soup','mealWeight':8,'mealCost':60}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.donationType").value("Meal"));
        String inKind = mvc.perform(post("/api/donations/in-kind").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'items':['Blanket','Heater'],'estimatedValue':40}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.description").value("Blanket, Heater"))
                .andReturn().getResponse().getContentAsString();
        int inKindId = Integer.parseInt(inKind.replaceAll(".*\"donationId\":(\\d+).*", "$1"));

        mvc.perform(get("/api/donations/history").header(HttpHeaders.AUTHORIZATION, token).param("donorId", String.valueOf(donorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(get("/api/donations/" + inKindId + "/receipt").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Donation type: In-Kind")))
                .andExpect(content().string(containsString("tax-deductible")));

        int year = Year.now().getValue();
        mvc.perform(post("/api/donations/tax-documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'year':" + year + "}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.receiptCount").value(3))
                .andExpect(jsonPath("$.totalDeductible").value(200.0))
                .andExpect(jsonPath("$.document", containsString("Tax year: " + year)));

        // A second tax document for the same year must also work (receipts can be reused).
        mvc.perform(post("/api/donations/tax-documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'year':" + year + "}")))
                .andExpect(status().isCreated());
    }

    @Test
    void beneficiariesAreListedByNameForLoggedInUsersOnly() throws Exception {
        mvc.perform(get("/api/donations/beneficiaries").header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].userId", hasItem(beneficiaryId)))
                .andExpect(jsonPath("$[*].userId", not(hasItem(donorId))))
                .andExpect(jsonPath("$[?(@.userId == " + beneficiaryId + ")].name", hasItem("Beneficiary Bassem")))
                .andExpect(jsonPath("$[*].email").doesNotExist());

        mvc.perform(get("/api/donations/beneficiaries"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void badInputIsRejectedAndNothingIsRecorded() throws Exception {
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'amount':-5}")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'amount':10}")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'amount':10,'beneficiaryId':" + donorId + "}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("not a beneficiary")));
        mvc.perform(post("/api/donations/in-kind").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'items':[]}")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/donations/monetary").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':999999,'amount':10}")))
                .andExpect(status().isForbidden()); // the login check refuses another user's id

        mvc.perform(get("/api/donations/history").header(HttpHeaders.AUTHORIZATION, token).param("donorId", String.valueOf(donorId)))
                .andExpect(jsonPath("$", hasSize(0)));
        mvc.perform(post("/api/donations/tax-documents").header(HttpHeaders.AUTHORIZATION, token).contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'donorId':" + donorId + ",'year':" + Year.now().getValue() + "}")))
                .andExpect(status().isNotFound());
    }
}
