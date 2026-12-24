package com.tekkeyah.model.lookup;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * ============================================================================
 * PATTERN : COMMAND (this class is a RECEIVER)
 * PART    : LookupEntry, in the ADMIN SERVICES (lookup tables) box
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   One admin-editable value, such as the city "Giza". Every lookup table
 *   (City, EventType, Skill, ...) is a subclass joined to lookup_entries.
 *
 * TWO FLAGS
 *   active  : false hides the value from forms, the admin still sees it.
 *   deleted : soft delete. The row stays in the table, because undoing a
 *             delete is impossible once the row is gone.
 * ============================================================================
 */
@Entity
@Table(name = "lookup_entries")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class LookupEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "lookup_id")
    protected int id;

    @Column(name = "name", nullable = false)
    protected String name;

    @Column(name = "description")
    protected String description;

    @Column(name = "active", nullable = false)
    protected boolean active = true;

    @Column(name = "deleted", nullable = false)
    protected boolean deleted;

    @Column(name = "created_at", nullable = false)
    protected LocalDateTime createdAt = LocalDateTime.now();

    // Filled in by LookupTableService, which can see the tables that use this value.
    @Transient
    private boolean inUse;

    protected LookupEntry() {}

    protected LookupEntry(String name, String description) {
        rename(name);
        setDescription(description);
    }

    /** Which lookup table this value belongs to. */
    public abstract LookupType getType();

    /** The built-in behaviour behind the value (FUNDRAISER, CARD, ...), or null when it has none. */
    public String getKind() { return null; }

    /** The extra columns of the concrete table, for display. */
    public Map<String, Object> getDetails() { return Map.of(); }

    public void activate() { active = true; }

    public void deactivate() { active = false; }

    public void rename(String newName) {
        if (newName == null || newName.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        name = requireShort(newName.trim(), "name");
    }

    public boolean isInUse() { return inUse; }

    public void setInUse(boolean inUse) { this.inUse = inUse; }

    public int getId() { return id; }

    public String getName() { return name; }

    public String getDescription() { return description; }

    public void setDescription(String description) {
        this.description = (description == null) ? "" : requireShort(description.trim(), "description");
    }

    public boolean isActive() { return active; }

    public boolean isDeleted() { return deleted; }

    public void setDeleted(boolean deleted) { this.deleted = deleted; }

    public LocalDateTime getCreatedAt() { return createdAt; }

    /** 255 is the column length. */
    private static String requireShort(String value, String field) {
        if (value.length() > 255) {
            throw new IllegalArgumentException(field + " must be at most 255 characters");
        }
        return value;
    }
}
