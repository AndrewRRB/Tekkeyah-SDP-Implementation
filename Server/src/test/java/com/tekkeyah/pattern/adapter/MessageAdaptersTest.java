package com.tekkeyah.pattern.adapter;

import com.tekkeyah.model.entity.User;
import com.tekkeyah.pattern.adapter.TwilioRestClient.MessageResource;
import com.tekkeyah.pattern.adapter.TwilioRestClient.PhoneNumber;
import com.tekkeyah.pattern.adapter.WhatsAppCloudApi.HttpResponse;
import com.tekkeyah.pattern.strategy.SMSNotification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** One call for us, two very different calls for the vendors. */
class MessageAdaptersTest {

    private static final String PHONE = "+201012345678";

    @Test
    void smsReachesTwilioInItsOwnTypes() {
        List<Object> sent = new ArrayList<>();
        MessageGateway sms = new SMSGatewayAdapter((to, from, body) -> {
            sent.addAll(List.of(to, from, body));
            return new MessageResource("SM1", "queued");
        }, "+15005550006");

        assertTrue(sms.sendText(PHONE, "Hello"));
        assertEquals(List.of(new PhoneNumber(PHONE), new PhoneNumber("+15005550006"), "Hello"), sent);
    }

    @ParameterizedTest
    @CsvSource({"queued, true", "sent, true", "failed, false", "undelivered, false"})
    void twilioStatusBecomesYesOrNo(String status, boolean expected) {
        MessageGateway sms = new SMSGatewayAdapter((to, from, body) -> new MessageResource("SM1", status), "+1");
        assertEquals(expected, sms.sendText(PHONE, "Hello"));
    }

    @Test
    void whatsAppGetsATemplateInJson() {
        List<String> sent = new ArrayList<>();
        MessageGateway whatsApp = new WhatsAppCloudAdapter((id, json) -> {
            sent.addAll(List.of(id, json));
            return new HttpResponse(200, "{}");
        }, "42");
        String text = "Event \"Iftar\" is cancelled\nSorry!"; // quotes and a new line must survive

        assertTrue(whatsApp.sendText(PHONE, text));
        assertEquals("42", sent.get(0));
        JsonNode json = JsonMapper.shared().readTree(sent.get(1));
        assertEquals("whatsapp", json.path("messaging_product").asString());
        assertEquals(PHONE, json.path("to").asString());
        assertEquals("template", json.path("type").asString());
        assertEquals(text, json.at("/template/components/0/parameters/0/text").asString());
    }

    @ParameterizedTest
    @CsvSource({"200, true", "400, false", "500, false"})
    void whatsAppHttpStatusBecomesYesOrNo(int status, boolean expected) {
        MessageGateway whatsApp = new WhatsAppCloudAdapter((id, json) -> new HttpResponse(status, "{}"), "42");
        assertEquals(expected, whatsApp.sendText(PHONE, "Hello"));
    }

    @Test
    void aUserWithoutAPhoneIsSkipped() {
        SMSNotification sms = new SMSNotification((phone, text) -> {
            throw new AssertionError("nothing to send to");
        });
        assertDoesNotThrow(() -> sms.send(new User("Mona", "mona@example.com", null, sms), "Hello"));
    }
}
