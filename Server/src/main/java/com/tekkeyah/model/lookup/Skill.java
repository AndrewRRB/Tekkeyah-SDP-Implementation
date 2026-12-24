package com.tekkeyah.model.lookup;

import jakarta.persistence.*;

import java.util.Arrays;
import java.util.Locale;

/** Lookup table: skills a volunteer can declare. */
@Entity
@Table(name = "skills")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class Skill extends LookupEntry {

    protected Skill() {}

    public Skill(String name, String description) {
        super(name, description);
    }

    @Override
    public LookupType getType() { return LookupType.SKILL; }

    /** Volunteer profiles store enums.Skill, matched by name ("First aid" is FIRST_AID). Null when there is none. */
    @Override
    public String getKind() {
        String constant = getName().toUpperCase(Locale.ROOT).replaceAll("[^A-Z0-9]+", "_");
        return Arrays.stream(com.tekkeyah.model.enums.Skill.values()).map(Enum::name)
                .filter(constant::equals).findFirst().orElse(null);
    }
}
