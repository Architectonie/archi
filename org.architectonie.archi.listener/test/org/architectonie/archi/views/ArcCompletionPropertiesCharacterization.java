package org.architectonie.archi.views;

import org.soe.tasking.Task;

/**
 * Lot 4F-A2/A3 — Caractérisation headless des décisions pures de Properties - Artec
 * pour {@code @task.Completion} : normalisation à l'écriture (forme canonique "X%")
 * et décision de confirmation verte. Sans SWT : appelle uniquement les méthodes
 * statiques pures de {@link ArcPropertiesView}.
 */
public final class ArcCompletionPropertiesCharacterization {

    private static int checks;
    private static int failures;

    private ArcCompletionPropertiesCharacterization() {
    }

    public static void main(String[] args) {
        run("Normalisation à l'écriture", ArcCompletionPropertiesCharacterization::canonicalWrite);
        run("Décision de confirmation verte", ArcCompletionPropertiesCharacterization::greenDecision);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcCompletionProperties : " + checks + " checks");
    }

    private static void canonicalWrite() {
        String key = Task.PROPERTY_COMPLETION; // "@task.Completion"

        checkEquals("27%", ArcPropertiesView.canonicalCompletionValue(key, "27"), "27 → 27%");
        checkEquals("27%", ArcPropertiesView.canonicalCompletionValue(key, "27%"), "27% → 27%");
        checkEquals("27%", ArcPropertiesView.canonicalCompletionValue(key, "0.27"), "0.27 → 27%");
        checkEquals("50%", ArcPropertiesView.canonicalCompletionValue(key, "0.5"), "0.5 → 50%");
        checkEquals("27%", ArcPropertiesView.canonicalCompletionValue(key, "0,27"), "0,27 → 27%");
        checkEquals("100%", ArcPropertiesView.canonicalCompletionValue(key, "100"), "100 → 100%");

        // Non reconnu : saisie brute conservée (pas de régression).
        checkEquals("true", ArcPropertiesView.canonicalCompletionValue(key, "true"), "true conservé");
        checkEquals("x", ArcPropertiesView.canonicalCompletionValue(key, "x"), "x conservé");
        checkEquals("abc", ArcPropertiesView.canonicalCompletionValue(key, "abc"), "abc conservé");
        checkEquals("150", ArcPropertiesView.canonicalCompletionValue(key, "150"), "150 (hors bornes) conservé");
        checkEquals("", ArcPropertiesView.canonicalCompletionValue(key, ""), "vide conservé");
        checkEquals(null, ArcPropertiesView.canonicalCompletionValue(key, null), "null conservé");

        // Autres clés : inchangées.
        checkEquals("27", ArcPropertiesView.canonicalCompletionValue(Task.PROPERTY_LABEL, "27"),
                "@task.Label non ciblé");
        checkEquals("27", ArcPropertiesView.canonicalCompletionValue("task.Completion", "27"),
                "alias legacy non ciblé (documenté)");
        checkEquals("27%", ArcPropertiesView.canonicalCompletionValue(null, "27%"), "clé null inchangée");
    }

    private static void greenDecision() {
        String key = Task.PROPERTY_COMPLETION;

        check(ArcPropertiesView.isCompletionPercentValue(key, "27%"), "27% → vert");
        check(ArcPropertiesView.isCompletionPercentValue(key, "100%"), "100% → vert");
        check(ArcPropertiesView.isCompletionPercentValue(key, "0.27"), "0.27 reconnu → vert");
        check(ArcPropertiesView.isCompletionPercentValue(key, "27"), "27 reconnu → vert");

        check(!ArcPropertiesView.isCompletionPercentValue(key, "true"), "true → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue(key, "x"), "x → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue(key, "abc"), "abc → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue(key, ""), "vide → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue(key, null), "null → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue(key, "150"), "150 → pas vert");

        check(!ArcPropertiesView.isCompletionPercentValue(Task.PROPERTY_LABEL, "27%"),
                "@task.Label → jamais vert");
        check(!ArcPropertiesView.isCompletionPercentValue(null, "27%"), "clé null → pas vert");
        check(!ArcPropertiesView.isCompletionPercentValue("task.Completion", "27%"),
                "alias legacy → pas vert (documenté)");
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            System.out.println("OK — " + name);
        } catch (Throwable failure) {
            failures++;
            System.out.println("FAIL — " + name + " : " + failure.getMessage());
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        check(expected == null ? actual == null : expected.equals(actual),
                message + " : expected=<" + expected + "> but was=<" + actual + ">");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
