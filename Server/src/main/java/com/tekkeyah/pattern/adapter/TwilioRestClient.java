package com.tekkeyah.pattern.adapter;

/**
 * PATTERN : ADAPTER (Adaptee). Stands for Twilio's own SDK, which we cannot
 * change: its own phone type, a sender on every call, an object as the answer.
 * No real account is connected.
 */
public interface TwilioRestClient {

    MessageResource createMessage(PhoneNumber to, PhoneNumber from, String body);

    record PhoneNumber(String endpoint) {}

    /** status is Twilio's word, such as "queued", "sent" or "failed". */
    record MessageResource(String sid, String status) {}
}
