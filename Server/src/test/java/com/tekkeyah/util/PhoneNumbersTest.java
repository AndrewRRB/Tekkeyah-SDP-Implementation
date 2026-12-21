package com.tekkeyah.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhoneNumbersTest {

    @Test
    void joinsCodeAndNumber() {
        assertEquals("+201012345678", PhoneNumbers.join("+20", "010 1234 5678"));
        assertEquals("+966501234567", PhoneNumbers.join("+966", "(050) 123-4567"));
        assertNull(PhoneNumbers.join("+20", " "));
    }

    @Test
    void rejectsBadInput() {
        assertThrows(IllegalArgumentException.class, () -> PhoneNumbers.join("+20", "12345"));
        assertThrows(IllegalArgumentException.class, () -> PhoneNumbers.join("+20", "010 1234 567a"));
        assertThrows(IllegalArgumentException.class, () -> PhoneNumbers.join(null, "010 1234 5678"));
    }
}
