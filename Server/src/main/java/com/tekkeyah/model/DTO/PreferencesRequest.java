package com.tekkeyah.model.DTO;

import java.util.Set;

/** Body of PUT /api/volunteers/{userId}/preferences, e.g. {"eventTypes":["Workshop","Outreach"]}. */
public record PreferencesRequest(Set<String> eventTypes) {
}
