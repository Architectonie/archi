package org.artec.patterrn.cmd;

import java.util.Objects;

public final class PatternCommand {
    private final Runnable executeAction;
    private final Runnable undoAction;
    private final String id; // Identifiant unique pour traçabilité

    public PatternCommand(String id, Runnable executeAction, Runnable undoAction) {
        this.id = Objects.requireNonNull(id);
        this.executeAction = Objects.requireNonNull(executeAction);
        this.undoAction = Objects.requireNonNull(undoAction);
    }

    public void execute() {
        executeAction.run();
    }

    public void undo() {
        undoAction.run();
    }

    public void redo() {
        executeAction.run(); // Redo = réexécuter l'action initiale (idempotent)
    }

    public String getId() {
        return id;
    }
}