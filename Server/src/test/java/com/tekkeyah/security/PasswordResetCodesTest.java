package com.tekkeyah.security;

import com.tekkeyah.util.PasswordHasher;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.*;

/** Expiry, tries and the hourly limit, with a clock the test can move. */
class PasswordResetCodesTest {

    private static class MovableClock extends Clock {
        Instant now = Instant.parse("2026-12-24T10:00:00Z");

        @Override
        public Instant instant() { return now; }

        @Override
        public ZoneId getZone() { return ZoneOffset.UTC; }

        @Override
        public Clock withZone(ZoneId zone) { return this; }
    }

    private static final int USER = 7;

    private final MovableClock clock = new MovableClock();
    private final PasswordResetCodes codes = new PasswordResetCodes(new PasswordHasher(), clock);

    private static String wrong(String code) {
        return code.equals("000000") ? "000001" : "000000";
    }

    @Test
    void codeIsSixDigitsAndWorksOnceForItsOwnUser() {
        String code = codes.issue(USER).orElseThrow();
        assertTrue(code.matches("[0-9]{6}"));
        assertFalse(codes.redeem(USER + 1, code));
        assertTrue(codes.redeem(USER, code));
        assertFalse(codes.redeem(USER, code));
    }

    @Test
    void codeExpiresAfterTenMinutes() {
        String code = codes.issue(USER).orElseThrow();
        clock.now = clock.now.plus(Duration.ofMinutes(10));
        assertFalse(codes.redeem(USER, code));
    }

    @Test
    void fifthWrongTryClosesTheCode() {
        String code = codes.issue(USER).orElseThrow();
        for (int i = 0; i < 4; i++) {
            assertFalse(codes.redeem(USER, wrong(code)));
        }
        assertTrue(codes.redeem(USER, code), "four wrong tries still leave one");

        String next = codes.issue(USER).orElseThrow();
        for (int i = 0; i < 5; i++) {
            codes.redeem(USER, wrong(next));
        }
        assertFalse(codes.redeem(USER, next));
    }

    @Test
    void onlyThreeCodesAnHourAndTheLastOneStaysValid() {
        codes.issue(USER);
        codes.issue(USER);
        String third = codes.issue(USER).orElseThrow();
        assertTrue(codes.issue(USER).isEmpty());
        assertTrue(codes.redeem(USER, third));
        assertTrue(codes.issue(USER).isEmpty(), "using a code doesn't reset the limit");

        clock.now = clock.now.plus(Duration.ofHours(1));
        assertTrue(codes.issue(USER).isPresent());
    }
}
