package com.tekkeyah.model.DTO;

import java.util.Map;

/** Add or edit a lookup entry. type and details are only read when adding. */
public record LookupRequest(String type, String name, String description, Map<String, String> details) {}
