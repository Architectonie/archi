package org.artec.hexa.inliner;

import java.util.Map;

/**
 * Exemple d'un autre Inliner pour les tâches.
 */
public class TaskInliner extends InlinerFormatter {
    private static final String DEFAULT_PATTERN = "[{status}] {description} - Priorité: [{priority}]";

    public TaskInliner(String pattern) {
        super(pattern);
    }

    public TaskInliner() {
        super(DEFAULT_PATTERN);
    }

    // Méthode spécifique pour le statut
    public TaskInliner withStatus(String status) {
        this.variables.put("status", status);
        return this;
    }

    // Méthode statique pour le pattern par défaut
    public static String formatDefault(Map<String, ?> variables) {
        return new TaskInliner().withAll(variables).format();
    }

    // Builder
    public static TaskInliner builder() {
        return new TaskInliner();
    }
}