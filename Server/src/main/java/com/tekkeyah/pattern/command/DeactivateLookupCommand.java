package com.tekkeyah.pattern.command;

import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.service.LookupTableService;

/** COMMAND (ConcreteCommand): hides an entry from the forms. Undo shows it again. */
public class DeactivateLookupCommand implements AdminCommand {

    private final LookupTableService service;
    private final LookupEntry entry;

    public DeactivateLookupCommand(LookupTableService service, LookupEntry entry) {
        this.service = service;
        this.entry = entry;
    }

    @Override
    public void execute() {
        LookupEntry current = service.current(entry);
        if (!current.isActive()) {
            throw new IllegalStateException("\"" + current.getName() + "\" is already inactive");
        }
        current.deactivate();
        service.save(current);
    }

    @Override
    public void undo() {
        LookupEntry current = service.current(entry);
        current.activate();
        service.save(current);
    }

    @Override
    public String getDescription() {
        return "Deactivate " + entry.getType().getLabel().toLowerCase() + " \"" + entry.getName() + "\"";
    }
}
