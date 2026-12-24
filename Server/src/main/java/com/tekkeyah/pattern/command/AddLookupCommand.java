package com.tekkeyah.pattern.command;

import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.service.LookupTableService;

/** COMMAND (ConcreteCommand): adds a lookup entry. Undo removes it again. */
public class AddLookupCommand implements AdminCommand {

    private final LookupTableService service;
    private LookupEntry entry;

    public AddLookupCommand(LookupTableService service, LookupEntry entry) {
        this.service = service;
        this.entry = entry;
    }

    @Override
    public void execute() {
        if (entry.getId() == 0) {
            entry = service.save(entry);
        } else {
            service.restore(entry); // redo: the row still exists, soft deleted
        }
    }

    @Override
    public void undo() {
        if (!service.remove(entry)) {
            throw new IllegalStateException("\"" + entry.getName() + "\" is already in use, so adding it cannot be undone");
        }
    }

    @Override
    public String getDescription() {
        return "Add " + entry.getType().getLabel().toLowerCase() + " \"" + entry.getName() + "\"";
    }
}
