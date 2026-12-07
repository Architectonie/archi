package org.architectonie.archi.views.jshell.evolv;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SnippetEvent;
import jdk.jshell.SourceCodeAnalysis;

/**
 * FEAT_30.1 — Moteur JShell embarqué de la vue « JShell (Evolv.) ».
 *
 * <p>Classe volontairement <b>indépendante de SWT</b> : elle encapsule le cycle de vie de
 * {@link jdk.jshell.JShell} (démarrage in-process, évaluation, autocomplétion via
 * {@link SourceCodeAnalysis}, snippets de démarrage) et peut être testée hors RCP.
 *
 * <p>La sortie console des snippets ({@code System.out}/{@code System.err}) est capturée
 * dans un buffer interne, à drainer via {@link #drainConsoleOutput()} après chaque évaluation.
 */
public final class JShellEvolvEngine {

    /**
     * Noms des variables de session exposant le modèle courant (objets bundle non chargeables
     * à l'exécution par les snippets en OSGi : on expose donc des String, voir {@link #loadModel()}).
     */
    public static final String VAR_MODEL_NAME = "modelName";
    public static final String VAR_MODEL_SUMMARY = "modelSummary";

    /** Aide des commandes slash (l'API JShell.eval ne les traite pas : /vars, /list... sont REJECTED). */
    public static final String HELP =
            "Commandes : /help /load /model /elements /relations /find <texte> /list /vars /methods /types /imports /reset /clear /exit\n"
            + "  /load    recharge le modèle courant (actif) -> variables 'modelName' et 'modelSummary'\n"
            + "  /model   résumé du modèle courant (id, fichier, compteurs)\n"
            + "  /elements, /relations, /find <texte>  listent les entités en mémoire du modèle courant\n"
            + "Exemples Java viables :\n"
            + "  1+1                          -> 2\n"
            + "  var x = 41;                  -> déclare une variable\n"
            + "  import java.util.*;          -> import (wildcard OK)\n"
            + "  import static java.lang.Math.max;\n"
            + "  modelName                    -> nom du modèle courant (String, null si aucun)\n"
            + "  modelSummary                 -> résumé du modèle\n"
            + "  System.out.println(\"...\")    -> sortie capturée dans la console\n";

    private final ByteArrayOutputStream consoleBuffer = new ByteArrayOutputStream();
    private volatile JShell jshell;
    private volatile Throwable startFailure;
    private String snippetClasspath;

    /**
     * Démarre le JShell embarqué sans classpath explicite (snippet sees JDK only).
     *
     * @return true si le moteur est prêt.
     */
    public synchronized boolean start() {
        return start(null);
    }

    /**
     * Démarre le JShell embarqué (in-process, mémoire RCP partagée). Thread-safe, idempotent.
     *
     * @param snippetClasspath classpath passé aux snippets via {@code -classpath}
     *                         (voir {@link SnippetClasspath}) pour rendre visibles les classes
     *                         des bundles OSGi (ModelBindings, API Archi, artec-*) ; null pour ignorer.
     * @return true si le moteur est prêt.
     */
    public synchronized boolean start(String snippetClasspath) {
        if (jshell != null) {
            return true;
        }
        try {
            consoleBuffer.reset();
            this.snippetClasspath = snippetClasspath;
            PrintStream ps = new PrintStream(consoleBuffer, true, StandardCharsets.UTF_8.name());
            JShell.Builder builder = JShell.builder()
                    .out(ps)
                    .err(ps);
            if (snippetClasspath != null && !snippetClasspath.isBlank()) {
                builder.compilerOptions("-classpath", snippetClasspath);
            }
            jshell = builder.build();
            return true;
        } catch (Throwable t) {
            startFailure = t;
            jshell = null;
            return false;
        }
    }

    /** @return true si le JShell est démarré et utilisable. */
    public boolean isReady() {
        return jshell != null;
    }

    /** @return l'échec de démarrage éventuel (null si OK). */
    public Throwable startFailure() {
        return startFailure;
    }

    /**
     * Évalue du code Java dans le JShell embarqué.
     *
     * @return les événements (snippet events) ; liste vide en cas d'erreur interne.
     */
    public synchronized List<SnippetEvent> eval(String code) {
        JShell js = jshell;
        if (js == null || code == null || code.isBlank()) {
            return List.of();
        }
        try {
            return js.eval(code);
        } catch (Throwable t) {
            return List.of();
        }
    }

    /**
     * FEAT_30.1 — Charge le modèle Archi courant (actif) et l'expose dans la session JShell.
     *
     * <p>Côté moteur (classloader du bundle — seul fiable en OSGi, les snippets ne peuvent pas
     * charger de classes de bundle à l'exécution), on renseigne les variables de session
     * {@code modelName} (String) et {@code modelSummary} (String).
     *
     * @return le texte à afficher dans la console (nom du modèle + résumé, ou null si absent).
     */
    public synchronized String loadModel() {
        String name;
        String summary;
        try {
            name = ModelBindings.currentModelName();
            summary = ModelBindings.describeCurrent();
        } catch (Throwable t) {
            return "[load] échec du chargement du modèle : " + t + "\n";
        }
        JShell js = jshell;
        if (js != null) {
            // type explicite String : « var x = null; » serait rejeté par JShell
            eval("String " + VAR_MODEL_NAME + " = " + quote(name) + ";");
            eval("String " + VAR_MODEL_SUMMARY + " = " + quote(summary) + ";");
        }
        return "[load] modelName <- " + (name == null ? "null (aucun modèle ouvert)" : "« " + name + " »")
                + "\n" + summary + "\n";
    }

    /** Échappe une chaîne pour la mettre entre guillemets dans un snippet Java. */
    private static String quote(String s) {
        if (s == null) {
            return "null";
        }
        return '"' + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n").replace("\r", "\\r") + '"';
    }

