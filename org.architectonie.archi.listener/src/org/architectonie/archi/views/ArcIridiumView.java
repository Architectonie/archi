package org.architectonie.archi.views;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadMXBean;

import org.artec.hexa.iridium.ArcIridiumManager;
import org.artec.hexa.iridium.ArcIridiumManager.IridiumMetricsSnapshot;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.PaintEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.GC;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.part.ViewPart;

/**
 * Vue « Iridium - Artec » (FEAT_045) — panneau de <b>monitoring dual</b> :
 *
 * <ul>
 *   <li><b>Colonne gauche — JVM</b> : threads (vivants/daemon/peak), mémoire
 *       (max/allouée/utilisée/libre) avec <b>barres graphiques</b> ;</li>
 *   <li><b>Colonne droite — Iridium</b> : pool de threads JUC (actifs/core/max/
 *       courant/largest), tâches (complétées JUC/custom, actives, échouées),
 *       temps d'exécution (total/moyen) avec <b>barres graphiques</b>.</li>
 * </ul>
 *
 * <p>Contrôles : Start/Stop Auto-Test, Refresh. Rafraîchissement périodique
 * (2 s) via {@code Display.timerExec}.</p>
 *
 * <p>Déclarée dans {@link ArtecViewDefinition#IRIDIUM}, accessible via
 * Managed Views - Artec (FEAT_037).</p>
 */
public class ArcIridiumView extends ViewPart implements IArtecViewPart {

    public static final String ID = "org.architectonie.archi.views.ArcIridiumView";

    private static final int REFRESH_INTERVAL_MS = 2000;

    // Couleurs pour les barres
    private Color colorJvm;
    private Color colorIridium;
    private Color colorWarning;
    private Color colorBg;
    private Color colorText;

    // Widgets — colonne JVM
    private BarCanvas barJvmThreads;
    private BarCanvas barJvmMemory;
    private Label labelJvmThreads;
    private Label labelJvmMemory;

    // Widgets — colonne Iridium
    private BarCanvas barIridiumPool;
    private BarCanvas barIridiumTasks;
    private BarCanvas barIridiumFailures;
    private Label labelIridiumPool;
    private Label labelIridiumTasks;
    private Label labelIridiumInfo;

    // Boutons
    private Button startAutoTestButton;
    private Button stopAutoTestButton;

    private boolean autoTestRunning = false;
    private boolean disposed = false;

    /**
     * Canvas personnalisé dessinant une barre de progression horizontale
     * avec label et valeur.
     */
    private class BarCanvas extends Canvas {
        private String label = "";
        private double ratio = 0.0; // 0.0 - 1.0
        private String valueText = "";
        private Color barColor;

        BarCanvas(Composite parent, Color barColor) {
            super(parent, SWT.NONE);
            this.barColor = barColor;
            setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            addPaintListener(this::onPaint);
        }

        void setData(String label, double ratio, String valueText) {
            this.label = label;
            this.ratio = Math.max(0.0, Math.min(1.0, ratio));
            this.valueText = valueText;
            redraw();
        }

        private void onPaint(PaintEvent e) {
            GC gc = e.gc;
            Rectangle bounds = getBounds();
            int w = bounds.width;
            int h = bounds.height;

            // Fond
            gc.setBackground(colorBg);
            gc.fillRectangle(0, 0, w, h);

            // Label à gauche
            gc.setForeground(colorText);
            gc.drawText(label, 4, 4, true);

            // Barre de progression
            int barX = 120;
            int barWidth = w - barX - 80;
            int barY = 6;
            int barHeight = h - 12;

            // Fond de la barre
            gc.setBackground(Display.getCurrent().getSystemColor(SWT.COLOR_WIDGET_LIGHT_SHADOW));
            gc.fillRectangle(barX, barY, barWidth, barHeight);

            // Barre de valeur
            int fillWidth = (int) (barWidth * ratio);
            gc.setBackground(barColor);
            gc.fillRectangle(barX, barY, fillWidth, barHeight);

            // Bordure
            gc.setForeground(Display.getCurrent().getSystemColor(SWT.COLOR_WIDGET_NORMAL_SHADOW));
            gc.drawRectangle(barX, barY, barWidth, barHeight);

            // Valeur à droite
            gc.setForeground(colorText);
            gc.drawText(valueText, barX + barWidth + 4, 4, true);
        }

        @Override
        public org.eclipse.swt.graphics.Point computeSize(int wHint, int hHint, boolean changed) {
            return new org.eclipse.swt.graphics.Point(wHint > 0 ? wHint : 400, 28);
        }
    }

