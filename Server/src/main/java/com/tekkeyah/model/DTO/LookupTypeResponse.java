package com.tekkeyah.model.DTO;

import com.tekkeyah.model.lookup.LookupField;
import com.tekkeyah.model.lookup.LookupType;

import java.util.List;

/** One lookup table and the extra columns its "add" form needs. */
public record LookupTypeResponse(String type, String label, String pluralLabel, List<LookupField> fields) {

    public static LookupTypeResponse from(LookupType t) {
        return new LookupTypeResponse(t.name(), t.getLabel(), t.getPluralLabel(), t.getFields());
    }
}
