package com.tekkeyah.model.DTO;

/** reason is optional and is included in the message to attendees. */
public record CancelEventRequest(String reason) {
}
