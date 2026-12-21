package com.tekkeyah.pattern.command;

import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.service.LookupTableService;

/** COMMAND (ConcreteCommand): deletes an entry (soft delete). Undo restores it. */
public class DeleteLookupCommand implements AdminCommand {

    private final LookupTableService service;
    private final LookupEntry entry;
    private boolean deleted;

    public DeleteLookupCommand(LookupTableService service, LookupEntry entry) {
        this.service = service;
        this.entry = entry;
    }

    @Override
    public void execute() {
        deleted = service.remove(entry);
        if (!deleted) {
            throw new IllegalStateException("\"" + entry.getName() + "\" is in use, so it cannot be deleted. "
                    + "Deactivate it instead.");
        }
    }

    @Override
    public void undo() {
        if (deleted) {
            service.restore(entry);
            deleted = false;
        }
    }

    @Override
    public String getDescription() {
        return "Delete " + entry.getType().getLabel().toLowerCase() + " \"" + entry.getName() + "\"";
    }
}
