package com.tekkeyah.model.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import com.tekkeyah.model.enums.Skill;
import com.tekkeyah.pattern.decorator.VolunteerRole;
import com.tekkeyah.pattern.decorator.VolunteerRoleType;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : COMPOSITION ("role profile") + entry point into the DECORATOR
 * PART    : VolunteerProfile, in the USERS box of the diagram
 * ----------------------------------------------------------------------------
 * WHAT IT IS
 *   The "volunteer" side of a person. It is NOT a subclass of User. A User
 *   owns at most one of these (0..1), so one person can be a volunteer AND a
 *   donor at the same time.
 *
 * HOW IT CONNECTS
 *   - User.becomeVolunteer() creates it (filled diamond: deleted with the User).
 *   - DECORATOR: getRole() = VolunteerRoleType.roleFor(skills), i.e.
 *     BasicVolunteerRole wrapped by DriverRole / CookRole. The role is derived,
 *     never stored, so it can never disagree with the skills.
 *   - STRATEGY: VolunteerPool asks isEligible-style questions (available,
 *     qualifiesFor, distance) and the matching strategies use prefers(t).
 *   - Task (works on), VolunteerShift (logs), Event (assigned to).
 *   - Notifications are NOT duplicated here: user.notify(...) is used.
 *
 * DIFFERS FROM THE DIAGRAM
 *   - location is kept here (the diagram has "location: String" on User);
 *     distance needs coordinates, so it is a Location value object.
 *   - preferredEventTypes holds event type names ("Workshop", "Outreach",
 *     "Fundraiser") because the EventType lookup table does not exist yet.
 *   - findOpportunities takes the open tasks as a parameter: an entity cannot
 *     query the database, so VolunteerService passes them in.
 *   - getCertificates() is left for when DocumentGenerator (Donations) exists.
 * ============================================================================
 */
@Entity
@Table(name = "volunteer_profiles")
public class VolunteerProfile {