    /**
     * @return true si le dernier snippet évalué a été rejeté (syntaxe incomplète, etc.).
     */
    public static boolean isRejected(List<SnippetEvent> events) {
        for (SnippetEvent ev : events) {
            if (ev.status() == Snippet.Status.REJECTED) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return les diagnostics javac (erreurs) des snippets des événements donnés,
     *         pour expliquer un rejet (ex: « package org.architectonie... does not exist »).
     */
    public synchronized String diagnosticsOf(List<SnippetEvent> events) {
        JShell js = jshell;
        if (js == null || events == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (SnippetEvent ev : events) {
            if (ev.snippet() == null) {
                continue;
            }
            try {
                js.diagnostics(ev.snippet()).forEach(d -> {
                    if (d.isError()) {
                        sb.append("diag: ").append(d.getMessage(null)).append('\n');
                    }
                });
            } catch (Throwable ignored) {
            }
        }
        return sb.toString();
    }

    /**
     * Autocomplétion basée sur {@link SourceCodeAnalysis} : retourne les suggestions JShell
     * pour le texte partiel donné, filtrées sur le dernier token saisi.
     */
    public List<String> complete(String partialText) {
        JShell js = jshell;
        if (js == null || partialText == null || partialText.isBlank()) {
            return List.of();
        }
        try {
            int[] anchor = new int[1];
            List<SourceCodeAnalysis.Suggestion> suggestions =
                    js.sourceCodeAnalysis().completionSuggestions(partialText, partialText.length(), anchor);
            // anchor[0] = début du token en cours de complétion ; la continuation s'y ajoute.
            int a = anchor[0];
            if (a < 0 || a > partialText.length()) {
                a = partialText.length();
            }
            String typed = partialText.substring(a);
            List<String> out = new ArrayList<>();
            for (SourceCodeAnalysis.Suggestion s : suggestions) {
                String continuation = s == null ? null : s.continuation();
                if (continuation != null && !continuation.isEmpty()) {
                    // si la continuation contient déjà le token tapé, ne pas le dupliquer
                    out.add(continuation.startsWith(typed) ? continuation : typed + continuation);
                }
            }
            return out;
        } catch (Throwable t) {
            return List.of();
        }
    }

    /** @return la sortie console (System.out/err) accumulée depuis le dernier drain. */
    public synchronized String drainConsoleOutput() {
        if (consoleBuffer.size() == 0) {
            return "";
        }
        String out = consoleBuffer.toString(StandardCharsets.UTF_8);
        consoleBuffer.reset();
        return out;
    }

    /** @return true si la saisie est une commande slash (ex: {@code /vars}). */
    public static boolean isCommand(String code) {
        return code != null && code.trim().startsWith("/");
    }

    /**
     * Exécute une commande slash ({@code /help}, {@code /list}, {@code /vars}, {@code /methods},
     * {@code /types}, {@code /imports}, {@code /reset}, {@code /exit}) — non gérées par
     * {@link JShell#eval(String)} qui les rejette — et retourne le texte à afficher.
     */
    public synchronized String runCommand(String line) {
        String cmd = line.trim();
        String base = cmd.contains(" ") ? cmd.substring(0, cmd.indexOf(' ')).toLowerCase() : cmd.toLowerCase();
        JShell js = jshell;
        switch (base) {
            case "/help":
                return HELP;
            case "/list":
                if (js == null) return "[moteur non prêt]";
                return js.snippets()
                        .map(s -> s.id() + "\t" + s.kind() + "\t"
                                + s.source().replace("\n", "\\n"))
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("[aucun snippet]") + "\n";
            case "/vars":
                if (js == null) return "[moteur non prêt]";
                return js.variables()
                        .map(v -> v.name() + " : " + v.typeName())
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("[aucune variable]") + "\n";
            case "/methods":
                if (js == null) return "[moteur non prêt]";
                return js.methods()
                        .map(m -> m.signature())
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("[aucune méthode]") + "\n";
            case "/types":
                if (js == null) return "[moteur non prêt]";
                return js.types()
                        .map(t -> t.name() + " : " + t.kind())
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("[aucun type]") + "\n";
            case "/imports":
                if (js == null) return "[moteur non prêt]";
                return js.imports()
                        .map(i -> i.source())
                        .reduce((a, b) -> a + "\n" + b)
                        .orElse("[aucun import]") + "\n";
            case "/load":
                // FEAT_30.1 : charge le modèle courant (actif) dans la session (variables modelName/modelSummary)
                return loadModel();
            case "/model":
                return ModelBindings.describeCurrent() + "\n";
            case "/elements":
                return ModelBindings.listElements();
            case "/relations":
                return ModelBindings.listRelations();
            case "/find":
                String query = cmd.contains(" ") ? cmd.substring(cmd.indexOf(' ') + 1).trim() : "";
                if (query.isEmpty()) {
                    return "[usage: /find <texte>]\n";
                }
                return ModelBindings.find(query);
            case "/reset":
                close();
                return start(snippetClasspath)
                        ? "[session réinitialisée — 'model' n'est plus défini, recharger via ModelBindings]\n"
                        : "[échec du reset : " + startFailure + "]\n";
            case "/exit":
            case "/quit":
                close();
                return "[moteur JShell fermé — /reset ou rouvrir la vue pour redémarrer]\n";
            default:
                return "[commande inconnue : " + base + " — /help pour la liste]\n";
        }
    }

    /** Arrêt propre du moteur (appelé au dispose de la vue). */
    public synchronized void close() {
        JShell js = jshell;
        jshell = null;
        if (js != null) {
            try {
                js.close();
            } catch (Throwable ignored) {
                // rollback-safe : jamais propager
            }
        }
    }

}
