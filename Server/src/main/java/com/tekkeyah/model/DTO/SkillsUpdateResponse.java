package com.tekkeyah.model.DTO;

import java.util.List;

/** The volunteer after a skills change, plus the tasks they were removed from. */
public record SkillsUpdateResponse(VolunteerResponse volunteer, List<Integer> droppedTaskIds) {
}
