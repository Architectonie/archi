package org.architectonie.archi.views;

import java.time.LocalTime;
import java.util.List;
import java.util.Map;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.architectonie.archi.mcp.ArcMcpServerLifecycle;
import org.artec.mcp.client.HttpMcpClient;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

/**
 * View RCP « Artec MCP » — FEAT_032 (toggle {@link ArcFeatureId#FEAT_032_MCP_ACP}).
 *
 * Fait l'état des <b>interactions et sollicitations</b> avec le serveur MCP embarqué
 * (démarré par {@link ArcMcpServerLifecycle}) : nom, port loopback, session en cours,
 * ensemble de modèles du registre (FEAT_033), auto-diagnostic {@code doctor} périodique.
 *
 * <b>Threading Iridium</b> : le polling du serveur tourne dans le pool
 * {@link ArcIridiumManager#getInstance()}{@code .getExecutorManager()} (jamais dans le thread UI) ;
 * les mises à jour de la vue passent par {@code Display.asyncExec}. À la fermeture de la vue
 * ({@link #dispose()}), le polling est arrêté (bonne commande de retrait).
 *
 * Si FEAT_032 est désactivée, la vue affiche un message et ne démarre rien.
 */
public class ArtecMcpView extends ViewPart {

    public static final String ID = "org.architectonie.archi.views.ArtecMcpView";

    /** Polling lent (60 s) quand le CPU est chargé ; rapide (10 s) quand du CPU est disponible. */
    private static final long POLL_PERIOD_MS = 60_000;
    private static final long POLL_FAST_MS = 10_000;
    /** Nombre d'entrées d'historique réaffichées à la réouverture de la vue (journal relu). */
    private static final int HISTORY_ON_REOPEN = 20;
    /** Seuil de charge CPU (0..1) sous lequel on passe en polling rapide. */
    private static final double CPU_FAST_THRESHOLD = 0.70;

    private StyledText log;
    private StyledText input;      // barre de commande interactive (comme JShell/Python) — StyledText = fond fiable
    private StyledText filterText; // filtre texte d'affichage des lignes — StyledText = fond fiable
    private Composite identitiesBar; // liste à checkbox des identités d'agents (filtre par nom)
    private final java.util.Map<String, Button> identityChecks =
            java.util.Collections.synchronizedMap(new java.util.LinkedHashMap<>());
    private final java.util.Map<String, Integer> lastCounts = new java.util.LinkedHashMap<>();
    private volatile boolean running;
    private Thread pollThread;
    private int lastInteractionCount = -1; // pour n'afficher que les sollicitations nouvelles
    private final java.util.List<String> allLines = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    private volatile String currentFilter = ""; // copie du filtre, mise à jour UNIQUEMENT côté thread UI
    private final java.util.Set<String> checkedIdentities = java.util.Collections.synchronizedSet(new java.util.LinkedHashSet<>());
    /**
     * Délai de filtre (« entretien ») : 800 ms après le DERNIER changement de filtre avant d'appliquer.
     * Interruptible : chaque nouveau changement invalide le timer en attente (compteur de génération),
     * mais reste inertiel — plusieurs changements rapides sont groupés en une seule application.
     */
    private static final int FILTER_DELAY_MS = 800;
    private int filterGeneration;
    private Button serverButton;
    private Label portLabel;
    private Label cpuLabel;
    private HttpMcpClient interactiveClient; // client de la barre de commande (marqué interne)

    /** Historiques (borne HISTORY_MAX) des commandes et filtres saisis — rappel par ↑/↓ dans le champ. */
    private static final int HISTORY_MAX = 50;
    private final java.util.List<String> commandHistory = new java.util.ArrayList<>();
    private final java.util.List<String> filterHistory = new java.util.ArrayList<>();
    private int commandHistoryIndex = -1; // -1 = saisie en cours (pas dans l'historique)
    private int filterHistoryIndex = -1;

    /** Fonds harmonisés : jaune pâle = filtre + clients, vert pâle = commandes. */
    private org.eclipse.swt.graphics.Color yellowBg;
    private org.eclipse.swt.graphics.Color greenBg;
    /** Liserés : invisibles par défaut (fond neutre), teinte soutenue UNIQUEMENT au focus de la zone. */
    private org.eclipse.swt.graphics.Color yellowBorderFocus;
    private org.eclipse.swt.graphics.Color greenBorderFocus;
    private org.eclipse.swt.graphics.Color neutralBg; // fond du parent (appartient au parent : jamais disposé ici)
    private Composite filterFrame; // frame autour de la barre de filtre (liseré jaune au focus)
    private Composite inputFrame;  // frame autour de la barre de commande (liseré vert au focus)
    private Composite rightFrame;  // frame autour du panneau clients (liseré jaune au focus d'une checkbox)
    private org.eclipse.swt.graphics.Color inkFg; // encre foncée (lisible sur les fonds clairs, même en thème sombre)
    private org.eclipse.swt.graphics.Color hintFg; // gris du placeholder (how-to) des champs vides

    /** Identité d'agent de la vue : {@code <nom-de-machine>-<user-courant>-archicoop-reentrant}. */
    private static String agentIdentity() {
        String host;
        try {
            host = java.net.InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            host = "unknown-host";
        }
        return host + "-" + System.getProperty("user.name", "unknown-user") + "-archicoop-reentrant";
    }

