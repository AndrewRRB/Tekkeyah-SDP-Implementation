package com.tekkeyah.config;

import com.tekkeyah.model.entity.Admin;
import com.tekkeyah.repository.UserRepository;
import com.tekkeyah.util.PasswordHasher;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.Locale;

/**
 * Sign-up never creates admins, so the first one comes from the settings:
 * TEKKEYAH_ADMIN_EMAIL and TEKKEYAH_ADMIN_PASSWORD (in Server/.env, not in Git).
 * Does nothing when they are missing or the email already has an account.
 */
@Component
public class AdminAccountSeeder implements ApplicationRunner {

    private final UserRepository users;
    private final PasswordHasher passwordHasher;
    private final String email;
    private final String password;

    public AdminAccountSeeder(UserRepository users, PasswordHasher passwordHasher,
                              @Value("${TEKKEYAH_ADMIN_EMAIL:}") String email,
                              @Value("${TEKKEYAH_ADMIN_PASSWORD:}") String password) {
        this.users = users;
        this.passwordHasher = passwordHasher;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isEmpty() || password.isEmpty() || users.existsByEmail(email)) {
            return;
        }
        Admin admin = new Admin("Tekkeyah Admin", email, null, null);
        admin.setPasswordHash(passwordHasher.hash(password));
        users.save(admin);
    }
}
