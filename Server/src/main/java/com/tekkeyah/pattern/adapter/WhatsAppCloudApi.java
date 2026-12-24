package com.tekkeyah.pattern.adapter;

/**
 * PATTERN : ADAPTER (Adaptee). Stands for Meta's WhatsApp Cloud API, which we
 * cannot change: a JSON document in, an HTTP answer out.
 * No real account is connected.
 */
public interface WhatsAppCloudApi {

    HttpResponse postMessage(String phoneNumberId, String json);

    record HttpResponse(int status, String body) {}
}
