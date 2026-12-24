package com.tekkeyah.pattern.adapter;

import com.tekkeyah.pattern.adapter.TwilioRestClient.MessageResource;
import com.tekkeyah.pattern.adapter.TwilioRestClient.PhoneNumber;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.Set;

/**
 * PATTERN : ADAPTER (Adapter). Has the simple MessageGateway shape outside and
 * speaks Twilio inside. SMSNotification never sees Twilio's types.
 */
@Component("smsGateway")
public class SMSGatewayAdapter implements MessageGateway {

    private static final Set<String> NOT_SENT = Set.of("failed", "undelivered", "canceled");

    private final TwilioRestClient client;
    private final String fromNumber;

    public SMSGatewayAdapter(TwilioRestClient client,
                             @Value("${tekkeyah.sms.from:+15005550006}") String fromNumber) {
        this.client = client;
        this.fromNumber = fromNumber;
    }

    @Override
    public boolean sendText(String phone, String text) {
        MessageResource answer = client.createMessage(new PhoneNumber(phone), new PhoneNumber(fromNumber), text);
        return !NOT_SENT.contains(answer.status());
    }
}
