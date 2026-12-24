package com.tekkeyah.pattern.command;

import com.tekkeyah.model.lookup.LookupEntry;
import com.tekkeyah.service.LookupTableService;

/** COMMAND (ConcreteCommand): changes the name and description. Undo puts the old values back. */
public class UpdateLookupCommand implements AdminCommand {

    private final LookupTableService service;
    private final LookupEntry entry;
    private final String newName;
    private final String newDescription;
    private String oldName;
    private String oldDescription;

    public UpdateLookupCommand(LookupTableService service, LookupEntry entry, String newName, String newDescription) {
        this.service = service;
        this.entry = entry;
        this.newName = newName;
        this.newDescription = newDescription;
        this.oldName = entry.getName();
        this.oldDescription = entry.getDescription();
    }

    @Override
    public void execute() {
        LookupEntry current = service.current(entry);
        String nameBefore = current.getName();
        String descriptionBefore = current.getDescription();
        change(current, newName, newDescription);
        oldName = nameBefore;
        oldDescription = descriptionBefore;
    }

    @Override
    public void undo() {
        change(service.current(entry), oldName, oldDescription);
    }

    private void change(LookupEntry current, String name, String description) {
        current.rename(name);
        current.setDescription(description);
        service.save(current);
    }

    @Override
    public String getDescription() {
        String what = entry.getType().getLabel().toLowerCase() + " \"" + oldName + "\"";
        return oldName.equals(newName.trim())
                ? "Edit " + what
                : "Rename " + what + " to \"" + newName.trim() + "\"";
    }
}
