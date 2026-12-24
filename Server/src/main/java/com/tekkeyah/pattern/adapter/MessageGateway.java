package com.tekkeyah.pattern.adapter;

/**
 * PATTERN : ADAPTER (Target). What the notification strategies want from any
 * message company: one simple call.
 */
public interface MessageGateway {

    /** True when the company accepted the message. */
    boolean sendText(String phone, String text);
}