    @Override
    public void createPartControl(Composite parent) {
        // Deux colonnes : gauche = console + commandes, droite = filtre à checkbox des identités (combo-check)
        parent.setLayout(new GridLayout(2, false));
        yellowBg = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 255, 249, 196); // jaune pâle
        greenBg = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 224, 247, 229);  // vert pâle
        yellowBorderFocus = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 245, 127, 23); // jaune soutenu au focus
        greenBorderFocus = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 46, 125, 50);   // vert soutenu au focus
        inkFg = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 33, 33, 33);
        hintFg = new org.eclipse.swt.graphics.Color(parent.getDisplay(), 120, 120, 120); // placeholder
        neutralBg = parent.getBackground(); // liseré invisible par défaut (ne PAS disposer : appartient au parent)
        Composite left = new Composite(parent, SWT.NONE);
        left.setLayout(new GridLayout(1, false));
        left.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        // En-tête : titre + label de port + bouton discret d'autodiagnostic
        Composite header = new Composite(left, SWT.NONE);
        header.setLayout(new GridLayout(5, false));
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        Label title = new Label(header, SWT.NONE);
        title.setText("Artec MCP — serveur MCP (FEAT_032)");
        title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        portLabel = new Label(header, SWT.NONE);
        portLabel.setText("port : —");
        portLabel.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        cpuLabel = new Label(header, SWT.NONE);
        cpuLabel.setText("CPU : —");
        cpuLabel.setToolTipText("Charge CPU système — sous " + (int) (CPU_FAST_THRESHOLD * 100) + " % le polling passe à 10 s");
        cpuLabel.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, false, false));
        Button doctorButton = new Button(header, SWT.PUSH);
        doctorButton.setText("Doctor");
        doctorButton.setToolTipText("Autodiagnostic MCP (Iridium + HTTP loopback)");
        doctorButton.addListener(SWT.Selection, e -> runDoctor());
        Button cleanButton = new Button(header, SWT.PUSH);
        cleanButton.setText("Clean ½");
        cleanButton.setToolTipText("Clean 1/2 du journal des sollicitations (supprime la moitié la plus ancienne)");
        cleanButton.addListener(SWT.Selection, e -> runCleanHalf());
        // Bouton Start/Stop du serveur MCP (la fermeture de la vue n'éteint PAS le serveur)
        serverButton = new Button(header, SWT.PUSH);
        serverButton.setToolTipText("Démarrer/arrêter le serveur MCP (indépendant de la vue)");
        serverButton.addListener(SWT.Selection, e -> toggleServer());
        log = new StyledText(left, SWT.BORDER | SWT.MULTI | SWT.V_SCROLL | SWT.READ_ONLY);
        log.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        // police à chasse fixe indispensable pour les tableaux alignés (models, journal…)
        log.setFont(org.eclipse.jface.resource.JFaceResources.getTextFont());

        // Barre de filtre texte (+ bouton discret « × » clean filtre + historique ↑/↓)
        // Frame jaune (liseré) autour de la zone : le composite peint même en thème sombre natif
        filterFrame = new Composite(left, SWT.NONE);
        GridLayout filterFrameLayout = new GridLayout(1, false);
        filterFrameLayout.marginWidth = 2;
        filterFrameLayout.marginHeight = 2;
        filterFrame.setLayout(filterFrameLayout);
        filterFrame.setBackground(neutralBg); // liseré invisible tant que la barre n'a pas le focus
        filterFrame.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        Composite filterBar = new Composite(filterFrame, SWT.NONE);
        filterBar.setLayout(new GridLayout(3, false));
        filterBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        filterBar.setBackground(yellowBg);
        filterText = new StyledText(filterBar, SWT.BORDER | SWT.SINGLE); // rendu custom : fond fiable partout
        filterText.setBackground(yellowBg);
        filterText.setForeground(inkFg);
        filterText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        filterText.setToolTipText("Filtre: texte, 'externe', 'interne' (vide = tout) — ↑/↓ = historique");
        attachPlaceholder(filterText, "Filtre: texte, 'externe', 'interne' (vide = tout) — ↑/↓ = historique");
        filterText.addFocusListener(new org.eclipse.swt.events.FocusAdapter() {
            @Override public void focusGained(org.eclipse.swt.events.FocusEvent e) {
                filterFrame.setBackground(yellowBorderFocus); // liseré jaune visible uniquement au focus
                filterText.redraw(); // masque le placeholder dès le focus
            }
            @Override public void focusLost(org.eclipse.swt.events.FocusEvent e) {
                filterFrame.setBackground(neutralBg); // retour au neutre, indépendant de l'autre barre
                filterText.redraw(); // réaffiche le placeholder si le champ est vide
            }
        });
        filterText.addListener(SWT.DefaultSelection, e -> {
            addToHistory(filterHistory, filterText.getText().trim());
            filterHistoryIndex = -1;
            applyFilter();
        }); // Entrée = Filtrer
        filterText.addListener(SWT.KeyDown, e -> {
            if (e.keyCode == SWT.ARROW_UP) { recallHistory(filterText, filterHistory, true); e.doit = false; }
            else if (e.keyCode == SWT.ARROW_DOWN) { recallHistory(filterText, filterHistory, false); e.doit = false; }
            else if (e.keyCode == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
                // Entrée = Filtrer (explicite : DefaultSelection n'est pas fiable sur StyledText selon plateformes)
                e.doit = false;
                addToHistory(filterHistory, filterText.getText().trim());
                filterHistoryIndex = -1;
                applyFilter();
            }
        });
        Button cleanFilterButton = new Button(filterBar, SWT.PUSH);
        cleanFilterButton.setText("×");
        cleanFilterButton.setBackground(yellowBg);
        cleanFilterButton.setToolTipText("Effacer le filtre (clean filtre)");
        cleanFilterButton.addListener(SWT.Selection, e -> {
            filterText.setText("");
            filterHistoryIndex = -1;
            applyFilter();
        });
        Button filterButton = new Button(filterBar, SWT.PUSH);
        filterButton.setText("Filtrer");
        filterButton.setBackground(yellowBg);
        filterButton.addListener(SWT.Selection, e -> {
            addToHistory(filterHistory, filterText.getText().trim());
            filterHistoryIndex = -1;
            applyFilter();
        });

        // Barre de commande interactive (même type que les consoles JShell / Python)
        // (+ bouton discret « × » clean commande + historique ↑/↓) — frame verte (liseré)
        inputFrame = new Composite(left, SWT.NONE);
        GridLayout inputFrameLayout = new GridLayout(1, false);
        inputFrameLayout.marginWidth = 2;
        inputFrameLayout.marginHeight = 2;
        inputFrame.setLayout(inputFrameLayout);
        inputFrame.setBackground(neutralBg); // liseré invisible tant que la barre n'a pas le focus
        inputFrame.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        Composite inputBar = new Composite(inputFrame, SWT.NONE);
        inputBar.setLayout(new GridLayout(3, false));
        inputBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        inputBar.setBackground(greenBg);
        input = new StyledText(inputBar, SWT.BORDER | SWT.SINGLE); // rendu custom : fond fiable partout
        input.setBackground(greenBg);
        input.setForeground(inkFg);
        input.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        input.setToolTipText("commande MCP: doctor | tools | models | interactions | call <tool> — ↑/↓ = historique");
        attachPlaceholder(input, "commande MCP: doctor | tools | models | interactions | call <tool> — ↑/↓ = historique");
        input.addFocusListener(new org.eclipse.swt.events.FocusAdapter() {
            @Override public void focusGained(org.eclipse.swt.events.FocusEvent e) {
                inputFrame.setBackground(greenBorderFocus); // liseré vert visible uniquement au focus
                input.redraw(); // masque le placeholder dès le focus
            }
            @Override public void focusLost(org.eclipse.swt.events.FocusEvent e) {
                inputFrame.setBackground(neutralBg); // retour au neutre, indépendant de l'autre barre
                input.redraw(); // réaffiche le placeholder si le champ est vide
            }
        });
        input.addListener(SWT.DefaultSelection, e -> sendInput());
        input.addListener(SWT.KeyDown, e -> {
            if (e.keyCode == SWT.ARROW_UP) { recallCommandHistory(true); e.doit = false; }
            else if (e.keyCode == SWT.ARROW_DOWN) { recallCommandHistory(false); e.doit = false; }
            else if (e.keyCode == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
                // Entrée = Envoyer (explicite : DefaultSelection n'est pas fiable sur StyledText selon plateformes)
                e.doit = false;
                sendInput();
            }
        });
        Button cleanCommandButton = new Button(inputBar, SWT.PUSH);
        cleanCommandButton.setText("×");
        cleanCommandButton.setBackground(greenBg);
        cleanCommandButton.setToolTipText("Effacer la commande (clean commande)");
        cleanCommandButton.addListener(SWT.Selection, e -> {
            input.setText("");
            commandHistoryIndex = -1;
        });
        Button sendButton = new Button(inputBar, SWT.PUSH);
        sendButton.setText("Envoyer");
        sendButton.setBackground(greenBg);
        sendButton.addListener(SWT.Selection, e -> sendInput());

        // Panneau DROIT : combo-check des identités d'agents (filtre par nom, vertical)
        // widthHint explicite : évite que les libellés « nom ✉N » soient rognés par la mise en page
        rightFrame = new Composite(parent, SWT.NONE); // liseré jaune autour du panneau clients (au focus d'une checkbox)
        GridLayout rightFrameLayout = new GridLayout(1, false);
        rightFrameLayout.marginWidth = 2;
        rightFrameLayout.marginHeight = 2;
        rightFrame.setLayout(rightFrameLayout);
        rightFrame.setBackground(neutralBg); // liseré invisible par défaut
        GridData rightFrameGd = new GridData(SWT.FILL, SWT.TOP, false, true);
        rightFrameGd.widthHint = 304;
        rightFrame.setLayoutData(rightFrameGd);
        Composite right = new Composite(rightFrame, SWT.NONE);
        right.setLayout(new GridLayout(1, false));
        right.setBackground(yellowBg);
        GridData rightGd = new GridData(SWT.FILL, SWT.TOP, false, true);
        rightGd.widthHint = 300; // assez large pour « <host>-<user>-archicoop-reentrant  ✉NNN »
        right.setLayoutData(rightGd);
        Label idLabel = new Label(right, SWT.NONE);
        idLabel.setText("Identités des Clients :");
        idLabel.setBackground(yellowBg);
        idLabel.setLayoutData(new GridData(SWT.LEFT, SWT.CENTER, true, false));
        identitiesBar = new Composite(right, SWT.NONE);
        identitiesBar.setLayout(new GridLayout(1, false)); // vertical : une checkbox par ligne
        identitiesBar.setBackground(yellowBg);
        GridData barGd = new GridData(SWT.FILL, SWT.TOP, true, true);
        barGd.widthHint = 290;
        identitiesBar.setLayoutData(barGd);

        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_032_MCP_ACP)) {
            append("FEAT_032 désactivée : serveur MCP non démarré (toggle via ArcFeatures.setActive).");
            return;
        }
        ArcMcpServerLifecycle lifecycle = ArcMcpServerLifecycle.getInstance();
        try {
            lifecycle.start();
        } catch (Throwable t) {
            // robustesse RCP : même un NoClassDefFoundError (bundle manquant) ne casse pas la vue
            append("ERREUR démarrage serveur MCP: " + t);
            return;
        }
        int port = lifecycle.getPort();
        if (port < 0) {
            append("serveur MCP non démarré (FEAT_032 inactive ou échec au start) — bouton Start pour le lancer.");
            refreshServerButton();
            return;
        }
        // label de port + bouton start/stop + identité d'agent
        final int thePort = port;
        Display.getDefault().asyncExec(() -> {
            if (portLabel != null && !portLabel.isDisposed()) {
                portLabel.setText("port : 127.0.0.1:" + thePort);
            }
            refreshServerButton();
        });
        String agent = agentIdentity();
        append("serveur MCP démarré sur 127.0.0.1:" + port + " — agent: " + agent);
        append("registre modèles (FEAT_033) :");
        for (org.artec.archi.model.ArcArchiModelRegistry.ModelEntry e : lifecycle.getModelRegistry().getEntries().values()) {
            append("  - " + e); // modelId | name | ns | v | @update | @gen
        }
        interactiveClient = new HttpMcpClient("127.0.0.1", port);
        interactiveClient.setInternalClient(true);
        interactiveClient.setAgentName(agent); // identité journalisée de la vue
        String token = readPrivilegedToken();
        if (token != null && !token.isBlank()) {
            interactiveClient.setBearerToken(token);
        }
        // amorçage du combo-check : identité de la vue + sujet du compte privilégié (compteur 0)
        java.util.Map<String, Integer> seed = new java.util.LinkedHashMap<>();
        seed.put(agent, 0);
        seed.put(org.artec.mcp.adapter.out.security.McpSecurityConstants.PRIVILEGED_SUBJECT, 0);
        refreshIdentityCheckboxes(seed);
        startPolling(port, agent);
    }

    /** @return la charge CPU système [0..1], ou 1.0 si indisponible (reste en polling lent). */
    private static double cpuLoad() {
        try {
            java.lang.management.OperatingSystemMXBean os =
                    java.lang.management.ManagementFactory.getOperatingSystemMXBean();
            if (os instanceof com.sun.management.OperatingSystemMXBean sun) {
                double load = sun.getSystemCpuLoad();
                return load >= 0 ? load : 1.0;
            }
        } catch (Throwable ignored) {
        }
        return 1.0;
    }

    /** Met à jour le petit marqueur CPU dans l'en-tête (thread UI). */
    private void updateCpuLabel() {
        double load = cpuLoad();
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed()) {
            display.asyncExec(() -> {
                if (cpuLabel != null && !cpuLabel.isDisposed()) {
                    cpuLabel.setText("CPU : " + (int) (load * 100) + " %");
                }
            });
        }
    }

    /** Bouton Start/Stop : pilote le cycle de vie du serveur MCP (indépendant de la vue). */
    private void toggleServer() {
        ArcMcpServerLifecycle lifecycle = ArcMcpServerLifecycle.getInstance();
        if (lifecycle.getPort() >= 0) {
            lifecycle.stop(); // arrêt du serveur (la vue peut rester ouverte)
            append("serveur MCP arrêté.");
            running = false; // stoppe le polling
            if (pollThread != null) {
                pollThread.interrupt();
                pollThread = null;
            }
            interactiveClient = null;
        } else {
            lifecycle.start(); // démarrage (FEAT_032 doit être active)
            int port = lifecycle.getPort();
            append(port >= 0 ? "serveur MCP démarré sur 127.0.0.1:" + port : "démarrage impossible (FEAT_032 inactive ?).");
            if (port >= 0) {
                interactiveClient = new HttpMcpClient("127.0.0.1", port);
                interactiveClient.setInternalClient(true);
                interactiveClient.setAgentName(agentIdentity());
                String token = readPrivilegedToken();
                if (token != null && !token.isBlank()) {
                    interactiveClient.setBearerToken(token);
                }
                startPolling(port, agentIdentity());
            }
        }
        final int p = lifecycle.getPort();
        Display.getDefault().asyncExec(() -> {
            if (portLabel != null && !portLabel.isDisposed()) {
                portLabel.setText(p >= 0 ? "port : 127.0.0.1:" + p : "port : —");
            }
            refreshServerButton();
        });
    }

    /** Met à jour le libellé du bouton Start/Stop selon l'état du serveur. */
    private void refreshServerButton() {
        if (serverButton == null || serverButton.isDisposed()) {
            return;
        }
        boolean up = ArcMcpServerLifecycle.getInstance().getPort() >= 0;
        serverButton.setText(up ? "■ Stop serveur" : "▶ Start serveur");
    }

    /** Bouton « Clean ½ » : appelle le tool interactions_clean via Iridium + HTTP, puis re-baseline le journal. */
    private void runCleanHalf() {
        if (interactiveClient == null) {
            append("clean ½: serveur non démarré.");
            return;
        }
        String token = readPrivilegedToken();
        if (token != null && !token.isBlank()) {
            interactiveClient.setBearerToken(token);
        }
        append(">>> clean ½");
        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
            try {
                Map<String, Object> res = interactiveClient.callTool("interactions_clean", Map.of());
                String text = String.valueOf(((List<?>) res.get("content")).get(0));
                append("clean ½ -> " + text);
                lastInteractionCount = -1; // re-baseline : le prochain poll réinitialise sans tout réafficher
            } catch (Exception e) {
                append("clean ½ -> ERREUR " + e.getMessage());
            }
        });
    }

    /** Autodiagnostic manuel (bouton discret) : doctor via Iridium + HTTP loopback. */
    private void runDoctor() {
        if (interactiveClient == null) {
            append("doctor: serveur non démarré.");
            return;
        }
        String token = readPrivilegedToken(); // relu à chaque fois : injection dynamique du keyring
        if (token != null && !token.isBlank()) {
            interactiveClient.setBearerToken(token);
        }
        append(">>> doctor (manuel)");
        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
            try {
                append("doctor: " + interactiveClient.doctor());
            } catch (Exception e) {
                append("doctor -> ERREUR " + e.getMessage());
            }
        });
    }

    /**
     * Placeholder « how-to » d'un StyledText (équivalent de {@code Text.setMessage}, que StyledText n'a pas) :
     * peint en gris dans le champ tant qu'il est vide ET sans focus — sans jamais polluer {@code getText()}.
     */
    private void attachPlaceholder(StyledText st, String message) {
        st.addPaintListener(e -> {
            if (!st.getText().isEmpty() || st.isFocusControl()) {
                return;
            }
            e.gc.setForeground(hintFg);
            int lineH = e.gc.getFontMetrics().getHeight();
            int y = Math.max(0, (st.getClientArea().height - lineH) / 2);
            e.gc.drawText(message, 4, y, true);
        });
    }

    /** Ajoute une valeur à l'historique (borne HISTORY_MAX, sans doublon, la plus récente en dernier). */
    private static void addToHistory(java.util.List<String> hist, String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        hist.remove(value);
        hist.add(value);
        while (hist.size() > HISTORY_MAX) {
            hist.remove(0);
        }
    }

    /** Rappel d'une entrée d'historique dans le champ de filtre (↑ = plus récente, ↓ = plus ancienne). */
    private void recallHistory(StyledText field, java.util.List<String> hist, boolean up) {
        if (hist.isEmpty()) {
            return;
        }
        if (up) {
            filterHistoryIndex = filterHistoryIndex < 0 ? hist.size() - 1 : Math.max(0, filterHistoryIndex - 1);
        } else {
            if (filterHistoryIndex < 0) {
                return;
            }
            filterHistoryIndex++;
            if (filterHistoryIndex >= hist.size()) { // retour à une saisie vide
                filterHistoryIndex = -1;
                field.setText("");
                return;
            }
        }
        field.setText(hist.get(filterHistoryIndex));
        field.setSelection(field.getText().length());
    }

    /** Rappel d'une commande précédente dans la barre de commande (↑/↓), comme un shell. */
    private void recallCommandHistory(boolean up) {
        if (commandHistory.isEmpty()) {
            return;
        }
        if (up) {
            commandHistoryIndex = commandHistoryIndex < 0 ? commandHistory.size() - 1
                    : Math.max(0, commandHistoryIndex - 1);
        } else {
            if (commandHistoryIndex < 0) {
                return;
            }
            commandHistoryIndex++;
            if (commandHistoryIndex >= commandHistory.size()) {
                commandHistoryIndex = -1;
                input.setText("");
                return;
            }
        }
        input.setText(commandHistory.get(commandHistoryIndex));
        input.setSelection(input.getText().length());
    }

    /** Envoie la commande saisie (interactif, comme les consoles JShell/Python) via Iridium. */
    private void sendInput() {
        String cmd = input.getText().trim();
        if (cmd.isEmpty() || interactiveClient == null) {
            return;
        }
        addToHistory(commandHistory, cmd);
        commandHistoryIndex = -1;
        input.setText("");
        // token relu à chaque envoi (injection dynamique du keyring) — évite le 401 « Bearer requis »
        String token = readPrivilegedToken();
        if (token != null && !token.isBlank()) {
            interactiveClient.setBearerToken(token);
        }
        append(">>> " + cmd);
        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
            try {
                String out = executeCommand(cmd);
                append(out);
            } catch (Exception e) {
                append("ERREUR: " + e.getMessage());
            }
        });
    }

    /**
     * Rendu tabulaire « beau » de l'ensemble des modèles depuis le registre (FEAT_033) :
     * colonnes name | id | ns | version | @update | @gen.
     */
    private String renderModelsTable() {
        java.util.Collection<org.artec.archi.model.ArcArchiModelRegistry.ModelEntry> entries =
                ArcMcpServerLifecycle.getInstance().getModelRegistry().getEntries().values();
        StringBuilder sb = new StringBuilder();
        sb.append(String.format("%-32s | %-36s | %-6s | %-5s | %-20s | %s%n",
                "NOM", "ID", "NS", "VER", "@UPDATE", "@GEN"));
        sb.append("-".repeat(32)).append("-+-").append("-".repeat(36)).append("-+-")
          .append("-".repeat(6)).append("-+-").append("-".repeat(5)).append("-+-")
          .append("-".repeat(20)).append("-+-").append("-".repeat(6)).append("\n"); // PAS de "%n" littéral ici
        if (entries.isEmpty()) {
            sb.append("(registre vide — aucun modèle ouvert)\n");
        }
        for (org.artec.archi.model.ArcArchiModelRegistry.ModelEntry e : entries) {
            sb.append(String.format("%-32s | %-36s | %-6s | %-5s | %-20s | %s%n",
                    trunc(e.name(), 32), trunc(e.modelId(), 36), trunc(str(e.namespace()), 6),
                    trunc(str(e.version()), 5), trunc(str(e.update()), 20), str(e.gen())));
        }
        return sb.toString().stripTrailing();
    }

    private static String str(String s) {
        return s == null ? "—" : s;
    }

    private static String trunc(String s, int max) {
        if (s == null) {
            return "—";
        }
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }

    /** Exécute une commande MCP simple contre le serveur loopback. */
    private String executeCommand(String cmd) {
        String[] parts = cmd.split("\\s+");
        return switch (parts[0]) {
            case "doctor" -> "doctor: " + interactiveClient.doctor();
            case "tools" -> "tools: " + interactiveClient.listTools().stream()
                    .map(t -> String.valueOf(t.get("name"))).toList();
            case "models" -> renderModelsTable();
            case "interactions" -> "interactions: " + interactiveClient.callTool("interactions", Map.of());
            case "call" -> parts.length > 1
                    ? "call " + parts[1] + " -> " + interactiveClient.callTool(parts[1], Map.of())
                    : "usage: call <tool>";
            default -> "commande inconnue: " + parts[0] + " (doctor|tools|models|interactions|call <tool>)";
        };
    }

    /**
     * Ajoute/met à jour une checkbox par identité de client, avec son compteur de sollicitations
     * (ex. {@code test-vince-cli  ✉3}) — thread UI uniquement.
     */
    private void refreshIdentityCheckboxes(java.util.Map<String, Integer> identitiesWithCounts) {
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) {
            return;
        }
        display.asyncExec(() -> {
            if (identitiesBar == null || identitiesBar.isDisposed()) {
                return;
            }
            for (java.util.Map.Entry<String, Integer> en : identitiesWithCounts.entrySet()) {
                String name = en.getKey();
                Integer count = en.getValue();
                Button check = identityChecks.get(name);
                if (check != null && count.equals(lastCounts.get(name))) {
                    continue; // compteur inchangé : on ne re-rend rien (si on a le temps, on économise)
                }
                lastCounts.put(name, count);
                // libellé tronqué si très long (nom complet en tooltip) : le compteur ✉N ne doit jamais être rogné
                String label = trunc(name, 34) + "  ✉" + count; // joli : compteur après le nom
                if (check == null) {
                    check = new Button(identitiesBar, SWT.CHECK);
                    check.setSelection(true);
                    check.setBackground(yellowBg); // harmonisation : panneau clients en jaune pâle
                    check.setToolTipText(name); // identité complète
                    check.addFocusListener(new org.eclipse.swt.events.FocusAdapter() {
                        @Override public void focusGained(org.eclipse.swt.events.FocusEvent e) {
                            if (rightFrame != null && !rightFrame.isDisposed()) {
                                rightFrame.setBackground(yellowBorderFocus); // liseré jaune au focus
                            }
                        }
                        @Override public void focusLost(org.eclipse.swt.events.FocusEvent e) {
                            if (rightFrame != null && !rightFrame.isDisposed()) {
                                rightFrame.setBackground(neutralBg);
                            }
                        }
                    });
                    checkedIdentities.add(name);
                    identityChecks.put(name, check);
                    final Button c = check;
                    check.addListener(SWT.Selection, e -> {
                        if (c.getSelection()) {
                            checkedIdentities.add(name);
                        } else {
                            checkedIdentities.remove(name);
                        }
                        scheduleFilter(); // délai de filtre avant application réelle
                    });
                }
                check.setText(label);
            }
            identitiesBar.layout();
        });
    }

    /**
     * Délai de filtre inertiel et interruptible : chaque changement de filtre bump la génération et
     * programme applyFilter() dans {@link #FILTER_DELAY_MS} ; un changement suivant invalide le timer
     * précédent (seule la dernière génération s'applique) — on groupe ainsi plusieurs changements
     * rapides en un seul re-rendu, appliqué 800 ms après le dernier changement.
     */
    private void scheduleFilter() {
        final int gen = ++filterGeneration; // thread UI (listeners SWT)
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) {
            return;
        }
        display.timerExec(FILTER_DELAY_MS, () -> {
            if (gen == filterGeneration) { // pas de changement de filtre depuis : on applique
                applyFilter();
            }
        });
    }

    /**
     * @return true si la ligne passe le filtre — lisible depuis n'importe quel thread.
     * Filtre STRICT par identités : si le panneau contient des identités, une ligne de sollicitation
     * ne passe que si SON identité [agent] est cochée ; aucune cochée = sollicitations masquées.
     * Les lignes sans identité (doctor, tableaux, commandes) passent toujours (sauf filtre texte).
     */
    private boolean passesFilter(String line) {
        String f = currentFilter;
        if (!f.isEmpty() && !line.toLowerCase().contains(f)) {
            return false;
        }
        if (!identityChecks.isEmpty() && line.contains("sollicitation") && line.contains("[")) {
            for (String id : checkedIdentities) {
                if (line.contains("[" + id + "]")) {
                    return true;
                }
            }
            return false; // panneau non vide mais aucune identité cochée -> on masque les sollicitations
        }
        return true;
    }

    /** Applique le filtre saisi (vide = tout afficher) en ré-affichant le buffer de lignes. */
    private void applyFilter() {
        String f = filterText.getText().trim().toLowerCase();
        currentFilter = f; // lu ensuite par append() depuis les threads worker : volatile, jamais de widget ici
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) {
            return;
        }
        display.asyncExec(() -> {
            if (log == null || log.isDisposed()) {
                return;
            }
            StringBuilder sb = new StringBuilder();
            synchronized (allLines) {
                for (String line : allLines) {
                    if (passesFilter(line)) {
                        sb.append(line).append('\n');
                    }
                }
            }
            log.setText(sb.toString());
        });
    }

    /**
     * Polling périodique (60 s) du serveur via Iridium (hors thread UI).
     * Le bearer token est <b>relu au keyring à chaque itération</b> : si le token
     * (architectonie/mcp#privilegedToken) est injecté dynamiquement plus tard, le doctor repart
     * sans redémarrer la vue. Tant qu'il est absent, on logue une seule fois (changement d'état).
     */
    private void startPolling(int port, String agent) {
        running = true;
        pollThread = new Thread(() -> {
            HttpMcpClient client = new HttpMcpClient("127.0.0.1", port);
            client.setInternalClient(true); // la vue se marque interne : ses sollicitations sont filtrées « interne »
            client.setAgentName(agent); // identité journalisée (machine-user-archicoop-reentrant)
            boolean tokenPresent = false;
            while (running) {
                try {
                    // contrat keyring partagé (McpSecurityConstants), relu à chaque itération
                    String token = readPrivilegedToken();
                    if (token == null || token.isBlank()) {
                        if (tokenPresent) {
                            append("token keyring perdu (architectonie/mcp#privilegedToken) — doctor en attente.");
                        }
                        tokenPresent = false;
                    } else {
                        if (!tokenPresent) {
                            append("token keyring présent — doctor actif (polling 60s).");
                        }
                        tokenPresent = true;
                        client.setBearerToken(token);
                        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
                            try {
                                Map<String, Object> report = client.doctor();
                                Object status = report.get("status");
                                if (!"OK".equals(status)) {
                                    append("sollicitation doctor -> " + status + " " + report.get("checks"));
                                } else {
                                    append("sollicitation doctor -> OK");
                                }
                                // un seul fetch du journal par cycle de 60 s : affichage des nouvelles lignes
                                // + rafraîchissement des compteurs d'identités (cadence 1/min, pas par événement)
                                List<?> items = fetchInteractions(client);
                                if (items != null) {
                                    showNewInteractions(items);
                                    refreshIdentityCounts(items);
                                }
                            } catch (Exception e) {
                                append("sollicitation doctor -> ERREUR " + e.getMessage());
                            }
                        });
                    }
                    // délai adaptatif : si du CPU est disponible, on poll plus souvent (10 s)
                    long delay = cpuLoad() < CPU_FAST_THRESHOLD ? POLL_FAST_MS : POLL_PERIOD_MS;
                    updateCpuLabel();
                    Thread.sleep(delay);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }
        }, "artec-mcp-view-poller");
        pollThread.setDaemon(true);
        pollThread.start();
    }

    /** @return le journal des interactions (liste de maps), ou null si illisible */
    private List<?> fetchInteractions(HttpMcpClient client) {
        try {
            Map<String, Object> res = client.callTool("interactions", Map.of());
            String text = String.valueOf(((List<?>) res.get("content")).get(0));
            String json = text.substring(text.indexOf('['), text.lastIndexOf(']') + 1);
            return new com.fasterxml.jackson.databind.ObjectMapper().readValue(json, List.class);
        } catch (Exception e) {
            append("journal interactions illisible: " + e.getMessage());
            return null;
        }
    }

    /**
     * Affiche dans la console les sollicitations reçues, uniquement les NOUVELLES depuis le dernier poll.
     * Ne touche PAS aux compteurs d'identités (rafraîchis séparément, toutes les minutes).
     */
    private void showNewInteractions(List<?> items) {
        if (lastInteractionCount < 0) {
            // réouverture de la vue : on réaffiche l'historique récent (journal relu, persisté côté serveur)
            int from = Math.max(0, items.size() - HISTORY_ON_REOPEN);
            for (int i = from; i < items.size(); i++) {
                appendInteractionLine((Map<?, ?>) items.get(i));
            }
            if (from > 0) {
                append("… (" + from + " entrées plus anciennes dans le journal)");
            }
            lastInteractionCount = items.size();
            return;
        }
        int fresh = items.size() - lastInteractionCount;
        if (fresh > 0) {
            for (int i = 0; i < fresh; i++) {
                appendInteractionLine((Map<?, ?>) items.get(i));
            }
        }
        lastInteractionCount = items.size();
    }

    /** Formate et ajoute une ligne de sollicitation (interne/externe + identité). */
    private void appendInteractionLine(Map<?, ?> it) {
        String kind = "INTERNAL".equals(String.valueOf(it.get("source")))
                ? "sollicitation interne" : "sollicitation externe";
        append(kind + " [" + it.get("principal") + "]: " + it.get("at") + " " + it.get("method")
                + " " + it.get("detail") + " -> " + it.get("outcome"));
    }

    /**
     * Rafraîchit les compteurs de sollicitations par client (cadence : une fois par cycle de poll, ~60 s,
     * jamais à chaque événement) — met à jour le libellé des checkbox « nom ✉N ».
     */
    private void refreshIdentityCounts(List<?> items) {
        java.util.Map<String, Integer> counts = new java.util.LinkedHashMap<>();
        for (Object o : items) {
            Map<?, ?> it = (Map<?, ?>) o;
            Object principal = it.get("principal");
            if (principal != null && !"null".equals(String.valueOf(principal))) {
                counts.merge(String.valueOf(principal), 1, Integer::sum);
            }
        }
        // trace de vérité : toute identité du journal (interne OU externe) doit apparaître
        // dans le combo-check — on logue les découvertes pour rendre le comportement visible
        for (String name : counts.keySet()) {
            if (!identityChecks.containsKey(name)) {
                append("nouvelle identité client détectée dans le journal : " + name
                        + " (" + counts.get(name) + " sollicitations)");
            }
        }
        refreshIdentityCheckboxes(counts);
    }

    /**
     * Lit le bearer token du compte privilégié : SecurePreferences d'abord, puis fallback keyring OS
     * (secret-tool, même entrée {@code architectonie/mcp#privilegedToken}) — résout le 401 de la vue
     * quand seul le keyring OS est renseigné.
     */
    private static String readPrivilegedToken() {
        try {
            String t = org.eclipse.equinox.security.storage.SecurePreferencesFactory.getDefault()
                    .node(org.artec.mcp.adapter.out.security.McpSecurityConstants.KEYRING_NODE)
                    .get(org.artec.mcp.adapter.out.security.McpSecurityConstants.KEYRING_KEY_PRIVILEGED_TOKEN, null);
            if (t != null && !t.isBlank()) {
                return t;
            }
        } catch (Throwable ignored) {
        }
        return org.artec.mcp.adapter.out.security.OsKeyringTokenReader.readToken();
    }

    private void append(String line) {
        String stamped = LocalTime.now().withNano(0) + "  " + line;
        allLines.add(stamped);
        // JAMAIS de lecture de widget SWT ici (append tourne aussi sur les threads Iridium) :
        // on utilise la copie volatile du filtre + la liste cochée, posées côté thread UI.
        if (!passesFilter(stamped)) {
            return; // filtré
        }
        Display display = Display.getDefault();
        if (display != null && !display.isDisposed()) {
            display.asyncExec(() -> {
                if (log != null && !log.isDisposed()) {
                    log.append(stamped + "\n");
                }
            });
        }
    }

    /** Bonne commande de retrait : arrêt du polling à la fermeture de la vue. */
    @Override
    public void dispose() {
        // Fermer la vue n'éteint PAS le serveur MCP : on ne stoppe que le polling local.
        // Le serveur relève du cycle de vie du plugin (ArcMcpServerLifecycle) et n'est arrêté
        // que via le bouton Start/Stop ou l'arrêt du plugin.
        running = false;
        if (pollThread != null) {
            pollThread.interrupt();
            pollThread = null;
        }
        for (org.eclipse.swt.graphics.Color c : new org.eclipse.swt.graphics.Color[] {
                yellowBg, greenBg, yellowBorderFocus, greenBorderFocus, inkFg, hintFg }) {
            if (c != null && !c.isDisposed()) {
                c.dispose();
            }
        }
        // neutralBg appartient au parent : jamais disposé ici
        super.dispose();
    }

    @Override
    public void setFocus() {
        if (input != null && !input.isDisposed()) {
            input.setFocus(); // vue interactive : le focus va à la barre de commande
        } else if (log != null) {
            log.setFocus();
        }
    }
}
