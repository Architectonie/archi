package org.architectonie.archi.views.jshell.evolv;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;

import org.iridium.proc.java.executor.IridExecutorManager;
import org.iridium.proc.java.executor.obs.ExecutionLogger;
import org.iridium.proc.java.executor.obs.ExecutionMetrics;
import org.iridium.proc.java.executor.obs.ExecutionMode;

import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SnippetEvent;
import jdk.jshell.SourceCodeAnalysis;

/**
 * FEAT_030.1 — Moteur JShell embarqué de la vue « JShell (Evolv.) ».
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
    /** Sub-feature /models — variable exposant TOUS les modèles ouverts. Fallback OSGi : {@code List<String>}
     *  de descriptions (objets typés {@code IArchimateModel} indisponibles — classloader snippets, chantier prévu). */
    public static final String VAR_MODELS = "models";

    /** Aide des commandes slash (l'API JShell.eval ne les traite pas : /vars, /list... sont REJECTED). */
    public static final String HELP =
            "Commandes : /help /load /model /models /elements /relations /find <texte> /iridium /list /vars /methods /types /imports /reset /clear /exit\n"
            + "  /load    recharge le modèle courant (actif) -> variables 'modelName' et 'modelSummary'\n"
            + "  /model   résumé du modèle courant (id, fichier, compteurs)\n"
            + "  /models  expose TOUS les modèles ouverts -> variable 'models' (List<String> de descriptions, fallback OSGi) + table\n"
            + "  /elements, /relations, /find <texte>  listent les entités en mémoire du modèle courant\n"
            + "  /iridium    métriques de l'executor Iridium dédié (preuve que les eval y sont routés)\n"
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

    /** Lot 4I — logger slf4j standard (compatible tout binding) pour l'instrumentation Iridium. */
    private static final org.slf4j.Logger IRIDIUM_LOG =
            org.slf4j.LoggerFactory.getLogger("JShell-Evolv.Iridium");

    // Lot 4I — exécuteur Iridium MONO-THREAD dédié : sérialise les eval JShell (JShell n'est
    // pas thread-safe) tout en instrumentant l'exécution (métriques + logs via submit()).
    // R1 (revue) : volatile — écrits dans start() après la publication de jshell.
    private volatile IridExecutorManager iridiumExecutor;
    private volatile ExecutionMetrics iridiumMetrics;

    /** Lot 4I — Initialise l'exécuteur Iridium mono-thread dédié (idempotent, robuste). */
    private void ensureIridiumExecutor() {
        if (iridiumExecutor != null) {
            return;
        }
        try {
            ExecutionMetrics metrics = new ExecutionMetrics(ExecutionMode.THREAD_POOL.name());
            // Logger slf4j-safe : LogbackExecutionLogger caste SLF4J en ch.qos.logback.classic.Logger
            // et plante (ClassCastException) si le binding SLF4J n'est pas logback (ex. Jetty).
            // L'API slf4j standard fonctionne avec n'importe quel binding.
            ExecutionLogger execLogger = new ExecutionLogger() {
                @Override
                public void logMetrics(ExecutionMetrics m) {
                    IRIDIUM_LOG.info("JShell eval metrics: active={}, completed={}, failed={}, totalMs={}",
                            m.getActiveTasks(), m.getCompletedTasks(), m.getFailedTasks(), m.getTotalExecutionTime());
                }

                @Override
                public void logError(String msg, Throwable t) {
                    IRIDIUM_LOG.error("JShell eval error: " + msg, t);
                }
            };
            iridiumExecutor = IridExecutorManager.newSingleThreadExecutor("JShell-Evolv", metrics, execLogger);
            iridiumMetrics = metrics;
            IRIDIUM_LOG.info("Exécuteur Iridium mono-thread 'JShell-Evolv' initialisé — les eval JShell y seront routés");
        } catch (Throwable t) {
            // Robustesse : si Iridium échoue, on continue sans (repli direct dans eval).
            // R6 (revue) : ne PAS écrire startFailure — un échec Iridium n'est pas un échec de
            // démarrage JShell (start() retourne true et le moteur reste utilisable en repli).
            IRIDIUM_LOG.warn("Iridium non initialisé, repli direct pour eval : {}", t.toString());
            iridiumExecutor = null;
            iridiumMetrics = null;
        }
    }

    /**
     * Lot 4I — instantané des métriques Iridium de l'exécuteur JShell (supervision / tests).
     * Preuve que les eval passent bien par Iridium : {@code completed} croît à chaque eval.
     */
    public String iridiumMetricsSnapshot() {
        ExecutionMetrics m = iridiumMetrics;
        if (m == null) {
            return "[Iridium non initialisé — repli direct]";
        }
        try {
            return "active=" + m.getActiveTasks() + ", completed=" + m.getCompletedTasks()
                    + ", failed=" + m.getFailedTasks() + ", totalTimeMs=" + m.getTotalExecutionTime();
        } catch (Throwable t) {
            return "[métriques indisponibles : " + t + "]";
        }
    }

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
            ensureIridiumExecutor(); // Lot 4I : exécuteur Iridium mono-thread dédié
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
     * <p>Lot 4I (corrigé revue) — l'évaluation est soumise à l'exécuteur Iridium <b>mono-thread</b>
     * dédié (instrumentation métriques+logs assurée par {@code submit()} lui-même). Le comportement
     * reste <b>synchrone</b> ({@code future.get()}).</p>
     *
     * <p><b>B2 (revue)</b> : {@code synchronized} conservé — il garantit l'exclusion mutuelle avec
     * {@code runCommand}/{@code drainConsoleOutput}/{@code close} (tous synchronisés), donc pas
     * d'accès concurrent à JShell (non thread-safe). <b>B3</b> : {@code close()} (synchronized)
     * attend ainsi naturellement la fin de l'eval en cours.</p>
     *
     * @return les événements (snippet events) ; liste vide en cas d'erreur interne.
     */
    public synchronized List<SnippetEvent> eval(String code) {
        JShell js = jshell;
        if (js == null || code == null || code.isBlank()) {
            return List.of();
        }
        IridExecutorManager exec = iridiumExecutor;
        if (exec == null) {
            // Repli direct (sérialisé par le présent verrou) si Iridium absent.
            try {
                return js.eval(code);
            } catch (Throwable t) {
                return List.of();
            }
        }
        try {
            // B1 (revue 4I) : submit() instrumente DÉJÀ le callable en interne (mêmes metrics/logger
            // passés à newSingleThreadExecutor) — ne PAS re-wrapper via InstrumentedTask, sinon
            // double comptage des métriques (1 eval comptait completed=2).
            // Log de preuve : tracé DEPUIS le thread Iridium pour confirmer l'usage de l'executor.
            Callable<List<SnippetEvent>> callable = () -> {
                IRIDIUM_LOG.info("eval JShell exécuté sur thread Iridium [{}] ({} chars)",
                        Thread.currentThread().getName(), code.length());
                return js.eval(code);
            };
            long t0 = System.nanoTime();
            List<SnippetEvent> result = exec.submit(callable).get();
            long ms = (System.nanoTime() - t0) / 1_000_000L;
            IRIDIUM_LOG.info("eval Iridium terminé en {} ms -> {} event(s)", ms, result.size());
            return result;
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt(); // R4 (revue) : restaurer le flag d'interruption
            return List.of();
        } catch (Throwable t) {
            return List.of();
        }
    }

    /**
     * FEAT_030.1 — Charge le modèle Archi courant (actif) et l'expose dans la session JShell.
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

    /**
     * Sub-feature /models (FEAT_030.1) — expose TOUS les modèles Archi ouverts dans la session
     * JShell sous forme d'une variable {@code models}, puis retourne une table descriptive.
     *
     * <p><b>Fallback robuste OSGi</b> : les snippets ne chargent PAS les classes du bundle
     * ({@code NoClassDefFoundError: …ModelBindings} constaté à l'exécution — le {@code -classpath}
     * de {@link SnippetClasspath} ne sert qu'à la compilation en mode local JShell). On injecte donc
     * une {@code List<String>} (JDK, visible des snippets) construite <b>côté moteur</b> sous forme
     * de littéraux, plutôt qu'un appel à {@code ModelBindings} depuis le snippet. Cible à terme :
     * objets typés {@code IArchimateModel} via un {@code ExecutionControl} déléguant à OSGi
     * (chantier « classloader »).</p>
     */
    public synchronized String loadModels() {
        String table;
        List<String> summaries;
        try {
            table = ModelBindings.describeAll();
            summaries = ModelBindings.allModelSummaries();
        } catch (Throwable t) {
            return "[models] échec du listage : " + t + "\n";
        }
        JShell js = jshell;
        if (js == null) {
            return "[models] " + table + "[models] moteur non prêt — variable non injectée\n";
        }
        // Construction du snippet d'injection : List<String> models = Arrays.asList("…", "…", …)
        StringBuilder snippet = new StringBuilder();
        snippet.append("java.util.List<String> ").append(VAR_MODELS)
               .append(" = java.util.Arrays.asList(");
        for (int i = 0; i < summaries.size(); i++) {
            if (i > 0) {
                snippet.append(", ");
            }
            snippet.append(quote(summaries.get(i)));
        }
        snippet.append(");");
        List<SnippetEvent> ev = eval(snippet.toString());
        for (SnippetEvent e : ev) {
            Throwable ex = e.exception();
            if (ex != null) {
                return "[models] " + table + "[models] ÉCHEC injection '" + VAR_MODELS + "' : "
                        + ex.getClass().getName() + ": " + ex.getMessage() + "\n";
            }
        }
        if (isRejected(ev)) {
            return "[models] " + table + "[models] injection rejetée à la compilation.\n"
                    + diagnosticsOf(ev);
        }
        return "[models] variable '" + VAR_MODELS + "' injectée (List<String>, " + summaries.size()
                + " modèle(s)) — ex: " + VAR_MODELS + ".size(), " + VAR_MODELS + ".get(0)\n"
                + "[models] NOTE fallback : descriptions String (objets typés IArchimateModel "
                + "indisponibles — classloader OSGi, chantier prévu).\n" + table;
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
     *
     * <p><b>R1 (revue 4I)</b> : {@code synchronized} — JShell n'est pas thread-safe ; sans ce
     * verrou, un {@code complete()} (thread UI) pouvait entrer en course avec un {@code eval}
     * exécuté sur le thread Iridium. Désormais sous le même moniteur que eval/runCommand/close.
     */
    public synchronized List<String> complete(String partialText) {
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
                // FEAT_030.1 : charge le modèle courant (actif) dans la session (variables modelName/modelSummary)
                return loadModel();
            case "/model":
                return ModelBindings.describeCurrent() + "\n";
            case "/models":
                // Sub-feature /models (FEAT_030.1) : expose TOUS les modèles ouverts (variable 'models').
                return loadModels();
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
            case "/iridium":
                // Lot 4I : preuve visible de l'usage d'Iridium (métriques de l'executor dédié).
                return "[iridium] " + iridiumMetricsSnapshot() + "\n"
                        + (iridiumExecutor != null
                                ? "[iridium] executor mono-thread dédié 'JShell-Evolv' ACTIF — les eval y sont routés\n"
                                : "[iridium] repli direct (Iridium non initialisé)\n");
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
        // Lot 4I : arrêt de l'exécuteur Iridium dédié (évite une fuite de thread).
        // B3 (revue) : close() étant synchronized, il ne s'exécute qu'après la fin de l'eval en
        // cours (qui détient le même verrou) — le snippet n'est plus interrompu à mi-exécution.
        // awaitTermination confirme que le thread Iridium a bien terminé.
        IridExecutorManager exec = iridiumExecutor;
        iridiumExecutor = null;
        iridiumMetrics = null;
        if (exec != null) {
            try {
                exec.shutdown();
                // R2 (revue 4I) : ne pas ignorer le résultat — logger le timeout et tenter un
                // shutdownNow() de secours si le worker n'a pas terminé dans le délai.
                boolean terminated = exec.awaitTermination(5, java.util.concurrent.TimeUnit.SECONDS);
                if (!terminated) {
                    IRIDIUM_LOG.warn("close(): executor Iridium non terminé sous 5 s — shutdownNow() de secours");
                    exec.shutdownNow();
                }
            } catch (Throwable t) {
                IRIDIUM_LOG.warn("close(): erreur à l'arrêt de l'executor Iridium : {}", String.valueOf(t));
            }
        }
    }

}
