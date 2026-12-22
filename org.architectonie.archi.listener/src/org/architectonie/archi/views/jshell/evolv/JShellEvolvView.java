package org.architectonie.archi.views.jshell.evolv;

import org.architectonie.archi.views.ArtecViewRegistry;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.fieldassist.ContentProposalAdapter;
import org.eclipse.jface.fieldassist.TextContentAdapter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.graphics.FontData;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

import jdk.jshell.SnippetEvent;

/**
 * View RCP « JShell Evolv - Artec » — FEAT_030.1, extension de FEAT_030 (JShellView).
 *
 * <p>Améliorations par rapport à FEAT_030 :
 * <ul>
 *   <li><b>Console agrandie</b> : police monospace réglable (A+ / A-), taille initiale 11,</li>
 *   <li><b>Couleurs</b> : prompt, écho, résultats, erreurs, infos (voir {@link EvolvConsoleTheme}),</li>
 *   <li><b>Autocomplétion</b> : Ctrl+Espace ou frappe ('.', lettres) via SourceCodeAnalysis du JShell
 *       (voir {@link EvolvCompletionProvider}),</li>
 *   <li><b>Historique des commandes</b> : flèches Haut/Bas dans le champ de saisie,</li>
 *   <li><b>Variable {@code model} pré-chargée</b> au démarrage, avec print du résumé du modèle
 *       et un exemple d'invocation Java sur le modèle en mémoire (voir {@link ModelBindings}).</li>
 * </ul>
 *
 * <p>Le code est isolé dans le package {@code org.architectonie.archi.views.jshell.evolv} :
 * la vue (SWT) ne contient que le câblage UI ; le moteur ({@link JShellEvolvEngine}) et le pont
 * modèle ({@link ModelBindings}) sont indépendants de SWT.
 *
 * <p>Robustesse RCP : try/catch + threads daemon ; aucune erreur ne fait échouer Archi.
 */
public class JShellEvolvView extends ViewPart {

    public static final String ID = "org.architectonie.archi.views.jshell.evolv.JShellEvolvView";

    private static final int FONT_MIN = 8;
    private static final int FONT_MAX = 24;
    private static final int FONT_DEFAULT = 10;

    private StyledText output;
    private Text input;
    private EvolvConsoleTheme theme;
    private Font consoleFont;
    private int fontSize = FONT_DEFAULT;

    /** Historique des commandes saisies (rappel par flèches Haut/Bas). */
    private final List<String> history = new ArrayList<>();
    private int historyIndex = 0;

    private final JShellEvolvEngine engine = new JShellEvolvEngine();

    @Override
    public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
        parent.setLayout(new GridLayout(1, false));

        Label title = new Label(parent, SWT.WRAP);
        title.setText(ArtecViewRegistry.tabLabel(ID)
                + " — #FEAT_030.1 : console colorée, autocomplétion (Ctrl+Espace), historique (Haut/Bas), « var model » pré-chargé");
        title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // --- Console (agrandie, colorée) ---
        output = new StyledText(parent, SWT.BORDER | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL | SWT.READ_ONLY);
        output.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        theme = new EvolvConsoleTheme(output.getDisplay());
        applyFont();

        // --- Barre de saisie + zoom + actions ---
        Composite inputBar = new Composite(parent, SWT.NONE);
        inputBar.setLayout(new GridLayout(7, false));
        inputBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        input = new Text(inputBar, SWT.BORDER | SWT.SINGLE);
        input.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        input.setMessage("Code Java — autocomplétion : Ctrl+Espace ou '.' ; historique : Haut/Bas (ex: model.getName())");
        input.addListener(SWT.DefaultSelection, e -> evalInput());
        input.addListener(SWT.KeyDown, e -> onInputKeyDown(e));

        // Autocomplétion FEAT_030.1 (SourceCodeAnalysis du JShell embarqué)
        char[] autoChars = ".abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ_".toCharArray();
        ContentProposalAdapter proposalAdapter = new ContentProposalAdapter(
                input, new TextContentAdapter(), new EvolvCompletionProvider(engine),
                org.eclipse.jface.bindings.keys.KeyStroke.getInstance(SWT.SPACE, SWT.CTRL),
                autoChars);
        proposalAdapter.setProposalAcceptanceStyle(ContentProposalAdapter.PROPOSAL_REPLACE);
        proposalAdapter.setLabelProvider(new org.eclipse.jface.viewers.LabelProvider() {
            @Override
            public String getText(Object element) {
                return element instanceof org.eclipse.jface.fieldassist.IContentProposal p ? p.getContent() : String.valueOf(element);
            }
        });

        Button zoomOutButton = new Button(inputBar, SWT.PUSH);
        zoomOutButton.setText("A-");
        zoomOutButton.setToolTipText("Réduire la console");
        zoomOutButton.addListener(SWT.Selection, e -> zoom(-1));

        Button zoomInButton = new Button(inputBar, SWT.PUSH);
        zoomInButton.setText("A+");
        zoomInButton.setToolTipText("Agrandir la console");
        zoomInButton.addListener(SWT.Selection, e -> zoom(+1));

