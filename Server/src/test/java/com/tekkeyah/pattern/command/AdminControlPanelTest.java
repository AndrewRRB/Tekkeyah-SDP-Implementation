package com.tekkeyah.pattern.command;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** COMMAND: the invoker alone, with commands that only write down what happened. */
class AdminControlPanelTest {

    private final AdminControlPanel panel = new AdminControlPanel();
    private final List<String> calls = new ArrayList<>();
    private boolean failing;

    private AdminCommand command(String name) {
        return new AdminCommand() {
            @Override
            public void execute() { record("do " + name); }

            @Override
            public void undo() { record("undo " + name); }

            @Override
            public String getDescription() { return name; }

            private void record(String call) {
                if (failing) {
                    throw new IllegalStateException("refused");
                }
                calls.add(call);
            }
        };
    }

    private List<String> log() {
        return panel.getLog().stream().map(AdminCommand::getDescription).toList();
    }

    @Test
    void undoesSeveralLevelsInReverseOrderAndRedoesThem() {
        panel.run(command("A"));
        panel.run(command("B"));
        panel.undo();
        panel.undo();
        panel.redo();
        assertEquals(List.of("do A", "do B", "undo B", "undo A", "do A"), calls);
        assertEquals(List.of("A"), log());
    }

    @Test
    void newActionClearsRedo() {
        panel.run(command("A"));
        panel.undo();
        panel.run(command("B"));
        assertThrows(IllegalStateException.class, panel::redo);
        assertEquals(List.of("B"), log());
    }

    @Test
    void refusedCommandIsNotRecorded() {
        failing = true;
        assertThrows(IllegalStateException.class, () -> panel.run(command("A")));
        assertTrue(log().isEmpty());
    }

    @Test
    void failedUndoCanBeTriedAgain() {
        panel.run(command("A"));
        failing = true;
        assertThrows(IllegalStateException.class, panel::undo);
        assertEquals(List.of("A"), log());
        failing = false;
        panel.undo();
        assertEquals(List.of("do A", "undo A"), calls);
    }

    @Test
    void emptyHistoryHasNothingToUndoOrRedo() {
        assertThrows(IllegalStateException.class, panel::undo);
        assertThrows(IllegalStateException.class, panel::redo);
    }
}
