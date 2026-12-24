package com.tekkeyah.security;

import com.tekkeyah.util.PasswordHasher;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The 6-digit codes for "Forgot password?": user id -> latest code (hashed).
 * Kept in memory like LoginTokens, so a restart cancels open codes. A wrong try
 * also has to count when the request fails, and a database row would be rolled
 * back with it.
 */
@Component
public class PasswordResetCodes {

    static final Duration LIFETIME = Duration.ofMinutes(10);
    static final int MAX_TRIES = 5;
    static final int MAX_CODES_PER_HOUR = 3;

    /** hash is null once the code was used or guessed wrong too often. */
    private record Entry(String hash, Instant expiresAt, int triesLeft, List<Instant> issuedAt) {
        Entry closed() {
            return new Entry(null, expiresAt, 0, issuedAt);
        }
    }

    private final Map<Integer, Entry> entries = new ConcurrentHashMap<>();
    private final SecureRandom random = new SecureRandom();
    private final PasswordHasher hasher;
    private final Clock clock;

    @Autowired
    public PasswordResetCodes(PasswordHasher hasher) {
        this(hasher, Clock.systemUTC());
    }

    PasswordResetCodes(PasswordHasher hasher, Clock clock) {
        this.hasher = hasher;
        this.clock = clock;
    }

    /** A new code, replacing the previous one. Empty when the user already got 3 in the last hour. */
    public Optional<String> issue(int userId) {
        // ROOT: an Arabic default locale would print Arabic digits
        String code = String.format(Locale.ROOT, "%06d", random.nextInt(1_000_000));
        String hash = hasher.hash(code);
        Instant now = clock.instant();
        boolean[] issued = {false};
        entries.compute(userId, (id, old) -> {
            List<Instant> recent = new ArrayList<>(old == null ? List.of() : old.issuedAt());
            recent.removeIf(t -> !t.isAfter(now.minus(Duration.ofHours(1))));
            if (recent.size() >= MAX_CODES_PER_HOUR) {
                return old;
            }
            recent.add(now);
            issued[0] = true;
            return new Entry(hash, now.plus(LIFETIME), MAX_TRIES, recent);
        });
        return issued[0] ? Optional.of(code) : Optional.empty();
    }

    /** True once for the right code. Every wrong try counts, and the fifth closes the code. */
    public boolean redeem(int userId, String code) {
        boolean[] accepted = {false};
        entries.computeIfPresent(userId, (id, e) -> {
            if (e.hash() == null || !clock.instant().isBefore(e.expiresAt())) {
                return e.closed();
            }
            if (hasher.matches(code, e.hash())) {
                accepted[0] = true;
                return e.closed();
            }
            return e.triesLeft() <= 1 ? e.closed()
                    : new Entry(e.hash(), e.expiresAt(), e.triesLeft() - 1, e.issuedAt());
        });
        return accepted[0];
    }
}
