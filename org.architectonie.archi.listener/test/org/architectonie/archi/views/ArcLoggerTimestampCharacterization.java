package org.architectonie.archi.views;

import java.time.LocalTime;

/**
 * Lot 4H — Caractérisation headless de {@link SimpleListenerView#prefixWithTimestamp} :
 * préfixe heure {@code HH:mm:ss} + indent des lignes de continuation (même espace).
 * Sans SWT.
 */
public final class ArcLoggerTimestampCharacterization {

    private static int checks;
    private static int failures;

    private ArcLoggerTimestampCharacterization() {
    }

    public static void main(String[] args) {
        run("Ligne simple horodatée", ArcLoggerTimestampCharacterization::simpleLine);
        run("Multi-lignes alignées", ArcLoggerTimestampCharacterization::multiLine);
        run("Cas limites", ArcLoggerTimestampCharacterization::edgeCases);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcLoggerTimestamp : " + checks + " checks");
    }

    private static void simpleLine() {
        LocalTime t = LocalTime.of(10, 30, 46);
        checkEquals("10:30:46 Bonjour", SimpleListenerView.prefixWithTimestamp("Bonjour", t),
                "ligne simple préfixée");
        // Zero-padding de l'heure.
        checkEquals("09:05:03 X", SimpleListenerView.prefixWithTimestamp("X", LocalTime.of(9, 5, 3)),
                "heure zero-padded HH:mm:ss");
        checkEquals("23:59:59 Y", SimpleListenerView.prefixWithTimestamp("Y", LocalTime.of(23, 59, 59)),
                "fin de journée");
    }

    private static void multiLine() {
        LocalTime t = LocalTime.of(10, 30, 46);
        // "10:30:46 " = 9 caractères → indent de 9 espaces pour les continuations.
        String indent = " ".repeat(9);
        String out = SimpleListenerView.prefixWithTimestamp("ligne1\nligne2\nligne3", t);
        checkEquals("10:30:46 ligne1\n" + indent + "ligne2\n" + indent + "ligne3", out,
                "continuations alignées sous le message");
        // L'indent aligne le texte sous le message, PAS sous l'heure : la 1ère ligne de
        // continuation doit commencer à la même colonne que « ligne1 ».
        String[] lines = out.split("\n");
        checkEquals(3, lines.length, "3 lignes");
        check(lines[1].startsWith(indent) && lines[1].substring(9).equals("ligne2"),
                "ligne2 indentée de 9 espaces");
        check(lines[0].indexOf('l') == lines[1].indexOf('l'),
                "« ligne1 » et « ligne2 » alignées à la même colonne");
        // Stack trace typique (lignes déjà indentées) : l'indent s'AJOUTE.
        String stack = SimpleListenerView.prefixWithTimestamp("java.lang.Exception\n\tat foo.Bar.go(Bar.java:12)", t);
        check(stack.startsWith("10:30:46 java.lang.Exception\n" + indent + "\tat foo.Bar.go"),
                "stack trace : indent + indentation d'origine conservée");
    }

    private static void edgeCases() {
        LocalTime t = LocalTime.of(10, 30, 46);
        checkEquals(null, SimpleListenerView.prefixWithTimestamp(null, t), "null → null");
        // Ligne vide : préfixe seul.
        checkEquals("10:30:46 ", SimpleListenerView.prefixWithTimestamp("", t), "ligne vide → préfixe seul");
        // Ligne vide au milieu d'un multi-lignes : non indentée (pas d'espaces orphelins).
        String out = SimpleListenerView.prefixWithTimestamp("a\n\nb", t);
        checkEquals("10:30:46 a\n\n" + " ".repeat(9) + "b", out, "ligne vide intermédiaire non indentée");
        // Un \n final ne crée pas de ligne indentée orpheline.
        String trailing = SimpleListenerView.prefixWithTimestamp("a\n", t);
        checkEquals("10:30:46 a\n", trailing, "\\n final sans indent orphelin");
        // R3 (revue 4H.1) : \r\n Windows géré (le \r est consommé par le split).
        checkEquals("10:30:46 a\n" + " ".repeat(9) + "b",
                SimpleListenerView.prefixWithTimestamp("a\r\nb", t), "R3 : \\r\\n Windows aligné");
        checkEquals("10:30:46 a\n", SimpleListenerView.prefixWithTimestamp("a\r\n", t),
                "R3 : \\r\\n final sans indent orphelin");
        // R4 (revue 4H.1) : block null → null (déjà couvert) ; time null = contrat documenté (NPE).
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
