package com.tekkeyah.model.DTO;

import java.util.List;
import java.util.Set;

import com.tekkeyah.model.entity.Event;
import com.tekkeyah.model.entity.Task;
import com.tekkeyah.model.enums.Skill;

/** What the server sends back about a task. */
public record TaskResponse(
        int id,
        String title,
        Integer eventId,
        String eventTitle,
        String eventType,
        Set<Skill> requiredSkills,
        int slots,
        List<Integer> assigneeUserIds,
        boolean completed,
        LocationDto location) {

    public static TaskResponse from(Task t) {
        Event e = t.getEvent();
        return new TaskResponse(
                t.getTaskID(),
                t.getTitle(),
                e != null ? e.getEventID() : null,
                e != null ? e.getTitle() : null,
                e != null ? e.getEventType() : null,
                Set.copyOf(t.getRequiredSkills()),
                t.getSlots(),
                t.getAssignees().stream().map(v -> v.getUser().getUserID()).toList(),
                t.isCompleted(),
                LocationDto.from(t.getLocation()));
    }
}
