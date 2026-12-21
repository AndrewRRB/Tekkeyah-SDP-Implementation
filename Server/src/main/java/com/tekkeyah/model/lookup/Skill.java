package com.tekkeyah.model.lookup;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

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
}
