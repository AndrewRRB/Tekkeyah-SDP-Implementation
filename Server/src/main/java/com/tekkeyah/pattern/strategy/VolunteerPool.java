package com.tekkeyah.pattern.strategy;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.entity.VolunteerProfile;

/**
 * ============================================================================
 * PATTERN : STRATEGY  (this class is the CONTEXT)
 * PART    : VolunteerPool, in the VOLUNTEER MATCHING box of the diagram
 * ----------------------------------------------------------------------------
 * availableFor(t):
 *   1. keep only eligible volunteers: available, qualifiesFor(t), within
 *      maxDistanceKm of the task, and not already on it
 *   2. return matching.rank(eligible, t)
 * The pool never decides the order itself; setMatchingStrategy() swaps the
 * rule at runtime (PreferredFirstMatching by default, NearestFirstMatching).
 *
 * HOW IT CONNECTS
 *   Task.notifyAvailableVolunteers(pool) notifies pool.availableFor(task) in
 *   this order. TaskService builds a pool from all volunteer profiles.
 * ============================================================================
 */
public class VolunteerPool {

    public static final double DEFAULT_MAX_DISTANCE_KM = 50;

    private final List<VolunteerProfile> volunteers = new ArrayList<>();
    private VolunteerMatchingStrategy matching = new PreferredFirstMatching();
    private double maxDistanceKm = DEFAULT_MAX_DISTANCE_KM;

    public VolunteerPool() {}

    public VolunteerPool(List<VolunteerProfile> volunteers, VolunteerMatchingStrategy matching,
                         double maxDistanceKm) {
        volunteers.forEach(this::add);
        setMatchingStrategy(matching);
        setMaxDistanceKm(maxDistanceKm);
    }

    public void add(VolunteerProfile v) {
        Objects.requireNonNull(v, "volunteer must not be null");
        if (!volunteers.contains(v)) {
            volunteers.add(v);
        }
    }

    public void setMatchingStrategy(VolunteerMatchingStrategy s) {
        this.matching = Objects.requireNonNull(s, "matching strategy must not be null");
    }

    public void setMaxDistanceKm(double maxDistanceKm) {
        if (maxDistanceKm < 0) {
            throw new IllegalArgumentException("maxDistanceKm must not be negative");
        }
        this.maxDistanceKm = maxDistanceKm;
    }

    /** Eligible volunteers for t, best match first. Empty if t is completed, cancelled or full. */
    public List<VolunteerProfile> availableFor(Task t) {
        if (t.isCompleted() || t.isCancelled() || t.isFull()) {
            return List.of();
        }
        List<VolunteerProfile> eligible = volunteers.stream()
                .filter(v -> isEligible(v, t))
                .toList();
        return matching.rank(eligible, t);
    }

    private boolean isEligible(VolunteerProfile v, Task t) {
        return v.isAvailable()
                && v.qualifiesFor(t)
                && t.distanceTo(v) <= maxDistanceKm
                && !t.getAssignees().contains(v);
    }

    public VolunteerMatchingStrategy getMatchingStrategy() { return matching; }

    public double getMaxDistanceKm() { return maxDistanceKm; }

    public List<VolunteerProfile> getVolunteers() { return List.copyOf(volunteers); }
}
