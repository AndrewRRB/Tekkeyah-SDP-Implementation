package com.tekkeyah.model.entity;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * ============================================================================
 * PATTERN : none (domain class)
 * PART    : VolunteerShift, in the VOLUNTEER MANAGEMENT box of the diagram
 * ----------------------------------------------------------------------------
 * One block of time a volunteer spends on a Task. VolunteerProfile.signUp()
 * creates it; when the task is completed its hours are added to the
 * volunteer's total through VolunteerProfile.logHours(shift).
 * VolunteerHoursReport (Reports) reads these later.
 * ============================================================================
 */
@Entity
@Table(name = "volunteer_shifts")
public class VolunteerShift {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "shift_id")
    private int shiftID;

    @ManyToOne(optional = false)
    @JoinColumn(name = "volunteer_id", nullable = false)
    private VolunteerProfile volunteer;

    @ManyToOne(optional = false)
    @JoinColumn(name = "task_id", nullable = false)
    private Task task;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime start;

    @Column(name = "end_time", nullable = false)
    private LocalDateTime end;

    // Guards against counting the same shift twice in totalHours.
    @Column(name = "hours_logged", nullable = false)
    private boolean hoursLogged;

    protected VolunteerShift() {}

    public VolunteerShift(VolunteerProfile volunteer, Task task, LocalDateTime start, LocalDateTime end) {
        this.volunteer = Objects.requireNonNull(volunteer, "volunteer must not be null");
        this.task = Objects.requireNonNull(task, "task must not be null");
        if (start == null || end == null || !end.isAfter(start)) {
            throw new IllegalArgumentException("a shift needs a start before its end");
        }
        this.start = start;
        this.end = end;
    }

    public double getHours() {
        return Duration.between(start, end).toMinutes() / 60.0;
    }

    public boolean overlaps(LocalDateTime otherStart, LocalDateTime otherEnd) {
        return start.isBefore(otherEnd) && otherStart.isBefore(end);
    }

    void markHoursLogged() { this.hoursLogged = true; }

    public boolean isHoursLogged() { return hoursLogged; }

    public int getShiftID() { return shiftID; }

    public VolunteerProfile getVolunteer() { return volunteer; }

    public Task getTask() { return task; }

    public LocalDateTime getStart() { return start; }

    public LocalDateTime getEnd() { return end; }
}
