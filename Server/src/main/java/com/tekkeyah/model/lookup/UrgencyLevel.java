package com.tekkeyah.model.lookup;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.Map;

/** Lookup table: how urgent a request is. A higher rank is more urgent. */
@Entity
@Table(name = "urgency_levels")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class UrgencyLevel extends LookupEntry {

    @Column(name = "urgency_rank") // RANK is a reserved word in some databases
    private int rank;

    protected UrgencyLevel() {}

    public UrgencyLevel(String name, String description, int rank) {
        super(name, description);
        this.rank = rank;
    }

    @Override
    public LookupType getType() { return LookupType.URGENCY_LEVEL; }

    @Override
    public Map<String, Object> getDetails() { return Map.of("rank", rank); }

    public int getRank() { return rank; }
}