    @Override
    public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));

        // Initialiser les couleurs
        Display display = parent.getDisplay();
        colorJvm = new Color(display, 70, 130, 180);      // Steel blue
        colorIridium = new Color(display, 60, 160, 90);   // Green
        colorWarning = new Color(display, 220, 80, 60);   // Red
        colorBg = display.getSystemColor(SWT.COLOR_WIDGET_BACKGROUND);
        colorText = display.getSystemColor(SWT.COLOR_WIDGET_FOREGROUND);

        parent.setLayout(new GridLayout(1, false));

        // _____ Titre _____
        Label titleLabel = new Label(parent, SWT.NONE);
        titleLabel.setText("Monitoring dual — JVM  |  Iridium (ArcIridiumManager)");
        titleLabel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // _____ Panel à 2 colonnes _____
        Composite twoColumns = new Composite(parent, SWT.NONE);
        twoColumns.setLayout(new GridLayout(2, true));
        twoColumns.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        // ===== Colonne gauche : JVM =====
        Composite jvmColumn = new Composite(twoColumns, SWT.BORDER);
        jvmColumn.setLayout(new GridLayout(1, false));
        jvmColumn.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Label jvmTitle = new Label(jvmColumn, SWT.NONE);
        jvmTitle.setText("═══ JVM ═══");
        jvmTitle.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        barJvmThreads = new BarCanvas(jvmColumn, colorJvm);
        labelJvmThreads = new Label(jvmColumn, SWT.NONE);
        labelJvmThreads.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        barJvmMemory = new BarCanvas(jvmColumn, colorJvm);
        labelJvmMemory = new Label(jvmColumn, SWT.NONE);
        labelJvmMemory.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // ===== Colonne droite : Iridium =====
        Composite iridiumColumn = new Composite(twoColumns, SWT.BORDER);
        iridiumColumn.setLayout(new GridLayout(1, false));
        iridiumColumn.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

        Label iridiumTitle = new Label(iridiumColumn, SWT.NONE);
        iridiumTitle.setText("═══ Iridium ═══");
        iridiumTitle.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        barIridiumPool = new BarCanvas(iridiumColumn, colorIridium);
        labelIridiumPool = new Label(iridiumColumn, SWT.NONE);
        labelIridiumPool.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        barIridiumTasks = new BarCanvas(iridiumColumn, colorIridium);
        labelIridiumTasks = new Label(iridiumColumn, SWT.NONE);
        labelIridiumTasks.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        barIridiumFailures = new BarCanvas(iridiumColumn, colorWarning);
        labelIridiumInfo = new Label(iridiumColumn, SWT.NONE);
        labelIridiumInfo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // _____ Boutons de contrôle _____
        Composite buttonBar = new Composite(parent, SWT.NONE);
        buttonBar.setLayout(new GridLayout(3, false));
        buttonBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        startAutoTestButton = new Button(buttonBar, SWT.PUSH);
        startAutoTestButton.setText("▶ Start Auto-Test");
        startAutoTestButton.addListener(SWT.Selection, e -> {
            ArcIridiumManager.getInstance().startAutoTest();
            autoTestRunning = true;
            updateButtons();
            refreshInfo();
        });

        stopAutoTestButton = new Button(buttonBar, SWT.PUSH);
        stopAutoTestButton.setText("⏹ Stop Auto-Test");
        stopAutoTestButton.addListener(SWT.Selection, e -> {
            ArcIridiumManager.getInstance().stopAutoTest();
            autoTestRunning = false;
            updateButtons();
            refreshInfo();
        });

        Button refreshButton = new Button(buttonBar, SWT.PUSH);
        refreshButton.setText("↻ Refresh");
        refreshButton.addListener(SWT.Selection, e -> refreshInfo());

        updateButtons();
        refreshInfo();
        scheduleRefresh();
    }

    private void scheduleRefresh() {
        if (disposed) {
            return;
        }
        Display.getDefault().timerExec(REFRESH_INTERVAL_MS, () -> {
            if (!disposed && !isDisposed()) {
                refreshInfo();
                scheduleRefresh();
            }
        });
    }

    private boolean isDisposed() {
        return barJvmThreads == null || barJvmThreads.isDisposed();
    }

    /** Rafraîchit toutes les métriques et barres. */
    private void refreshInfo() {
        if (isDisposed()) {
            return;
        }
        refreshJvmMetrics();
        refreshIridiumMetrics();
    }

    // _____ Colonne JVM _____

    private void refreshJvmMetrics() {
        ThreadMXBean threadBean = ManagementFactory.getThreadMXBean();
        Runtime rt = Runtime.getRuntime();

        // --- Threads ---
        int threadCount = threadBean.getThreadCount();
        int peakThreads = Math.max(1, threadBean.getPeakThreadCount());
        int daemonCount = threadBean.getDaemonThreadCount();
        double threadRatio = (double) threadCount / peakThreads;

        barJvmThreads.setData("Threads", threadRatio,
                threadCount + " / " + peakThreads);
        labelJvmThreads.setText("  Vivants: " + threadCount
                + "  |  Daemon: " + daemonCount
                + "  |  Peak: " + peakThreads
                + "  |  Total démarrés: " + threadBean.getTotalStartedThreadCount());

        // --- Mémoire ---
        long maxMem = rt.maxMemory() / (1024 * 1024);
        long totalMem = rt.totalMemory() / (1024 * 1024);
        long freeMem = rt.freeMemory() / (1024 * 1024);
        long usedMem = totalMem - freeMem;
        double memRatio = totalMem > 0 ? (double) usedMem / totalMem : 0.0;

        // Couleur d'alerte si > 90%
        Color memColor = memRatio > 0.9 ? colorWarning : colorJvm;
        barJvmMemory.barColor = memColor;
        barJvmMemory.setData("Mémoire", memRatio,
                usedMem + " / " + totalMem + " MB");
        labelJvmMemory.setText("  Max: " + maxMem + " MB"
                + "  |  Allouée: " + totalMem + " MB"
                + "  |  Utilisée: " + usedMem + " MB (" + (int)(memRatio * 100) + "%)"
                + "  |  Libre: " + freeMem + " MB");
    }

    // _____ Colonne Iridium _____

    private void refreshIridiumMetrics() {
        IridiumMetricsSnapshot snap;
        try {
            snap = ArcIridiumManager.getInstance().getMetricsSnapshot();
        } catch (Throwable t) {
            labelIridiumInfo.setText("  ERREUR: " + t.getClass().getSimpleName()
                    + " — " + t.getMessage());
            return;
        }

        // --- Pool de threads ---
        int active = Math.max(0, snap.activeThreads());
        int maxPool = Math.max(1, snap.maximumPoolSize());
        double poolRatio = (double) active / maxPool;

        barIridiumPool.setData("Pool actif", poolRatio,
                active + " / " + maxPool);
        labelIridiumPool.setText("  Core: " + snap.corePoolSize()
                + "  |  Max: " + snap.maximumPoolSize()
                + "  |  Courant: " + snap.currentPoolSize()
                + "  |  Plus grand: " + snap.largestPoolSize()
                + "  |  " + (snap.shutdown() ? "SHUTDOWN" : snap.terminated() ? "TERMINATED" : "RUNNING"));

        // --- Tâches ---
        long completedJUC = Math.max(0, snap.completedTasksJUC());
        long scheduledJUC = Math.max(1, snap.totalTasksScheduled());
        double taskRatio = (double) completedJUC / scheduledJUC;

        barIridiumTasks.setData("Tâches", taskRatio,
                completedJUC + " / " + scheduledJUC);
        labelIridiumTasks.setText("  Complétées JUC: " + completedJUC
                + "  |  Custom: " + snap.completedTasksCustom()
                + "  |  Actives: " + snap.activeTasksCustom()
                + "  |  Échouées: " + snap.failedTasksCustom());

        // --- Échecs / temps ---
        int failed = snap.failedTasksCustom();
        int totalCustom = Math.max(1, snap.completedTasksCustom() + failed);
        double failRatio = (double) failed / totalCustom;

        barIridiumFailures.barColor = failRatio > 0.1 ? colorWarning : colorIridium;
        barIridiumFailures.setData("Échecs", failRatio,
                failed + " / " + totalCustom);
        labelIridiumInfo.setText("  Temps total: " + snap.totalExecutionTimeMs() + " ms"
                + "  |  Moyen: " + String.format("%.2f", snap.averageExecutionTimeMs()) + " ms"
                + "  |  Mode: " + snap.executionMode()
                + "  |  Auto-test: " + (autoTestRunning ? "RUNNING" : "stopped")
                + "  |  Pool: " + snap.poolName());
    }

    private void updateButtons() {
        if (startAutoTestButton != null && !startAutoTestButton.isDisposed()) {
            startAutoTestButton.setEnabled(!autoTestRunning);
        }
        if (stopAutoTestButton != null && !stopAutoTestButton.isDisposed()) {
            stopAutoTestButton.setEnabled(autoTestRunning);
        }
    }

    @Override
    public void setFocus() {
        if (barJvmThreads != null && !barJvmThreads.isDisposed()) {
            barJvmThreads.setFocus();
        }
    }

    @Override
    public void dispose() {
        disposed = true;
        if (colorJvm != null && !colorJvm.isDisposed()) colorJvm.dispose();
        if (colorIridium != null && !colorIridium.isDisposed()) colorIridium.dispose();
        if (colorWarning != null && !colorWarning.isDisposed()) colorWarning.dispose();
        super.dispose();
    }
}
