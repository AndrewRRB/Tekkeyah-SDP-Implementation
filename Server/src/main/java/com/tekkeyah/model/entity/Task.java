package com.tekkeyah.model.entity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.pattern.strategy.VolunteerPool;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : client of the STRATEGY pattern (asks VolunteerPool for volunteers)
 * PART    : Task, in the VOLUNTEER MANAGEMENT box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   One piece of volunteer work, usually inside an Event ("drive meals to
 *   site B"). It needs at least one of requiredSkills and has a fixed number
 *   of slots.
 *
 * HOW IT CONNECTS
 *   - VolunteerProfile works on it (assignees, 0..*).
 *   - VolunteerShift records the hours a volunteer spent on it.
 *   - notifyAvailableVolunteers(pool) asks the VolunteerPool (the Strategy
 *     CONTEXT) for eligible volunteers in ranked order and notifies each one
 *     through User.notify(), i.e. through their NotificationStrategy.
 * ============================================================================
 */
@Entity
@Table(name = "tasks")
public class Task {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "task_id")
    private int taskID;

    @Column(name = "title", nullable = false)
    private String title;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "task_required_skills", joinColumns = @JoinColumn(name = "task_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "skill")
    private Set<Skill> requiredSkills = new HashSet<>();

    // Optional: a task can belong to an event (the diagram's "event: Event").
    @ManyToOne
    @JoinColumn(name = "event_id")
    private Event event;

    @ManyToMany
    @JoinTable(name = "task_assignees",
            joinColumns = @JoinColumn(name = "task_id"),
            inverseJoinColumns = @JoinColumn(name = "volunteer_id"))
    private List<VolunteerProfile> assignees = new ArrayList<>();

    @Column(name = "completed", nullable = false)
    private boolean completed;

    @Embedded
    private Location location;

    @Column(name = "slots", nullable = false)
    private int slots = 1;

    public Task() {}

    public Task(String title, Event event, Set<Skill> requiredSkills, Location location, int slots) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException("title must not be blank");
        }
        if (slots < 1) {
            throw new IllegalArgumentException("slots must be at least 1");
        }
        this.title = title.trim();
        this.event = event;
        if (requiredSkills != null) {
            this.requiredSkills.addAll(requiredSkills);
        }
        this.location = location;
        this.slots = slots;
    }

    /** Adds v to the task. Rejects a completed task, a full task or an unqualified volunteer. */
    public void assign(VolunteerProfile v) {
        Objects.requireNonNull(v, "volunteer must not be null");
        if (assignees.contains(v)) {
            return;
        }
        if (completed) {
            throw new IllegalStateException("task is already completed");
        }
        if (isCancelled()) {
            throw new IllegalStateException("the event of this task was cancelled");
        }
        if (isFull()) {
            throw new IllegalStateException("task has no free slots");
        }
        if (!v.qualifiesFor(this)) {
            throw new IllegalStateException("volunteer has none of the skills this task requires");
        }
        assignees.add(v);
    }

    public void unassign(VolunteerProfile v) {
        assignees.remove(v);
    }

    public void complete() {
        if (completed) {
            throw new IllegalStateException("task is already completed");
        }
        if (isCancelled()) { // nobody worked, so no hours are logged
            throw new IllegalStateException("the event of this task was cancelled");
        }
        completed = true;
    }

    /** True once the event this task belongs to is cancelled. */
    public boolean isCancelled() {
        return event != null && event.getStatus() == EventStatus.CANCELLED;
    }

    public boolean isFull() {
        return assignees.size() >= slots;
    }

    /** Distance from this task to the volunteer's home, in km. No task location = 0 (anywhere). */
    public double distanceTo(VolunteerProfile v) {
        if (location == null) {
            return 0;
        }
        return location.distanceTo(v.getLocation());
    }

    /**
     * Notifies pool.availableFor(this), in the order the pool's matching
     * strategy ranks them. Returns who was notified.
     */
    public List<VolunteerProfile> notifyAvailableVolunteers(VolunteerPool pool) {
        List<VolunteerProfile> ranked = pool.availableFor(this);
        for (VolunteerProfile v : ranked) {
            v.getUser().notify("New volunteer task \"" + title + "\""
                    + (event != null ? " for " + event.getTitle() : "")
                    + " needs you. Sign up in Tekkeyah.");
        }
        return ranked;
    }

    public int getTaskID() { return taskID; }

    public String getTitle() { return title; }

    public Set<Skill> getRequiredSkills() { return Collections.unmodifiableSet(requiredSkills); }

    public Event getEvent() { return event; }

    public List<VolunteerProfile> getAssignees() { return Collections.unmodifiableList(assignees); }

    public boolean isCompleted() { return completed; }

    public Location getLocation() { return location; }

    public int getSlots() { return slots; }
}
