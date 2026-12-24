package com.tekkeyah.pattern.adapter;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;

/**
 * PATTERN : ADAPTER (Adapter). Same MessageGateway shape as SMSGatewayAdapter,
 * but WhatsApp wants a JSON document and answers with an HTTP status.
 */
@Component("whatsAppGateway")
public class WhatsAppCloudAdapter implements MessageGateway {

    private final WhatsAppCloudApi api;
    private final String phoneNumberId;

    public WhatsAppCloudAdapter(WhatsAppCloudApi api,
                                @Value("${tekkeyah.whatsapp.phone-number-id:demo-number}") String phoneNumberId) {
        this.api = api;
        this.phoneNumberId = phoneNumberId;
    }

    @Override
    public boolean sendText(String phone, String text) {
        int status = api.postMessage(phoneNumberId, toTemplateJson(phone, text)).status();
        return status >= 200 && status < 300;
    }

    /** WhatsApp only lets a business start a chat with a template approved beforehand. */
    private String toTemplateJson(String phone, String text) {
        return JsonMapper.shared().writeValueAsString(Map.of(
                "messaging_product", "whatsapp",
                "to", phone,
                "type", "template",
                "template", Map.of(
                        "name", "tekkeyah_notice",
                        "language", Map.of("code", "en"),
                        "components", List.of(Map.of(
                                "type", "body",
                                "parameters", List.of(Map.of("type", "text", "text", text)))))));
    }
}
