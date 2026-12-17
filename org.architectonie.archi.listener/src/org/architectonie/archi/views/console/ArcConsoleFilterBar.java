package org.architectonie.archi.views.console;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.FocusAdapter;
import org.eclipse.swt.events.FocusEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;

/**
 * Concept « ArcConsole » — barre de filtre réutilisable, même ergonomie dans toutes les
 * vues console d'ArchiCoop (MCP - Artec, Logger - Artec, …) :
 *
 * <ul>
 *   <li>champ {@link StyledText} à fond jaune pâle, placeholder « how-to » peint en gris
 *       quand vide et sans focus (sans polluer {@code getText()}) ;</li>
 *   <li><b>Entrée = valider</b> (géré explicitement en KeyDown CR, fiable sur StyledText) ;</li>
 *   <li>bouton discret « × » (clean filtre) ; bouton « Filtrer » ;</li>
 *   <li><b>historique ↑/↓</b> des filtres saisis (borne 50, sans doublon) ;</li>
 *   <li>application du filtre avec <b>debounce inertiel 800 ms</b> (chaque changement
 *       invalide le timer précédent, groupe les changements rapides) ;</li>
 *   <li><b>liseré jaune visible UNIQUEMENT au focus</b> (frame neutre sinon).</li>
 * </ul>
 *
 * Le filtrage combiné (AND par termes) est délégué à {@link ArcConsoleFilter}.
 */
public class ArcConsoleFilterBar extends Composite {

    /** Callback invoqué quand le filtre doit être appliqué (après debounce). */
    public interface FilterListener {
        void onFilter(String filter);
    }

    private static final int HISTORY_MAX = 50;
    private static final int FILTER_DELAY_MS = 800;

    private final ArcConsolePalette palette;
    private final FilterListener listener;
    private final Composite frame;
    private final StyledText filterText;
    private final List<String> history = new ArrayList<>();
    private int historyIndex = -1;
    private int filterGeneration;
    private volatile String currentFilter = "";

