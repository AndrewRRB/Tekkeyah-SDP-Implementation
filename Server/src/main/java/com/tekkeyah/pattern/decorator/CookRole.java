package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Permission;

import java.util.List;
import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (CONCRETE DECORATOR)
 * PART    : CookRole - adds kitchen duties and the MANAGE_KITCHEN permission
 * ----------------------------------------------------------------------------
 * Unlocked by VolunteerRoleType.COOK. Can wrap the basic role or another
 * decorator, so a volunteer can hold several roles at once.
 * ============================================================================
 */
public class CookRole extends VolunteerRoleDecorator {

    public CookRole(VolunteerRole inner) {
        super(inner);
    }

    @Override
    public String getTitle() {
        return appendTitle("Cook");
    }

    @Override
    public List<String> getResponsibilities() {
        return appendResponsibilities(
                "Prepare meals for outreach events",
                "Keep the kitchen clean and food-safe");
    }

    @Override
    public Set<Permission> getPermissions() {
        return appendPermissions(Permission.MANAGE_KITCHEN);
    }
}
