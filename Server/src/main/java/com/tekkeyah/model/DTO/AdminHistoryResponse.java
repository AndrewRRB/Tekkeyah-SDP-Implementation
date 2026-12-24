package com.tekkeyah.model.DTO;

import com.tekkeyah.pattern.command.AdminCommand;
import com.tekkeyah.pattern.command.AdminControlPanel;

import java.util.List;

/**
 * The admin's undo history, returned after every change. done: newest first, so
 * its first item is what undo takes back. undone: its first item is what redo repeats.
 */
public record AdminHistoryResponse(List<String> done, List<String> undone) {

    public static AdminHistoryResponse from(AdminControlPanel panel) {
        return new AdminHistoryResponse(
                panel.getLog().stream().map(AdminCommand::getDescription).toList(),
                panel.getUndone().stream().map(AdminCommand::getDescription).toList());
    }
}
