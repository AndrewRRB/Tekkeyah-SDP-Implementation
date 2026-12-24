package com.tekkeyah.pattern.command;

import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.service.LookupTableService;

/** COMMAND (ConcreteCommand): shows a hidden entry in the forms again. Undo hides it. */
public class ActivateLookupCommand implements AdminCommand {

    private final LookupTableService service;
    private final LookupEntry entry;

    public ActivateLookupCommand(LookupTableService service, LookupEntry entry) {
        this.service = service;
        this.entry = entry;
    }

    @Override
    public void execute() {
        LookupEntry current = service.current(entry);
        if (current.isActive()) {
            throw new IllegalStateException("\"" + current.getName() + "\" is already active");
        }
        current.activate();
        service.save(current);
    }

    @Override
    public void undo() {
        LookupEntry current = service.current(entry);
        current.deactivate();
        service.save(current);
    }

    @Override
    public String getDescription() {
        return "Activate " + entry.getType().getLabel().toLowerCase() + " \"" + entry.getName() + "\"";
    }
}