    // Surrogate key (JPA needs an id; the diagram does not show one).
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "volunteer_id")
    private int volunteerID;

    // The owning side of the User <-> Profile link (stored as a foreign key).
    @OneToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "volunteer_skills", joinColumns = @JoinColumn(name = "volunteer_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "skill")
    private Set<Skill> skills = new HashSet<>();

    @Column(name = "total_hours")
    private double totalHours;

    @ManyToMany
    @JoinTable(name = "volunteer_events",
            joinColumns = @JoinColumn(name = "volunteer_id"),
            inverseJoinColumns = @JoinColumn(name = "event_id"))
    private List<Event> assignedEvents = new ArrayList<>();

    @Column(name = "available", nullable = false)
    private boolean available = true;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "volunteer_preferred_event_types", joinColumns = @JoinColumn(name = "volunteer_id"))
    @Column(name = "event_type")
    private Set<String> preferredEventTypes = new HashSet<>();

    @Embedded
    private Location location;

    // Inverse side of Task.assignees ("works on").
    @ManyToMany(mappedBy = "assignees")
    private List<Task> tasks = new ArrayList<>();

    @OneToMany(mappedBy = "volunteer", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<VolunteerShift> shifts = new ArrayList<>();

    public VolunteerProfile() {}

    public VolunteerProfile(User user) {
        this.user = user;
    }

    // ------------------------------ DECORATOR ------------------------------

    /** The decorator chain for the current skills (derived, not stored). */
    public VolunteerRole getRole() {
        return VolunteerRoleType.roleFor(skills);
    }

    /**
     * Replaces the skills (which rebuilds the role) and drops the volunteer
     * from open tasks they no longer qualify for, with their future shifts.
     * Returns the tasks they were removed from.
     */
    public List<Task> updateSkills(Set<Skill> s) {
        skills.clear();
        if (s != null) {
            for (Skill skill : s) {
                if (skill == null) {
                    throw new IllegalArgumentException("skills must not contain null");
                }
                skills.add(skill);
            }
        }
        LocalDateTime now = LocalDateTime.now();
        List<Task> dropped = new ArrayList<>();
        for (Task t : List.copyOf(tasks)) {
            if (!t.isCompleted() && !qualifiesFor(t)) {
                t.unassign(this);
                tasks.remove(t);
                shifts.removeIf(sh -> sh.getTask() == t && sh.getEnd().isAfter(now));
                dropped.add(t);
            }
        }
        return dropped;
    }

    // ------------------------------ MATCHING -------------------------------

    /** True if the task needs no skill, or the volunteer has ANY one of them. */
    public boolean qualifiesFor(Task t) {
        Set<Skill> required = t.getRequiredSkills();
        return required.isEmpty() || required.stream().anyMatch(skills::contains);
    }

    /** True if the task's event type is one of this volunteer's preferences. */
    public boolean prefers(Task t) {
        Event e = t.getEvent();
        if (e == null) {
            return false;
        }
        String type = e.getEventType();
        return preferredEventTypes.stream().anyMatch(p -> p.equalsIgnoreCase(type));
    }

    public void updatePreferences(Set<String> p) {
        preferredEventTypes.clear();
        if (p != null) {
            p.stream().filter(Objects::nonNull).map(String::trim)
                    .filter(x -> !x.isEmpty()).forEach(preferredEventTypes::add);
        }
    }

    public void setAvailability(boolean available) {
        this.available = available;
    }

    /** Open tasks this volunteer could take, nearest first, within maxKm. */
    public List<Task> findOpportunities(List<Task> openTasks, double maxKm) {
        return openTasks.stream()
                .filter(t -> !t.isCompleted() && !t.isCancelled() && !t.isFull())
                .filter(t -> !tasks.contains(t))
                .filter(this::qualifiesFor)
                .filter(t -> t.distanceTo(this) <= maxKm)
                .sorted(Comparator.comparingDouble(t -> t.distanceTo(this)))
                .collect(Collectors.toList());
    }

    // ------------------------------ WORK -----------------------------------

    public void assignTo(Event e) {
        Objects.requireNonNull(e, "event must not be null");
        if (!assignedEvents.contains(e)) {
            assignedEvents.add(e);
        }
    }

    /** Signs up for t for the whole of its event. */
    public VolunteerShift signUp(Task t) {
        Event e = t.getEvent();
        if (e == null || e.getStartDateTime() == null || e.getEndDateTime() == null) {
            throw new IllegalArgumentException("this task has no event times, so a start and end are required");
        }
        return signUp(t, e.getStartDateTime(), e.getEndDateTime());
    }

    /** Signs up for t from start to end. */
    public VolunteerShift signUp(Task t, LocalDateTime start, LocalDateTime end) {
        Objects.requireNonNull(t, "task must not be null");
        if (!available) {
            throw new IllegalStateException("volunteer is marked as unavailable");
        }
        VolunteerShift shift = new VolunteerShift(this, t, start, end);
        for (VolunteerShift existing : shifts) {
            if (!existing.getTask().isCancelled() && existing.overlaps(start, end)) {
                throw new IllegalStateException("shift overlaps another shift from "
                        + existing.getStart() + " to " + existing.getEnd());
            }
        }
        t.assign(this);                 // checks completed / full / skills
        if (!tasks.contains(t)) {
            tasks.add(t);
        }
        if (t.getEvent() != null) {
            assignTo(t.getEvent());
        }
        shifts.add(shift);
        return shift;
    }

    /** Leaves an open task: removes the assignment and the future shifts for it. */
    public void leave(Task t) {
        Objects.requireNonNull(t, "task must not be null");
        LocalDateTime now = LocalDateTime.now();
        t.unassign(this);
        tasks.remove(t);
        shifts.removeIf(sh -> sh.getTask() == t && sh.getEnd().isAfter(now));
    }

    /** Adds the shift's hours to totalHours, once. */
    public void logHours(VolunteerShift s) {
        Objects.requireNonNull(s, "shift must not be null");
        if (s.getVolunteer() != this) {
            throw new IllegalArgumentException("shift belongs to another volunteer");
        }
        if (s.isHoursLogged()) {
            return;
        }
        totalHours += s.getHours();
        s.markHoursLogged();
    }

    // ------------------------------ GETTERS --------------------------------

    public int getVolunteerID() { return volunteerID; }

    public User getUser() { return user; }

    public Set<Skill> getSkills() { return Collections.unmodifiableSet(skills); }

    public double getTotalHours() { return totalHours; }

    public List<Event> getAssignedEvents() { return Collections.unmodifiableList(assignedEvents); }

    public boolean isAvailable() { return available; }

    public Set<String> getPreferredEventTypes() { return Collections.unmodifiableSet(preferredEventTypes); }

    public Location getLocation() { return location; }

    public void setLocation(Location location) { this.location = location; }

    public List<Task> getTasks() { return Collections.unmodifiableList(tasks); }

    public List<VolunteerShift> getShifts() { return Collections.unmodifiableList(shifts); }
}
