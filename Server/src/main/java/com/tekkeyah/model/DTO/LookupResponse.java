package com.tekkeyah.model.DTO;

import com.tekkeyah.model.lookup.LookupEntry;

import java.time.LocalDateTime;
import java.util.Map;

public record LookupResponse(int id, String type, String name, String description, boolean active,
                             LocalDateTime createdAt, Map<String, Object> details) {

    public static LookupResponse from(LookupEntry e) {
        return new LookupResponse(e.getId(), e.getType().name(), e.getName(), e.getDescription(), e.isActive(),
                e.getCreatedAt(), e.getDetails());
    }
}
