package com.tekkeyah.util;

/** Joins a country code and a typed phone number: ("+20", "010 1234 5678") -> "+201012345678". */
public final class PhoneNumbers {

    private PhoneNumbers() {}

    /** Returns null for a blank phone (it is optional). */
    public static String join(String countryCode, String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        if (countryCode == null || !countryCode.matches("\\+[0-9]{1,3}")) {
            throw new IllegalArgumentException("a country code such as +20 is required");
        }
        String digits = phone.replaceAll("[\\s\\-()]", "").replaceFirst("^0", "");
        if (!digits.matches("[0-9]{7,12}")) {
            throw new IllegalArgumentException("phone number must be 7 to 12 digits");
        }
        return countryCode + digits;
    }
}
