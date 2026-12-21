package com.tekkeyah.pattern.command;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * PATTERN : COMMAND - the undo and redo stacks behind AdminControlPanel (SRS 8.6,
 * multi-level undo). Popping from one stack moves the command onto the other.
 */
public class CommandHistory {

    private final Deque<AdminCommand> undoStack = new ArrayDeque<>();
    private final Deque<AdminCommand> redoStack = new ArrayDeque<>();

    /** Records a new action. What was undone before it can no longer be redone. */
    public void push(AdminCommand c) {
        undoStack.push(c);
        redoStack.clear();
    }

    public AdminCommand popUndo() {
        if (!canUndo()) {
            throw new NoSuchElementException("nothing to undo");
        }
        AdminCommand c = undoStack.pop();
        redoStack.push(c);
        return c;
    }

    public AdminCommand popRedo() {
        if (!canRedo()) {
            throw new NoSuchElementException("nothing to redo");
        }
        AdminCommand c = redoStack.pop();
        undoStack.push(c);
        return c;
    }

    public boolean canUndo() { return !undoStack.isEmpty(); }

    public boolean canRedo() { return !redoStack.isEmpty(); }

    /** Actions in effect, newest first. The first one is what undo takes back. */
    public List<AdminCommand> done() { return List.copyOf(undoStack); }

    /** Undone actions. The first one is what redo repeats. */
    public List<AdminCommand> undone() { return List.copyOf(redoStack); }
}