    public ArcConsoleFilterBar(Composite parent, ArcConsolePalette palette, FilterListener listener,
                               String placeholder) {
        super(parent, SWT.NONE);
        this.palette = palette;
        this.listener = listener;
        setLayout(new GridLayout(1, false));
        setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // Frame = liseré (neutre par défaut, jaune soutenu au focus de la zone)
        frame = new Composite(this, SWT.NONE);
        GridLayout frameLayout = new GridLayout(1, false);
        frameLayout.marginWidth = 2;
        frameLayout.marginHeight = 2;
        frame.setLayout(frameLayout);
        frame.setBackground(palette.neutralBg);
        frame.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Composite bar = new Composite(frame, SWT.NONE);
        bar.setLayout(new GridLayout(3, false)); // [▼ options][champ 🔍 … ×][Filtrer]
        bar.setBackground(palette.yellowBg);
        bar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // ▼ à l'extrême gauche : menu d'options de recherche (comme le widget de recherche de la vue Models)
        Button optionsButton = new Button(bar, SWT.PUSH);
        optionsButton.setText("▼");
        optionsButton.setBackground(palette.yellowBg);
        optionsButton.setToolTipText("Options de recherche (#FEAT_034 : mêmes champs que la recherche de Models — nom, documentation, propriétés)");
        optionsButton.addListener(SWT.Selection, e -> {
            org.eclipse.swt.widgets.Menu menu = new org.eclipse.swt.widgets.Menu(optionsButton);
            org.eclipse.swt.widgets.MenuItem help = new org.eclipse.swt.widgets.MenuItem(menu, SWT.NONE);
            help.setText("Recherche : termes séparés par espaces (AND) — ↑/↓ = historique — Entrée = lancer");
            new org.eclipse.swt.widgets.MenuItem(menu, SWT.SEPARATOR);
            org.eclipse.swt.widgets.MenuItem clearHist = new org.eclipse.swt.widgets.MenuItem(menu, SWT.NONE);
            clearHist.setText("Vider l'historique");
            clearHist.addListener(SWT.Selection, ev -> { history.clear(); historyIndex = -1; });
            org.eclipse.swt.graphics.Rectangle b = optionsButton.getBounds();
            menu.setLocation(optionsButton.toDisplay(b.x, b.y + b.height));
            menu.setVisible(true);
        });

        // Champ de recherche avec loupe peinte à gauche et « × » à l'intérieur à droite
        Composite fieldComp = new Composite(bar, SWT.NONE);
        fieldComp.setLayout(new GridLayout(2, false));
        fieldComp.setBackground(palette.yellowBg);
        fieldComp.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        filterText = new StyledText(fieldComp, SWT.BORDER | SWT.SINGLE);
        filterText.setBackground(palette.yellowBg);
        filterText.setForeground(palette.inkFg);
        filterText.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        filterText.setLeftMargin(18); // espace pour la loupe peinte à l'intérieur
        filterText.setToolTipText(placeholder);
        attachPlaceholder(filterText, placeholder);
        attachSearchIcon(filterText);
        filterText.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                frame.setBackground(palette.yellowBorderFocus);
                filterText.redraw();
            }
            @Override public void focusLost(FocusEvent e) {
                frame.setBackground(palette.neutralBg);
                filterText.redraw();
            }
        });
        // Highlight orange des mots-clés AND reconnus (constante isolée, bornes de mot)
        filterText.addModifyListener(e -> highlightAndKeywords(filterText, palette.orangeFg, palette.blueFg));
        filterText.addListener(SWT.DefaultSelection, e -> validateAndApply());
        filterText.addListener(SWT.KeyDown, e -> {
            if (e.keyCode == SWT.ARROW_UP) { recallHistory(true); e.doit = false; }
            else if (e.keyCode == SWT.ARROW_DOWN) { recallHistory(false); e.doit = false; }
            else if (e.keyCode == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
                e.doit = false;
                validateAndApply();
            }
        });

        // « × » à l'intérieur du champ, à droite
        Button cleanButton = new Button(fieldComp, SWT.PUSH);
        cleanButton.setText("×");
        cleanButton.setBackground(palette.yellowBg);
        GridData cleanGd = new GridData(SWT.CENTER, SWT.CENTER, false, false);
        cleanGd.widthHint = 20;
        cleanButton.setLayoutData(cleanGd);
        cleanButton.setToolTipText("Effacer le filtre (clean filtre)");
        cleanButton.addListener(SWT.Selection, e -> {
            filterText.setText("");
            historyIndex = -1;
            validateAndApply();
        });

        Button filterButton = new Button(bar, SWT.PUSH);
        filterButton.setText("Filtrer");
        filterButton.setBackground(palette.yellowBg);
        filterButton.addListener(SWT.Selection, e -> validateAndApply());
    }

    /** @return le filtre actuellement appliqué */
    public String getFilter() {
        return currentFilter;
    }

    /** Abonne un listener sur chaque modification du texte saisi (report live vers une autre vue). */
    public void addTextModifyListener(org.eclipse.swt.events.ModifyListener l) {
        filterText.addModifyListener(l);
    }

    /**
     * Concept « ArcConsole » — recherche Ctrl+F : pré-remplit le filtre avec le contenu
     * du presse-papiers (s'il contient du texte), applique la recherche, puis donne le focus
     * au champ de filtre. Sans presse-papiers texte : simple focus sur le filtre.
     */
    public void focusAndSearchFromClipboard() {
        String clip = readClipboardText();
        if (clip != null && !clip.isBlank()) {
            filterText.setText(clip.trim());
            validateAndApply();
        }
        filterText.setFocus();
        filterText.setSelection(filterText.getText().length());
    }

    private static String readClipboardText() {
        try {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed()) {
                return null;
            }
            org.eclipse.swt.dnd.Clipboard cb = new org.eclipse.swt.dnd.Clipboard(display);
            try {
                Object o = cb.getContents(org.eclipse.swt.dnd.TextTransfer.getInstance());
                return o instanceof String s ? s : null;
            } finally {
                cb.dispose();
            }
        } catch (Throwable t) {
            return null;
        }
    }

    private void validateAndApply() {
        String f = filterText.getText().trim();
        addToHistory(f);
        historyIndex = -1;
        scheduleApply(f);
    }

    /** Debounce inertiel 800 ms : groupe les changements rapides, interruptible par génération. */
    private void scheduleApply(String filter) {
        final int gen = ++filterGeneration;
        Display display = Display.getDefault();
        if (display == null || display.isDisposed()) {
            return;
        }
        display.timerExec(FILTER_DELAY_MS, () -> {
            if (gen == filterGeneration && !isDisposed()) {
                currentFilter = filter;
                if (listener != null) {
                    listener.onFilter(filter);
                }
            }
        });
    }

    private void addToHistory(String value) {
        if (value == null || value.isBlank()) {
            return;
        }
        history.remove(value);
        history.add(value);
        while (history.size() > HISTORY_MAX) {
            history.remove(0);
        }
    }

    private void recallHistory(boolean up) {
        if (history.isEmpty()) {
            return;
        }
        if (up) {
            historyIndex = historyIndex < 0 ? history.size() - 1 : Math.max(0, historyIndex - 1);
        } else {
            if (historyIndex < 0) {
                return;
            }
            historyIndex++;
            if (historyIndex >= history.size()) {
                historyIndex = -1;
                filterText.setText("");
                return;
            }
        }
        filterText.setText(history.get(historyIndex));
        filterText.setSelection(filterText.getText().length());
    }

    /**
     * Highlight en orange (StyleRange) des mots-clés AND/OR/NOT/XOR isolés (constantes
     * {@link ArcConsoleFilter#AND_KEYWORD}/{@link ArcConsoleFilter#OR_KEYWORD}, bornes de mot,
     * casse ignorée) — JAMAIS en position 0 (début de ligne : non interprétés comme opérateurs).
     */
    private static void highlightAndKeywords(StyledText st, org.eclipse.swt.graphics.Color orange,
                                               org.eclipse.swt.graphics.Color blue) {
        String text = st.getText();
        java.util.List<org.eclipse.swt.custom.StyleRange> ranges = new java.util.ArrayList<>();
        // opérateurs (AND/OR/NOT/XOR) : orange, jamais en position 0
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile(FilterKeyword.highlightRegex())
                .matcher(text);
        while (m.find()) {
            if (m.start() == 0) {
                continue; // en tout début de ligne : pas un opérateur, pas de highlight
            }
            ranges.add(styleRange(m.start(), m.end() - m.start(), orange));
        }
        // interpolations ${...} : bleu
        java.util.regex.Matcher mi = java.util.regex.Pattern
                .compile(FilterKeyword.interpolationRegex())
                .matcher(text);
        while (mi.find()) {
            ranges.add(styleRange(mi.start(), mi.end() - mi.start(), blue));
        }
        st.setStyleRanges(ranges.toArray(new org.eclipse.swt.custom.StyleRange[0]));
    }

    private static org.eclipse.swt.custom.StyleRange styleRange(int start, int length,
                                                                 org.eclipse.swt.graphics.Color fg) {
        org.eclipse.swt.custom.StyleRange r = new org.eclipse.swt.custom.StyleRange();
        r.start = start;
        r.length = length;
        r.foreground = fg;
        r.fontStyle = SWT.BOLD;
        return r;
    }

    /** Loupe de recherche peinte à l'intérieur du champ, à gauche (comme le widget de Models). */
    private void attachSearchIcon(StyledText st) {
        st.addPaintListener(e -> {
            int lineH = e.gc.getFontMetrics().getHeight();
            int cy = Math.max(0, (st.getClientArea().height - lineH) / 2) + lineH / 2;
            int cx = 4 + 5; // centre du cercle
            e.gc.setForeground(palette.hintFg);
            e.gc.setLineWidth(2);
            e.gc.drawOval(cx - 5, cy - 5, 10, 10);          // cercle
            e.gc.drawLine(cx + 4, cy + 4, cx + 9, cy + 9);    // manche
        });
    }

    /** Placeholder « how-to » peint en gris quand le champ est vide et sans focus. */
    private void attachPlaceholder(StyledText st, String message) {
        st.addPaintListener(e -> {
            if (!st.getText().isEmpty() || st.isFocusControl()) {
                return;
            }
            e.gc.setForeground(palette.hintFg);
            int lineH = e.gc.getFontMetrics().getHeight();
            int y = Math.max(0, (st.getClientArea().height - lineH) / 2);
            e.gc.drawText(message, 4, y, true);
        });
    }
}
