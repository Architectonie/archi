package org.architectonie.archi.views.jshell.evolv;

import java.util.List;

import jdk.jshell.SnippetEvent;

/**
 * Lot 4I — Caractérisation headless du prototype « JShell sous Iridium » :
 * vérifie que eval() produit le bon résultat ET que l'exécution passe bien par
 * l'exécuteur Iridium (métriques qui croissent). Sans SWT.
 */
public final class JShellIridiumCharacterization {

    private static int checks;
    private static int failures;

    private JShellIridiumCharacterization() {
    }

    public static void main(String[] args) {
        JShellEvolvEngine engine = new JShellEvolvEngine();
        try {
            run("Démarrage + Iridium initialisé", () -> {
                check(engine.start(null), "start() réussit");
                check(engine.isReady(), "moteur prêt");
                String snap = engine.iridiumMetricsSnapshot();
                check(!snap.contains("non initialisé"), "Iridium initialisé : " + snap);
                System.out.println("   métriques initiales : " + snap);
            });

            run("eval simple correct", () -> {
                List<SnippetEvent> ev = engine.eval("1+1");
                check(!ev.isEmpty(), "eval(1+1) produit un événement");
                String value = ev.get(0).value();
                checkEquals("2", value, "1+1 = 2");
            });

            run("variables de session", () -> {
                engine.eval("var x = 41;");
                List<SnippetEvent> ev = engine.eval("x + 1");
                checkEquals("42", ev.get(0).value(), "x+1 = 42 (session conservée)");
            });

            run("Preuve Iridium : les métriques croissent (comptage exact)", () -> {
                String snap = engine.iridiumMetricsSnapshot();
                System.out.println("   métriques après evals : " + snap);
                check(snap.contains("completed="), "métriques présentes");
                // 3 evals faites jusqu'ici (1+1, var x, x+1). B1 (revue 4I) : submit() instrumente
                // déjà en interne — sans double wrap, completed doit être EXACTEMENT 3.
                // Un double wrap donnerait 6 : ce check strict le détecte.
                int completed = extractCompleted(snap);
                checkEquals(3, completed, "completed == 3 (1 par eval, pas de double instrumentation)");
            });

            run("Sérialisation : evals successives correctes", () -> {
                for (int i = 0; i < 5; i++) {
                    List<SnippetEvent> ev = engine.eval("" + i + "*2");
                    checkEquals(String.valueOf(i * 2), ev.get(0).value(), "eval " + i + "*2");
                }
            });

            run("commande /iridium (preuve visible console)", () -> {
                String out = engine.runCommand("/iridium");
                System.out.println("   /iridium -> " + out.replace("\n", " | ").trim());
                check(out.contains("[iridium]"), "préfixe [iridium] présent");
                check(out.contains("ACTIF") || out.contains("completed="),
                        "confirme l'usage d'Iridium ou affiche les métriques");
                check(out.contains("completed="), "métriques affichées dans la console");
            });

            run("Fermeture propre", () -> {
                engine.close();
                check(!engine.isReady(), "moteur arrêté");
                check(engine.iridiumMetricsSnapshot().contains("non initialisé"),
                        "Iridium libéré après close()");
            });
        } finally {
            try {
                engine.close();
            } catch (Throwable ignored) {
            }
        }

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK JShellIridium : " + checks + " checks");
    }

    private static int extractCompleted(String snapshot) {
        for (String part : snapshot.split(",")) {
            part = part.trim();
            if (part.startsWith("completed=")) {
                try {
                    return Integer.parseInt(part.substring("completed=".length()));
                } catch (NumberFormatException e) {
                    return -1;
                }
            }
        }
        return -1;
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
