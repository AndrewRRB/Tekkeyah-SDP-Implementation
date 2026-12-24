package com.tekkeyah.pattern.adapter;

import org.springframework.stereotype.Component;

/** A fake WhatsApp for development: prints the message instead of sending it. */
@Component
public class ConsoleWhatsAppApi implements WhatsAppCloudApi {

    @Override
    public HttpResponse postMessage(String phoneNumberId, String json) {
        System.out.println("[WHATSAPP SENT] " + json);
        return new HttpResponse(200, "{}");
    }
}
