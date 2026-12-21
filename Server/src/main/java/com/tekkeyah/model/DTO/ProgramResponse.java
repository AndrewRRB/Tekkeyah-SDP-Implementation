package com.tekkeyah.model.DTO;

import java.util.List;

import com.tekkeyah.model.entity.Program;

/** What the server sends back about a program. */
public record ProgramResponse(int id, String name, List<Integer> beneficiaryUserIds) {

    public static ProgramResponse from(Program p) {
        return new ProgramResponse(p.getProgramID(), p.getName(),
                p.getBeneficiaries().stream().map(b -> b.getUser().getUserID()).toList());
    }
}
