package com.tekkeyah.pattern.adapter;

import org.springframework.stereotype.Component;

import java.util.UUID;

/** A fake Twilio for development: prints the SMS instead of sending it. */
@Component
public class ConsoleTwilioClient implements TwilioRestClient {

    @Override
    public MessageResource createMessage(PhoneNumber to, PhoneNumber from, String body) {
        System.out.println("[SMS SENT] To: " + to.endpoint() + " | Message: " + body);
        return new MessageResource("SM" + UUID.randomUUID(), "queued");
    }
}
