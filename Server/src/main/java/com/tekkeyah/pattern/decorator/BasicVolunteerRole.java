package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Permission;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (CONCRETE COMPONENT)
 * PART    : BasicVolunteerRole - the role every volunteer starts with
 * ----------------------------------------------------------------------------
 * Every decorator chain ends here. A volunteer with no role skills gets only
 * this: the title "Volunteer" and the VIEW_EVENTS permission.
 * ============================================================================
 */
public class BasicVolunteerRole implements VolunteerRole {

    @Override
    public String getTitle() {
        return "Volunteer";
    }

    @Override
    public List<String> getResponsibilities() {
        return List.of(
                "Attend assigned events",
                "Follow the event coordinator's instructions");
    }

    @Override
    public Set<Permission> getPermissions() {
        return EnumSet.of(Permission.VIEW_EVENTS);
    }
}
