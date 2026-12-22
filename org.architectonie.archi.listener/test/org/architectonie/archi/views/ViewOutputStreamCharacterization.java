package org.architectonie.archi.views;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Lot 4H.1 (R1) — Caractérisation headless de {@link ViewOutputStream} : reconstitution des
 * gros blocs que PrintStream découpe en chunks de 8 Ko, et émission sur flush().
 * Utilise textWidget=null + lineListener (aucun SWT sollicité).
 */
public final class ViewOutputStreamCharacterization {

    private static int checks;
    private static int failures;

    private ViewOutputStreamCharacterization() {
    }

    public static void main(String[] args) {
        run("println court = 1 bloc", ViewOutputStreamCharacterization::shortPrintln);
        run("gros bloc en chunks = 1 bloc reconstitué", ViewOutputStreamCharacterization::bigBlockChunks);
        run("flush émet le restant", ViewOutputStreamCharacterization::flushEmitsRemaining);
        run("multi-lignes préservé", ViewOutputStreamCharacterization::multiLinePreserved);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ViewOutputStream : " + checks + " checks");
    }

    private static ViewOutputStream newCollecting(List<String> blocks) {
        ViewOutputStream vos = new ViewOutputStream(null);
        vos.setLineListener(blocks::add);
        return vos;
    }

    private static void writeStr(ViewOutputStream vos, String s) throws Exception {
        byte[] b = s.getBytes(StandardCharsets.UTF_8);
        vos.write(b, 0, b.length);
    }

    private static void shortPrintln() {
        try {
            List<String> blocks = new ArrayList<>();
            ViewOutputStream vos = newCollecting(blocks);
            writeStr(vos, "Bonjour\n");
            checkEquals(1, blocks.size(), "1 bloc émis");
            checkEquals("Bonjour", blocks.get(0), "bloc sans le \\n final");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void bigBlockChunks() {
        try {
            List<String> blocks = new ArrayList<>();
            ViewOutputStream vos = newCollecting(blocks);
            // Simule un gros println (>8 Ko) découpé par PrintStream en 2 chunks.
            String big = "x".repeat(9000) + "\n";
            String chunk1 = big.substring(0, 8192); // sans \n final = milieu de bloc
            String chunk2 = big.substring(8192);    // se termine par \n = fin de println
            check(!chunk1.endsWith("\n"), "chunk1 sans \\n (milieu de bloc)");
            check(chunk2.endsWith("\n"), "chunk2 avec \\n final");
            writeStr(vos, chunk1);
            checkEquals(0, blocks.size(), "chunk1 bufferisé, rien émis");
            writeStr(vos, chunk2);
            checkEquals(1, blocks.size(), "1 seul bloc reconstitué après chunk2");
            checkEquals(9000, blocks.get(0).length(), "bloc complet de 9000 caractères");
            check(blocks.get(0).equals("x".repeat(9000)), "contenu intact, sans \\n final");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void flushEmitsRemaining() {
        try {
            List<String> blocks = new ArrayList<>();
            ViewOutputStream vos = newCollecting(blocks);
            writeStr(vos, "partiel"); // print() sans \n : bufferisé
            checkEquals(0, blocks.size(), "print partiel bufferisé");
            vos.flush();
            checkEquals(1, blocks.size(), "flush émet le restant");
            checkEquals("partiel", blocks.get(0), "contenu du print partiel");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    private static void multiLinePreserved() {
        try {
            List<String> blocks = new ArrayList<>();
            ViewOutputStream vos = newCollecting(blocks);
            writeStr(vos, "ligne1\nligne2\nligne3\n");
            checkEquals(1, blocks.size(), "multi-lignes = 1 bloc");
            checkEquals("ligne1\nligne2\nligne3", blocks.get(0), "continuations préservées dans le bloc");
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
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
