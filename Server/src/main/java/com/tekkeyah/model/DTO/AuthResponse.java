package com.tekkeyah.model.DTO;

import com.tekkeyah.model.enums.NotificationChannel;

/**
 * The user's public details plus a display role. Sign-up / login also fill in
 * "token" (the login token); account endpoints leave it null.
 * Never contains the password hash.
 */
public record AuthResponse(int id,
                           String name,
                           String email,
                           String phone,
                           NotificationChannel channel,
                           String role,
                           boolean admin,
                           boolean donor,
                           boolean volunteer,
                           boolean beneficiary,
                           double totalDonated,
                           String token) {

    public static AuthResponse from(UserResponse u) {
        return from(u, null);
    }

    public static AuthResponse from(UserResponse u, String token) {
        return new AuthResponse(u.id(), u.name(), u.email(), u.phone(), u.channel(),
                displayRole(u), u.admin(), u.donor(), u.volunteer(), u.beneficiary(),
                u.totalDonated(), token);
    }

    private static String displayRole(UserResponse u) {
        if (u.admin()) return "Admin";
        if (u.donor()) return "Donor";
        if (u.volunteer()) return "Volunteer";
        if (u.beneficiary()) return "Beneficiary";
        return "Member";
    }
}
