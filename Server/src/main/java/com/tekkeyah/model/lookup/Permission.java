package com.tekkeyah.model.lookup;

import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.util.Map;

/** Lookup table: permissions an admin or a volunteer role can hold. The kind matches enums.Permission. */
@Entity
@Table(name = "permissions")
@PrimaryKeyJoinColumn(name = "lookup_id")
public class Permission extends LookupEntry {

    private String kind;

    protected Permission() {}

    public Permission(String name, String description, String kind) {
        super(name, description);
        this.kind = kind;
    }

    @Override
    public LookupType getType() { return LookupType.PERMISSION; }

    @Override
    public String getKind() { return kind; }

    @Override
    public Map<String, Object> getDetails() { return Map.of("kind", kind); }
}
