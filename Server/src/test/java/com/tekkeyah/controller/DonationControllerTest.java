package com.tekkeyah.controller;

import com.tekkeyah.model.enums.NotificationChannel;
import com.tekkeyah.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.time.Year;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Full stack on H2: DonationController -> DonationServiceFacade -> creators, payment, JPA. */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class DonationControllerTest {

    @Autowired private MockMvc mvc;
    @Autowired private UserService users;

    private int donorId;
    private int beneficiaryId;

    @BeforeEach
    void setUp() {
        long n = System.nanoTime();
        donorId = users.createUser("Donor Dina", "dina" + n + "@example.com", "01000000000", NotificationChannel.EMAIL).id();
        beneficiaryId = users.createUser("Beneficiary Bassem", "bassem" + n + "@example.com", "01100000000", NotificationChannel.SMS).id();
        users.becomeBeneficiary(beneficiaryId);
    }

    private static String json(String s) {
        return s.replace('\'', '"');
    }

    @Test
    void monetaryDonationIsPaidReceiptedAndDirectedToABeneficiary() throws Exception {
        mvc.perform(post("/api/donations/monetary").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'beneficiaryId':" + beneficiaryId
                                + ",'amount':250,'paymentMethod':'CARD'}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.type").value("Monetary"))
                .andExpect(jsonPath("$.amount").value(250.0))
                .andExpect(jsonPath("$.transactionRef", startsWith("PAY-")))
                .andExpect(jsonPath("$.beneficiary").value("Beneficiary Bassem"))
                .andExpect(jsonPath("$.receiptNumber", startsWith("TK-")));

        mvc.perform(get("/api/donations/beneficiaries"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].userId", hasItem(beneficiaryId)));
    }

    @Test
    void historyReceiptAndTaxDocumentCoverAllThreeTypes() throws Exception {
        mvc.perform(post("/api/donations/monetary").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'amount':100,'paymentMethod':'CASH'}")))
                .andExpect(status().isCreated());
        mvc.perform(post("/api/donations/meal").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'name':'Lentil soup','mealWeight':8,'mealCost':60}")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealWeight").value(8.0));
        String inKind = mvc.perform(post("/api/donations/in-kind").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'items':['Blanket','Heater'],'estimatedValue':40}")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        int inKindId = Integer.parseInt(inKind.replaceAll(".*\"donationId\":(\\d+).*", "$1"));

        mvc.perform(get("/api/donations").param("userId", String.valueOf(donorId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(3)));

        mvc.perform(get("/api/donations/" + inKindId + "/receipt"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Donation type: InKind")))
                .andExpect(content().string(containsString("tax-deductible")));

        int year = Year.now().getValue();
        for (int i = 0; i < 2; i++) { // a second document for the same year must also work
            mvc.perform(post("/api/donations/tax-documents").contentType(MediaType.APPLICATION_JSON)
                            .content(json("{'userId':" + donorId + ",'year':" + year + "}")))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.receiptCount").value(3))
                    .andExpect(jsonPath("$.totalDeductible").value(200.0))
                    .andExpect(jsonPath("$.document", containsString("Tax year: " + year)));
        }
    }

    @Test
    void badInputIsRejected() throws Exception {
        mvc.perform(post("/api/donations/monetary").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'amount':-5}")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/donations/meal").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'name':'Soup','mealWeight':0,'mealCost':10}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("mealWeight")));
        mvc.perform(post("/api/donations/monetary").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'amount':10,'beneficiaryId':" + donorId + "}")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error", containsString("not a beneficiary")));
        mvc.perform(post("/api/donations/tax-documents").contentType(MediaType.APPLICATION_JSON)
                        .content(json("{'userId':" + donorId + ",'year':" + Year.now().getValue() + "}")))
                .andExpect(status().isBadRequest()); // never donated
    }
}