        Button clearButton = new Button(inputBar, SWT.PUSH);
        clearButton.setText("Effacer");
        clearButton.setToolTipText("Effacer la console");
        clearButton.addListener(SWT.Selection, e -> {
            output.setText("");
            theme.append(output, EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.PROMPT);
            scrollToEnd();
        });

        Button copyButton = new Button(inputBar, SWT.PUSH);
        copyButton.setText("Copier");
        copyButton.setToolTipText("Copier toute la console dans le presse-papiers (Ctrl+C marche aussi sur la sélection)");
        copyButton.addListener(SWT.Selection, e -> copyConsoleToClipboard());

        Button evalButton = new Button(inputBar, SWT.PUSH);
        evalButton.setText("Évaluer");
        evalButton.addListener(SWT.Selection, e -> evalInput());

        startEngineAndBootstrap();
    }

    /** FEAT_030.1 : démarre le moteur JShell (si la feature est active) puis pré-charge « model ». */
    private void startEngineAndBootstrap() {
        if (!org.artec.archi.model.feature.ArcFeatures.isActive(
                org.artec.archi.model.feature.ArcFeatureId.FEAT_030_1_JSHELL_EVOLV)) {
            theme.append(output, "[FEAT_030.1 désactivée — activer via ArcFeatures.setActive(FEAT_030_1_JSHELL_EVOLV, true)]\n",
                    EvolvConsoleTheme.Kind.INFO);
            return;
        }
        theme.append(output, "Démarrage de JShell Evolv - Artec...\n", EvolvConsoleTheme.Kind.INFO);
        Thread t = new Thread(() -> {
            // FEAT_030.1 : classpath des bundles OSGi pour que les snippets voient ModelBindings et l'API Archi
            String cp = SnippetClasspath.forEvolv();
            ui(() -> theme.append(output, "[classpath snippets (" + cp.split(java.io.File.pathSeparator).length + ") :]\n"
                    + cp + "\n", EvolvConsoleTheme.Kind.INFO));
            boolean ok = engine.start(cp);
            if (!ok) {
                Throwable err = engine.startFailure();
                ui(() -> {
                    theme.append(output, "[JShell indisponible — Archi non affecté] "
                            + (err == null ? "" : err) + "\n", EvolvConsoleTheme.Kind.ERROR);
                    theme.append(output, EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.PROMPT);
                    scrollToEnd();
                });
                return;
            }
            // Bootstrap FEAT_030.1 : chargement du modèle courant côté moteur (OSGi) + variables
            // de session modelName / modelSummary, puis exemples d'utilisation.
            String loadOut = engine.loadModel();
            ui(() -> theme.append(output, loadOut, EvolvConsoleTheme.Kind.INFO));
            ui(() -> theme.append(output, "Variables de session : modelName, modelSummary — exemples :\n",
                    EvolvConsoleTheme.Kind.INFO));
            evalAndRender(JShellEvolvEngine.VAR_MODEL_NAME + " == null", true);
            evalAndRender(JShellEvolvEngine.VAR_MODEL_NAME, true);
            evalAndRender(JShellEvolvEngine.VAR_MODEL_SUMMARY, true);
            ui(() -> {
                theme.append(output, "JShell Evolv - Artec prêt — autocomplétion : Ctrl+Espace ; historique : Haut/Bas ; commandes : /help\n",
                        EvolvConsoleTheme.Kind.RESULT);
                theme.append(output, EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.PROMPT);
                scrollToEnd();
            });
        }, "jshell-evolv-bootstrap-daemon"); // FEAT_030.1
        t.setDaemon(true);
        t.start();
    }

    /** Évalue la saisie utilisateur dans un thread daemon et rend le résultat coloré. */
    private void evalInput() {
        String code = input.getText().trim();
        if (code.isEmpty()) {
            return;
        }
        input.setText("");
        addToHistory(code);
        if (!engine.isReady()) {
            theme.append(output, "[moteur non prêt]\n" + EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.ERROR);
            scrollToEnd();
            return;
        }
        Thread eval = new Thread(() -> {
            evalAndRender(code, false);
            ui(() -> {
                theme.append(output, EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.PROMPT);
                scrollToEnd();
            });
        }, "jshell-evolv-eval-daemon"); // FEAT_030.1
        eval.setDaemon(true);
        eval.start();
    }

    /** Évalue un snippet (ou une commande /...) et pousse le rendu coloré dans la console (thread appelant). */
    private void evalAndRender(String code, boolean silentEcho) {
        if (!silentEcho) {
            ui(() -> theme.append(output, EvolvConsoleTheme.PROMPT + code + "\n", EvolvConsoleTheme.Kind.ECHO));
        }
        // FEAT_030.1 : commandes slash gérées par le moteur (JShell.eval les rejetterait)
        if (JShellEvolvEngine.isCommand(code)) {
            if (code.trim().equalsIgnoreCase("/clear")) {
                ui(() -> {
                    output.setText("");
                    theme.append(output, EvolvConsoleTheme.PROMPT, EvolvConsoleTheme.Kind.PROMPT);
                });
                return;
            }
            String cmdOut = engine.runCommand(code);
            ui(() -> theme.append(output, cmdOut, EvolvConsoleTheme.Kind.INFO));
            return;
        }
        List<SnippetEvent> events = engine.eval(code);
        StringBuilder result = new StringBuilder();
        boolean rejected = false;
        boolean hasError = false;
        for (SnippetEvent ev : events) {
            if (ev.exception() != null) {
                hasError = true;
                result.append("Exception : ").append(ev.exception()).append('\n');
            } else if (ev.value() != null) {
                result.append(ev.value()).append('\n');
            }
            if (ev.status() == jdk.jshell.Snippet.Status.REJECTED) {
                rejected = true;
            }
        }
        String diags = engine.diagnosticsOf(events);
        String stdout = engine.drainConsoleOutput();
        final String resultText = result.toString();
        final String diagText = diags;
        final String stdoutText = stdout;
        final boolean wasRejected = rejected;
        final boolean hadError = hasError;
        ui(() -> {
            if (!stdoutText.isEmpty()) {
                theme.append(output, stdoutText, EvolvConsoleTheme.Kind.STDOUT);
            }
            if (!resultText.isEmpty()) {
                theme.append(output, resultText, hadError ? EvolvConsoleTheme.Kind.ERROR : EvolvConsoleTheme.Kind.RESULT);
            }
            if (wasRejected) {
                theme.append(output, "[snippet rejeté — syntaxe incomplète ou symbole non résolu]\n",
                        EvolvConsoleTheme.Kind.INFO);
                if (!diagText.isEmpty()) {
                    theme.append(output, diagText, EvolvConsoleTheme.Kind.ERROR);
                }
            }
        });
    }

    /** Rappel des commandes par flèches Haut/Bas dans le champ de saisie. */
    private void onInputKeyDown(org.eclipse.swt.widgets.Event e) {
        if (history.isEmpty()) {
            return;
        }
        if (e.keyCode == SWT.ARROW_UP) {
            if (historyIndex > 0) {
                historyIndex--;
            }
            input.setText(history.get(historyIndex));
            input.setSelection(input.getCharCount());
            e.doit = false;
        } else if (e.keyCode == SWT.ARROW_DOWN) {
            if (historyIndex < history.size() - 1) {
                historyIndex++;
                input.setText(history.get(historyIndex));
            } else {
                historyIndex = history.size();
                input.setText("");
            }
            input.setSelection(input.getCharCount());
            e.doit = false;
        }
    }

    /** Ajoute une commande à l'historique (sans doublon consécutif) et réinitialise l'index. */
    private void addToHistory(String code) {
        if (history.isEmpty() || !history.get(history.size() - 1).equals(code)) {
            history.add(code);
        }
        historyIndex = history.size();
    }

    /** Ajuste la taille de police de la console (A+ / A-), en dérivant de la police courante. */
    private void zoom(int delta) {
        int newSize = Math.max(FONT_MIN, Math.min(FONT_MAX, fontSize + delta));
        if (newSize == fontSize) {
            return;
        }
        fontSize = newSize;
        applyFont();
    }

    /** (Re)crée la police de la console à la taille courante, en conservant la famille de la police actuelle. */
    private void applyFont() {
        Display display = output.getDisplay();
        FontData[] data = output.getFont().getFontData();
        for (FontData fd : data) {
            fd.setHeight(fontSize);
        }
        Font newFont = new Font(display, data);
        Font oldFont = consoleFont;
        // setFont AVANT de disposer l'ancienne : évite qu'un paint n'utilise une police disposée
        output.setFont(newFont);
        consoleFont = newFont;
        if (oldFont != null) {
            oldFont.dispose();
        }
        output.redraw();
    }

    /** Copie tout le contenu de la console dans le presse-papiers. */
    private void copyConsoleToClipboard() {
        Display display = output.getDisplay();
        org.eclipse.swt.dnd.Clipboard clipboard = new org.eclipse.swt.dnd.Clipboard(display);
        try {
            clipboard.setContents(
                    new Object[] { output.getText() },
                    new org.eclipse.swt.dnd.Transfer[] { org.eclipse.swt.dnd.TextTransfer.getInstance() });
        } finally {
            clipboard.dispose();
        }
    }

    /** Scroll automatique en fin de console. */
    private void scrollToEnd() {
        if (output != null && !output.isDisposed()) {
            output.setCaretOffset(output.getCharCount());
        }
    }

    /** Exécute une action sur le thread UI. */
    private void ui(Runnable r) {
        Display display = output != null && !output.isDisposed() ? output.getDisplay() : Display.getDefault();
        if (display == null || display.isDisposed()) {
            return;
        }
        if (display.getThread() == Thread.currentThread()) {
            r.run();
        } else {
            display.asyncExec(r);
        }
    }

    @Override
    public void setFocus() {
        if (input != null && !input.isDisposed()) {
            input.setFocus();
        }
    }

    @Override
    public void dispose() {
        engine.close();
        if (consoleFont != null) {
            consoleFont.dispose();
        }
        if (theme != null) {
            theme.dispose();
        }
        super.dispose();
    }
}
