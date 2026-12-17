package org.architectonie.archi.proprio;

import org.architectonie.archi.listener.ui.MyIArchiImages;

import org.artec.activators.ArcPluginLogger;

import java.util.ArrayList;
import java.util.List;

import org.eclipse.jface.viewers.ISelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

import com.archimatetool.model.IProperty;

import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;

/**
 * FEAT_024 — Customisation PROGRAMMATIQUE de l'onglet Properties de la vue « (@@) Properties » :
 *
 * <ul>
 *   <li><b>Barre de filtre « ArcConsole »</b> en HAUT du sous-onglet Properties (déplacée dans le
 *       tab, plus au niveau de la vue) ;</li>
 *   <li><b>Un second groupe de boutons SOUS le premier</b> (toolbar standard Archi), qui accueillera
 *       le bouton Emit et tous les futurs boutons custom ;</li>
 *   <li><b>Une zone de résultats EN BAS</b> du sous-onglet (résolutions de propriétés, etc.).</li>
 * </ul>
 *
 * Le panneau Properties par défaut d'Archi reste intact (mêmes sections, contributorId partagé).
 */
public final class ArcPropertiesEmitGraft {

    public static final String EMIT_TOOLTIP = "Emit : copier la valeur de la propriété sélectionnée dans le presse-papiers";
    private static final String CUSTOMIZED = "arcPropertiesTabCustomized";
    private static final String RESULTS_ZONE = "arcResultsZone";

    private ArcPropertiesEmitGraft() {
    }

