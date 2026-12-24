package com.tekkeyah.pattern.decorator;

import com.tekkeyah.model.enums.Permission;

import java.util.List;
import java.util.Set;

/**
 * ============================================================================
 * PATTERN : DECORATOR  (CONCRETE DECORATOR)
 * PART    : DriverRole - adds driving duties and the DRIVE_VEHICLE permission
 * ----------------------------------------------------------------------------
 * Unlocked by VolunteerRoleType.DRIVER. Can wrap the basic role or another
 * decorator, so a volunteer can hold several roles at once.
 * ============================================================================
 */
public class DriverRole extends VolunteerRoleDecorator {

    public DriverRole(VolunteerRole inner) {
        super(inner);
    }

    @Override
    public String getTitle() {
        return appendTitle("Driver");
    }

    @Override
    public List<String> getResponsibilities() {
        return appendResponsibilities(
                "Transport donations and supplies",
                "Drive volunteers and beneficiaries to outreach sites");
    }

    @Override
    public Set<Permission> getPermissions() {
        return appendPermissions(Permission.DRIVE_VEHICLE);
    }
}
