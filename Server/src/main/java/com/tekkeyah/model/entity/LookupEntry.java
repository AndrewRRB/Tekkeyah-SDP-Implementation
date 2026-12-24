package com.tekkeyah.model.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/**
 * PART : LookupEntry {abstract}, in the ADMIN SERVICES (lookup tables) box
 *
 * One admin-editable row of a lookup table. Each subclass has its own table
 * and adds its own columns. A deactivated row stays in the database, so
 * records that already point at it keep working, but it can't be picked again.
 *
 * The diagram's isInUse() is not here yet: only LookupTableService.remove()
 * needs it, and that comes with the admin panel.
 */
@MappedSuperclass
public abstract class LookupEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected int id;

    @Column(nullable = false)
    protected String name;

    protected String description;

    @Column(nullable = false)
    protected boolean active = true;

    @Column(name = "created_at", nullable = false)
    protected LocalDateTime createdAt = LocalDateTime.now();

    protected LookupEntry() {}

    protected LookupEntry(String name, String description) {
        rename(name);
        this.description = description;
    }

    public void activate() { active = true; }

    public void deactivate() { active = false; }

    public void rename(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name.trim();
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public boolean isActive() { return active; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