    /**
     * Customise le composite de la section Properties (une fois) : filtre en haut, groupe Emit
     * sous la toolbar standard, zone de résultats en bas.
     *
     * @param sectionComposite composite racine de la section (parent de la table et de la toolbar)
     */
    public static void customizeSectionComposite(Composite sectionComposite, ArcConsolePalette palette,
                                                 java.util.function.Consumer<String> filterCallback) {
        if (sectionComposite == null || sectionComposite.isDisposed()) {
            return;
        }
        // --- barre de filtre ArcConsole en haut du sous-onglet ---
        if (sectionComposite.getData(CUSTOMIZED) == null) {
            sectionComposite.setData(CUSTOMIZED, Boolean.TRUE);
            ArcConsoleFilterBar bar = new ArcConsoleFilterBar(sectionComposite, palette,
                    (ArcConsoleFilterBar.FilterListener) f -> filterCallback.accept(f),
                    "Filtrer les propriétés : termes séparés par espaces (AND) — ↑/↓ = historique — #FEAT_024");
            org.eclipse.swt.layout.GridData barGd = new org.eclipse.swt.layout.GridData(SWT.FILL, SWT.TOP, true, false);
            barGd.horizontalSpan = 2; // filtre sur toute la largeur, en haut
            bar.setLayoutData(barGd);
            bar.moveAbove(null); // tout en haut du sous-onglet
            ArcPluginLogger.logToView("#FEAT_024 onglet Properties customisé (filtre en haut)");
        }

        // --- second groupe de boutons SOUS la toolbar standard ---
        ToolBar standard = firstToolBar(sectionComposite);
        if (standard != null && !hasEmitGroup(sectionComposite)) {
            ToolBar group = new ToolBar(sectionComposite, SWT.FLAT | SWT.HORIZONTAL);
            group.setData(CUSTOMIZED, Boolean.TRUE);
            group.setLayoutData(new org.eclipse.swt.layout.GridData(SWT.FILL, SWT.TOP, true, false));
            group.moveBelow(standard); // sous le premier groupe
            ToolItem emit = new ToolItem(group, SWT.PUSH);
            emit.setText("");
            emit.setToolTipText(EMIT_TOOLTIP);
            try {
                emit.setImage(MyIArchiImages.ImageFactory
                        .getImageDescriptor(MyIArchiImages.ARROW_FORWARD).createImage());
            } catch (Throwable ignored) {
            }
            emit.addSelectionListener(org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter(e -> emitSelection(sectionComposite)));
            ArcPluginLogger.logToView("#FEAT_024 Emit: second groupe de boutons créé sous la toolbar standard");
        }

        // --- zone de résultats en bas du sous-onglet ---
        if (sectionComposite.getData(RESULTS_ZONE) == null) {
            StyledText results = new StyledText(sectionComposite, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY | SWT.V_SCROLL);
            results.setData(RESULTS_ZONE, Boolean.TRUE);
            org.eclipse.swt.layout.GridData rgd = new org.eclipse.swt.layout.GridData(SWT.FILL, SWT.BOTTOM, true, false);
            rgd.horizontalSpan = 2; // résultats sur toute la largeur, en bas
            rgd.heightHint = 90; // hauteur minimale visible pour le panel de commandes / statut
            results.setLayoutData(rgd);
            results.setText("#FEAT_024 — panel de commandes & statut de résolution (calcul de variables)…\n");
            results.moveBelow(null); // tout en bas
            sectionComposite.setData(RESULTS_ZONE, Boolean.TRUE);
        }

        // Layout 2 colonnes reproduisant Archi : table à GAUCHE, toolbars à DROITE
        // r1: [filtre span 2]  r2: [table | toolbar standard]  r3: [vide | groupe Emit]  r4: [résultats span 2]
        sectionComposite.setLayout(new org.eclipse.swt.layout.GridLayout(2, false));
        Composite tableComp = firstTableComposite(sectionComposite);
        ToolBar std = firstToolBar(sectionComposite);
        if (tableComp != null && std != null) {
            tableComp.setLayoutData(new org.eclipse.swt.layout.GridData(SWT.FILL, SWT.FILL, true, true)); // table à gauche
            tableComp.moveBelow(sectionComposite.getChildren()[0] instanceof Control first ? first : null); // sous le filtre
            std.moveBelow(tableComp); // toolbar standard en colonne droite
            // filler colonne gauche + groupe Emit en colonne droite
            org.eclipse.swt.widgets.Label filler = new org.eclipse.swt.widgets.Label(sectionComposite, SWT.NONE);
            filler.setLayoutData(new org.eclipse.swt.layout.GridData(SWT.FILL, SWT.TOP, true, false));
            filler.moveBelow(std);
            Control[] kids = sectionComposite.getChildren();
            for (Control k : kids) {
                if (k instanceof ToolBar tb && tb != std && tb.getData(CUSTOMIZED) != null) {
                    tb.moveBelow(filler); // groupe Emit sous la toolbar standard, à droite
                }
            }
        }
        if (sectionComposite.getLayout() != null) {
            sectionComposite.layout();
        }
        int emitCount = 0;
        for (Control c : sectionComposite.getChildren()) {
            if (c instanceof ToolBar tb) {
                for (ToolItem it : tb.getItems()) {
                    if (EMIT_TOOLTIP.equals(it.getToolTipText())) {
                        emitCount++;
                    }
                }
            }
        }
        ArcPluginLogger.logToView("#FEAT_024 graft FINI: enfants=" + sectionComposite.getChildren().length + " emitCount=" + emitCount);
    }

    private static Composite firstTableComposite(Composite root) {
        for (Control c : root.getChildren()) {
            if (c instanceof Table t) {
                return t.getParent() instanceof Composite comp ? comp : null;
            }
            if (c instanceof Composite comp) {
                Composite r = firstTableComposite(comp);
                if (r != null) {
                    return r;
                }
            }
        }
        return null;
    }

    /** Émet dans le presse-papiers la valeur de la propriété sélectionnée dans la table visible. */
    public static void emitSelection(Composite root) {
        for (Table table : findTables(root)) {
            if (!table.isVisible()) {
                continue;
            }
            TableItem[] sel = table.getSelection();
            if (sel.length == 0) {
                continue;
            }
            Object data = sel[0].getData();
            if (data instanceof IProperty property && property.getValue() != null) {
                setClipboardText(property.getValue());
                ArcPluginLogger.logToView("#FEAT_024 Emit clipboard <- " + property.getKey() + " = " + property.getValue());
            }
            return;
        }
    }

