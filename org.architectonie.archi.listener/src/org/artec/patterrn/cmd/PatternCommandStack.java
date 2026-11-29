package org.artec.patterrn.cmd;

import java.util.Stack;
import java.util.concurrent.locks.ReentrantLock;

public final class PatternCommandStack {
    private final Stack<PatternCommand> undoStack = new Stack<>();
    private final Stack<PatternCommand> redoStack = new Stack<>();
    private final ReentrantLock lock = new ReentrantLock();

    public void execute(PatternCommand command) {
        lock.lock();
        try {
            command.execute();
            undoStack.push(command);
            redoStack.clear(); // Vider la pile redo après une nouvelle exécution
        } finally {
            lock.unlock();
        }
    }

    public void undo() {
        lock.lock();
        try {
            if (!undoStack.isEmpty()) {
                PatternCommand command = undoStack.pop();
                command.undo();
                redoStack.push(command);
            }
        } finally {
            lock.unlock();
        }
    }

    public void redo() {
        lock.lock();
        try {
            if (!redoStack.isEmpty()) {
                PatternCommand command = redoStack.pop();
                command.redo();
                undoStack.push(command);
            }
        } finally {
            lock.unlock();
        }
    }

    public boolean canUndo() {
        lock.lock();
        try {
            return !undoStack.isEmpty();
        } finally {
            lock.unlock();
        }
    }

    public boolean canRedo() {
        lock.lock();
        try {
            return !redoStack.isEmpty();
        } finally {
            lock.unlock();
        }
    }
}
