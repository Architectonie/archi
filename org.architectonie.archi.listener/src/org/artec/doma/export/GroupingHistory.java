package org.artec.doma.export;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import com.archimatetool.model.IArchimateConcept;

public class GroupingHistory {
    private static final Deque<IArchimateConcept> recentChanges = new ArrayDeque<>(3);
    private static final Deque<IArchimateConcept> recentAdditions = new ArrayDeque<>(3);
    private static final Deque<IArchimateConcept> recentRemovals = new ArrayDeque<>(3);

    public static void addChange(IArchimateConcept element) {
        recentChanges.addFirst(element);
        if (recentChanges.size() > 3) {
            recentChanges.removeLast();
        }
    }

    public static void addAddition(IArchimateConcept element) {
        recentAdditions.addFirst(element);
        if (recentAdditions.size() > 3) {
            recentAdditions.removeLast();
        }
    }

    public static void addRemoval(IArchimateConcept element) {
        recentRemovals.addFirst(element);
        if (recentRemovals.size() > 3) {
            recentRemovals.removeLast();
        }
    }

    public static List<IArchimateConcept> getRecentChanges() {
        return new ArrayList<>(recentChanges);
    }

    public static List<IArchimateConcept> getRecentAdditions() {
        return new ArrayList<>(recentAdditions);
    }

    public static List<IArchimateConcept> getRecentRemovals() {
        return new ArrayList<>(recentRemovals);
    }
}