    /** @return la zone de résultats du sous-onglet Properties (pour y publier des résolutions). */
    public static StyledText getResultsZone(Composite sectionComposite) {
        if (sectionComposite == null) {
            return null;
        }
        for (Control c : sectionComposite.getChildren()) {
            if (c instanceof StyledText st && st.getData(RESULTS_ZONE) != null) {
                return st;
            }
        }
        return null;
    }

    private static boolean hasEmitGroup(Composite section) {
        for (Control c : section.getChildren()) {
            if (c instanceof ToolBar tb && tb != firstToolBar(section)) {
                for (ToolItem item : tb.getItems()) {
                    if (EMIT_TOOLTIP.equals(item.getToolTipText())) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static void setClipboardText(String text) {
        Display display = Display.getDefault();
        Clipboard clipboard = new Clipboard(display);
        try {
            clipboard.setContents(new Object[] { text }, new TextTransfer[] { TextTransfer.getInstance() });
        } finally {
            clipboard.dispose();
        }
    }

    /**
     * Trace de fabrication en ARBRE : dump de la hiérarchie des widgets (classe, layout,
     * visibilité, bounds) vers Logger - Artec — permet de détecter où la customisation coince.
     */
    public static void dumpTree(Control root, String title) {
        StringBuilder sb = new StringBuilder();
        sb.append("#FEAT_024 arbre widgets — ").append(title).append('\n');
        dumpTree(root, "  ", sb);
        ArcPluginLogger.logToView(sb.toString());
    }

    private static void dumpTree(Control c, String indent, StringBuilder sb) {
        if (c == null || c.isDisposed()) {
            return;
        }
        String cls = c.getClass().getSimpleName();
        Object layout = c instanceof Composite cmp ? cmp.getLayout() : null;
        org.eclipse.swt.graphics.Rectangle b = c.getBounds();
        sb.append(indent).append(cls)
          .append(" layout=").append(layout == null ? "null" : layout.getClass().getSimpleName())
          .append(" visible=").append(c.getVisible())
          .append(" bounds=").append(b.x).append(',').append(b.y).append(' ').append(b.width).append('x').append(b.height);
        if (c instanceof ToolBar tb) {
            sb.append(" items=").append(tb.getItemCount());
            for (ToolItem it : tb.getItems()) {
                sb.append(" [").append(it.getToolTipText() == null ? "" : it.getToolTipText()).append(']');
            }
        }
        if (c instanceof StyledText st && st.getData(RESULTS_ZONE) != null) {
            sb.append(" (ZONE RESULTATS)");
        }
        sb.append('\n');
        if (c instanceof Composite comp) {
            for (Control child : comp.getChildren()) {
                dumpTree(child, indent + "  ", sb);
            }
        }
    }

    /** @return la première ToolBar de la hiérarchie (toolbar standard Archi). */
    public static ToolBar firstToolBar(Composite root) {
        List<ToolBar> tbs = new ArrayList<>();
        collectToolBars(root, tbs);
        return tbs.isEmpty() ? null : tbs.get(0);
    }

    private static void collectToolBars(Composite parent, List<ToolBar> out) {
        for (Control c : parent.getChildren()) {
            if (c instanceof ToolBar tb && !tb.isDisposed()) {
                out.add(tb);
            } else if (c instanceof Composite comp) {
                collectToolBars(comp, out);
            }
        }
    }

    public static List<Table> findTables(Composite root) {
        List<Table> out = new ArrayList<>();
        collectTables(root, out);
        return out;
    }

    private static void collectTables(Composite parent, List<Table> out) {
        for (Control c : parent.getChildren()) {
            if (c instanceof Table t && !t.isDisposed()) {
                out.add(t);
            } else if (c instanceof Composite comp) {
                collectTables(comp, out);
            }
        }
    }
}
