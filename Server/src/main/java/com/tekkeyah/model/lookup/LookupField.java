package com.tekkeyah.model.lookup;

import java.util.Arrays;
import java.util.List;

/** Describes one extra column of a lookup table, so the admin page can draw its form. */
public record LookupField(String name, String label, Input input, List<String> options) {

    public enum Input { TEXT, NUMBER, BOOLEAN, CHOICE }

    static LookupField text(String name, String label) {
        return new LookupField(name, label, Input.TEXT, List.of());
    }

    static LookupField number(String name, String label) {
        return new LookupField(name, label, Input.NUMBER, List.of());
    }

    static LookupField yesNo(String name, String label) {
        return new LookupField(name, label, Input.BOOLEAN, List.of());
    }

    static LookupField kind(String... options) {
        return new LookupField("kind", "Kind", Input.CHOICE, List.of(options));
    }

    static LookupField kind(Class<? extends Enum<?>> values) {
        return kind(Arrays.stream(values.getEnumConstants()).map(Enum::name).toArray(String[]::new));
    }
}
