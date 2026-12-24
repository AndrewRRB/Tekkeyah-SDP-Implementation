package com.tekkeyah.model.lookup;

import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.tekkeyah.model.lookup.LookupField.kind;
import static com.tekkeyah.model.lookup.LookupField.number;
import static com.tekkeyah.model.lookup.LookupField.text;
import static com.tekkeyah.model.lookup.LookupField.yesNo;

/**
 * The lookup tables an admin can manage. Each constant knows its entity class,
 * its extra columns and how to build a new row from the values typed in the form,
 * so a new lookup table is one entity class plus one constant here.
 */
public enum LookupType {

    CITY("City", "Cities", City.class,
            List.of(text("governorate", "Governorate"), number("latitude", "Latitude"), number("longitude", "Longitude"))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new City(name, description, textOf(d, "governorate"), numberOf(d, "latitude"), numberOf(d, "longitude"));
        }
    },
    EVENT_TYPE("Event type", "Event types", EventType.class,
            List.of(kind("FUNDRAISER", "OUTREACH", "WORKSHOP"), yesNo("ticketed", "Needs a ticket"),
                    number("defaultCapacity", "Default capacity"))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new EventType(name, description, kindOf(d), yesNoOf(d, "ticketed"), wholeNumberOf(d, "defaultCapacity"));
        }
    },
    PAYMENT_METHOD("Payment method", "Payment methods", PaymentMethod.class,
            List.of(kind(com.tekkeyah.model.enums.PaymentMethod.class), yesNo("online", "Paid online"),
                    number("processingFee", "Processing fee"))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new PaymentMethod(name, description, kindOf(d), yesNoOf(d, "online"), numberOf(d, "processingFee"));
        }
    },
    DONATION_TYPE("Donation type", "Donation types", DonationType.class,
            List.of(kind(com.tekkeyah.model.enums.DonationType.class), yesNo("requiresPayment", "Needs a payment"),
                    text("receiptTemplate", "Receipt template"))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new DonationType(name, description, kindOf(d), yesNoOf(d, "requiresPayment"), textOf(d, "receiptTemplate"));
        }
    },
    SKILL("Skill", "Skills", Skill.class, List.of()) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new Skill(name, description);
        }
    },
    URGENCY_LEVEL("Urgency level", "Urgency levels", UrgencyLevel.class, List.of(number("rank", "Rank"))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new UrgencyLevel(name, description, wholeNumberOf(d, "rank"));
        }
    },
    PERMISSION("Permission", "Permissions", Permission.class,
            List.of(kind(com.tekkeyah.model.enums.Permission.class))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new Permission(name, description, kindOf(d));
        }
    },
    NOTIFICATION_CHANNEL("Notification channel", "Notification channels", NotificationChannel.class,
            List.of(kind(com.tekkeyah.model.enums.NotificationChannel.class))) {
        @Override
        public LookupEntry create(String name, String description, Map<String, String> d) {
            return new NotificationChannel(name, description, kindOf(d));
        }
    };

    private final String label;
    private final String pluralLabel;
    private final Class<? extends LookupEntry> entityClass;
    private final List<LookupField> fields;

    LookupType(String label, String pluralLabel, Class<? extends LookupEntry> entityClass, List<LookupField> fields) {
        this.label = label;
        this.pluralLabel = pluralLabel;
        this.entityClass = entityClass;
        this.fields = fields;
    }

    /** Builds an unsaved row. Throws IllegalArgumentException when a detail is missing or invalid. */
    public abstract LookupEntry create(String name, String description, Map<String, String> details);

    public static LookupType from(String value) {
        try {
            return valueOf(String.valueOf(value).trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("unknown lookup table: " + value);
        }
    }

    public String getLabel() { return label; }

    public String getPluralLabel() { return pluralLabel; }

    public Class<? extends LookupEntry> getEntityClass() { return entityClass; }

    public List<LookupField> getFields() { return fields; }

    // ------------------------- reading the form values -----------------------

    String kindOf(Map<String, String> details) {
        String kind = textOf(details, "kind").toUpperCase(Locale.ROOT);
        List<String> allowed = getFields().get(0).options();
        if (!allowed.contains(kind)) {
            throw new IllegalArgumentException("kind must be one of " + String.join(", ", allowed));
        }
        return kind;
    }

    static String textOf(Map<String, String> details, String field) {
        String value = details.get(field);
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required");
        }
        if (value.length() > 255) {
            throw new IllegalArgumentException(field + " must be at most 255 characters");
        }
        return value.trim();
    }

    static boolean yesNoOf(Map<String, String> details, String field) {
        return Boolean.parseBoolean(details.get(field));
    }

    static double numberOf(Map<String, String> details, String field) {
        String value = textOf(details, field);
        try {
            double number = Double.parseDouble(value);
            if (Double.isFinite(number)) {
                return number;
            }
        } catch (NumberFormatException e) {
            // reported below
        }
        throw new IllegalArgumentException(field + " must be a number");
    }

    static int wholeNumberOf(Map<String, String> details, String field) {
        String value = textOf(details, field);
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(field + " must be a whole number");
        }
    }
}
