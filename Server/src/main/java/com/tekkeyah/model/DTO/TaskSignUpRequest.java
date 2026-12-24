package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

/**
 * Body of POST /api/tasks/{id}/signups. start and end are optional when the
 * task belongs to an event: the event's times are used.
 * (Not the account sign-up form; that one is SignUpRequest.)
 */
public record TaskSignUpRequest(Integer volunteerUserId, LocalDateTime start, LocalDateTime end) {
}
