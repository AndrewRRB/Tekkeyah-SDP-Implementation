package com.tekkeyah.model.DTO;

import java.time.LocalDateTime;

/**
 * Body of POST /api/tasks/{id}/signups. start and end are optional when the
 * task belongs to an event: the event's times are used.
 */
public record SignUpRequest(Integer volunteerUserId, LocalDateTime start, LocalDateTime end) {
import com.tekkeyah.model.enums.AccountRole;
import com.tekkeyah.model.enums.NotificationChannel;

/**
 * POST /api/auth/signup body. "phone", "channel" and "role" are optional
 * (channel defaults to EMAIL, role defaults to DONOR). "countryCode" is the dial
 * code, e.g. "+20".
 */
public record SignUpRequest(String fullName,
                            String email,
                            String password,
                            String countryCode,
                            String phone,
                            NotificationChannel channel,
                            AccountRole role) {
}
