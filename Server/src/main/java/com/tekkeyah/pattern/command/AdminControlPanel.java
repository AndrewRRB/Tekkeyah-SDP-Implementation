package com.tekkeyah.pattern.command;

import java.util.List;

/**
 * ============================================================================
 * PATTERN : COMMAND (this class is the INVOKER)
 * PART    : AdminControlPanel, in the COMMAND box of the diagram
 * ----------------------------------------------------------------------------
 * Runs, undoes and redoes commands. It only knows the AdminCommand interface,
 * so a new admin action never changes this class.
 *
 * If a command fails, the history stays as it was, so the admin can try again.
 * Methods are synchronized because one admin may have two tabs open.
 * ============================================================================
 */
public class AdminControlPanel {

    private final CommandHistory history = new CommandHistory();

    public synchronized void run(AdminCommand c) {
        c.execute();
        history.push(c);
    }

    public synchronized void undo() {
        requireAvailable(history.canUndo(), "there is nothing to undo");
        AdminCommand c = history.popUndo();
        try {
            c.undo();
        } catch (RuntimeException e) {
            history.popRedo(); // put it back
            throw e;
        }
    }

    public synchronized void redo() {
        requireAvailable(history.canRedo(), "there is nothing to redo");
        AdminCommand c = history.popRedo();
        try {
            c.execute();
        } catch (RuntimeException e) {
            history.popUndo(); // put it back
            throw e;
        }
    }

    /** Actions in effect, newest first. */
    public synchronized List<AdminCommand> getLog() { return history.done(); }

    /** Undone actions that redo can repeat, next one first. */
    public synchronized List<AdminCommand> getUndone() { return history.undone(); }

    private static void requireAvailable(boolean available, String message) {
        if (!available) {
            throw new IllegalStateException(message);
        }
    }
}
