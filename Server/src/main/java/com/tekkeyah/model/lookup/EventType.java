package com.tekkeyah.model.lookup;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Lookup table: event types. The kind is one of the names the events module uses
 * to pick an EventCreator (FUNDRAISER, OUTREACH, WORKSHOP).
 */
@Entity
@Table(name = "event_types")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class EventType extends LookupEntry {

    private String kind;
    private boolean ticketed;
    private int defaultCapacity;

    protected EventType() {}

    public EventType(String name, String description, String kind, boolean ticketed, int defaultCapacity) {
        super(name, description);
        if (defaultCapacity < 1) {
            throw new IllegalArgumentException("default capacity must be at least 1");
        }
        this.kind = kind;
        this.ticketed = ticketed;
        this.defaultCapacity = defaultCapacity;
    }

    @Override
    public LookupType getType() { return LookupType.EVENT_TYPE; }

    @Override
    public String getKind() { return kind; }

    @Override
    public Map<String, Object> getDetails() {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("kind", kind);
        details.put("ticketed", ticketed);
        details.put("defaultCapacity", defaultCapacity);
        return details;
    }

    public boolean isTicketed() { return ticketed; }

    public int getDefaultCapacity() { return defaultCapacity; }
}
