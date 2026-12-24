package com.tekkeyah.model.lookup;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.Map;

/** Lookup table: the channels a user can be notified on. The kind matches enums.NotificationChannel. */
@Entity
@Table(name = "notification_channels")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class NotificationChannel extends LookupEntry {

    private String kind;

    protected NotificationChannel() {}

    public NotificationChannel(String name, String description, String kind) {
        super(name, description);
        this.kind = kind;
    }

    @Override
    public LookupType getType() { return LookupType.NOTIFICATION_CHANNEL; }

    @Override
    public String getKind() { return kind; }

    @Override
    public Map<String, Object> getDetails() { return Map.of("kind", kind); }
}
