package org.architectonie.archi.proprio.commander;

import org.architectonie.archi.views.console.ArcConsoleFilter;

import org.architectonie.archi.listener.ui.MyIArchiImages;

import org.artec.activators.ArcPluginLogger;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;

import com.archimatetool.editor.propertysections.UserPropertiesSection;

import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.architectonie.archi.proprio.ArcPropertiesEmitGraft;

/**
 * FEAT_024 — VRAIE SURCHARGE de la section Properties d'Archi pour la vue « (@@) Properties ».
 *
 * Sous-classe de {@link UserPropertiesSection} dont le createControls est entièrement
 * maîtrisé : super construit UNE SEULE fois table + toolbar, puis on ajoute :
 * <ul>
 *   <li>la barre de filtre « ArcConsole » EN HAUT du sous-onglet (moveAbove(null)) ;</li>
 *   <li>un SECOND groupe de boutons SOUS la toolbar standard (Emit + futurs boutons) ;</li>
 *   <li>une zone de résultats EN BAS (moveBelow(null)).</li>
 * </ul>
 *
 * Installée programmatiquement par ArcPropertiesView dans le TabContents de l'onglet
 * properties.tab (setSections) — aucune dépendance au registre d'extensions.
 */
public class ArcCustomPropertiesTab extends UserPropertiesSection {

    private static final String CUSTOMIZED = "arcCustomTabBuilt";

    // FEAT_024 : createControls n'est appelé que quand l'onglet devient visible — toute sélection
    // reçue avant est mémorisée puis réappliquée dès que les contrôles existent (sinon fTableViewer
    // est null et l'input est perdu : affichage custom intermittent).
    private boolean controlsReady;
    private org.eclipse.ui.IWorkbenchPart pendingPart;
    private org.eclipse.jface.viewers.ISelection pendingSelection;

    // Autonomie : mêmes écoutes que la section standard pour TOUS les sélecteurs d'objet
    // (élément Archi, relation, modèle, dossier, objet de diagramme…) — filtre permissif qui
    // adapte l'objet de diagramme vers son élément Archi sous-jacent, sans restreindre le type.
    private static final com.archimatetool.editor.propertysections.IObjectFilter PERMISSIVE_FILTER =
            new com.archimatetool.editor.propertysections.ObjectFilter() {
                @Override
                public Object adaptObject(Object object) {
                    if (object instanceof com.archimatetool.model.IDiagramModelArchimateObject d) {
                        return d.getArchimateElement();
                    }
                    return object;
                }

                @Override
                public Class<?> getAdaptableType() {
                    return com.archimatetool.model.IArchimateModelObject.class;
                }

                @Override
                public boolean isRequiredType(Object object) {
                    return object instanceof com.archimatetool.model.IArchimateModelObject
                            || object instanceof com.archimatetool.model.IDiagramModelArchimateObject;
                }
            };

    public ArcCustomPropertiesTab() {
        super();
    }

    @Override
    protected com.archimatetool.editor.propertysections.IObjectFilter getFilter() {
        return PERMISSIVE_FILTER;
    }

    @Override
    public void setInput(org.eclipse.ui.IWorkbenchPart part, org.eclipse.jface.viewers.ISelection selection) {
        if (!controlsReady) {
            pendingPart = part;
            pendingSelection = selection;
            ArcPluginLogger.logToView("#FEAT_024 setInput en file d'attente (createControls pas encore appelé)");
            return;
        }
        super.setInput(part, selection);
    }

    @Override
    protected void createControls(Composite parent) {
        ArcPluginLogger.logToView("#FEAT_024 createControls ENTER parent=" + parent.getClass().getSimpleName()
                + " layout=" + (parent.getLayout() == null ? "null" : parent.getLayout().getClass().getSimpleName())
                + " children=" + parent.getChildren().length);
        super.createControls(parent); // table + toolbar Archi, UNE SEULE fois
        ArcPluginLogger.logToView("#FEAT_024 createControls apres super: children=" + parent.getChildren().length);

        if (parent.getData(CUSTOMIZED) != null) {
            ArcPluginLogger.logToView("#FEAT_024 createControls DEJA customisé, abandon");
            return;
        }
        parent.setData(CUSTOMIZED, Boolean.TRUE);
        parent.setData("arcPropertiesTabCustomized", Boolean.TRUE); // même marqueur que le graft

        // Layout 2 colonnes reproduisant Archi : table à GAUCHE, toolbars à DROITE.
        // r1: [filtre span 2]  r2: [table | toolbar standard]  r3: [vide | groupe Emit]  r4: [résultats span 2]
        parent.setLayout(new org.eclipse.swt.layout.GridLayout(2, false));

        ArcConsolePalette palette = new ArcConsolePalette(parent);

        // --- 1) barre de filtre ArcConsole en haut du sous-onglet ---
        ArcConsoleFilterBar filterBar = new ArcConsoleFilterBar(parent, palette,
                (ArcConsoleFilterBar.FilterListener) f -> applyRowFilter(f),
                "Filtrer les propriétés : termes séparés par espaces (AND) — ↑/↓ = historique — #FEAT_024");
        GridData filterGd = new GridData(SWT.FILL, SWT.TOP, true, false);
        filterGd.horizontalSpan = 2; // le filtre occupe toute la largeur en haut
        filterBar.setLayoutData(filterGd);

        // --- 2) second groupe de boutons sous la toolbar standard ---
        ToolBar standard = firstToolBar(parent);
        ToolBar group = null;
        ArcPluginLogger.logToView("#FEAT_024 toolbar standard trouvée=" + (standard != null));
        {
            group = new ToolBar(parent, SWT.FLAT | SWT.HORIZONTAL);
            group.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false)); // colonne de droite, sous la toolbar standard
            group.moveBelow(standard != null ? standard : filterBar); // sous la toolbar standard, sinon sous le filtre
            ToolItem emit = new ToolItem(group, SWT.PUSH);
            emit.setText("");
            emit.setToolTipText(ArcPropertiesEmitGraft.EMIT_TOOLTIP);
            try {
                emit.setImage(MyIArchiImages.ImageFactory
                        .getImageDescriptor(MyIArchiImages.ARROW_FORWARD).createImage());
            } catch (Throwable ignored) {
            }
            emit.addSelectionListener(org.eclipse.swt.events.SelectionListener
                    .widgetSelectedAdapter(e -> ArcPropertiesEmitGraft.emitSelection(parent)));
            ArcPluginLogger.logToView("#FEAT_024 #FEAT_024: groupe Emit créé sous la toolbar standard");
        }
        ArcPropertiesEmitGraft.dumpTree(parent, "après createControls de ArcCustomPropertiesTab");

        // --- 3) zone de résultats en bas : commandes + statut de résolution de calcul de variables ---
        StyledText results = new StyledText(parent, SWT.BORDER | SWT.MULTI | SWT.READ_ONLY | SWT.V_SCROLL);
        GridData resultsGd = new GridData(SWT.FILL, SWT.BOTTOM, true, false);
        resultsGd.horizontalSpan = 2; // résultats sur toute la largeur, en bas
        resultsGd.heightHint = 90; // hauteur minimale visible pour le panel de commandes / statut
        results.setLayoutData(resultsGd);
        results.setText("#FEAT_024 — panel de commandes & statut de résolution (calcul de variables)…\n");

        // --- 4) ordre final (grille 2 colonnes) : filtre(span2), table, toolbar std, filler, groupe Emit, résultats(span2) ---
        filterBar.moveAbove(null); // le filtre tout en haut (span 2)
        Composite tableComp = firstTableComposite(parent);
        Control std = firstToolBar(parent);
        if (tableComp != null && std != null) {
            tableComp.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true)); // table à gauche, prend tout l'espace
            tableComp.moveBelow(filterBar);
            std.moveBelow(tableComp);            // toolbar standard en colonne droite
            if (group != null) {
                // filler invisible en colonne gauche pour caler le groupe Emit à droite, sous la toolbar std
                org.eclipse.swt.widgets.Label filler = new org.eclipse.swt.widgets.Label(parent, SWT.NONE);
                filler.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
                filler.moveBelow(std);
                group.moveBelow(filler);          // groupe Emit en colonne droite
            }
        }
        results.moveBelow(null); // tout en bas (span 2)

        parent.layout();
        int emitCount = 0;
        for (Control c : parent.getChildren()) {
            if (c instanceof ToolBar tb) {
                for (ToolItem it : tb.getItems()) {
                    if (ArcPropertiesEmitGraft.EMIT_TOOLTIP.equals(it.getToolTipText())) {
                        emitCount++;
                        ArcPluginLogger.logToView("#FEAT_024 Emit présent visible=" + it.getEnabled() + " parentVisible=" + tb.isVisible());
                    }
                }
            }
        }
        ArcPluginLogger.logToView("#FEAT_024 createControls FINI: enfants=" + parent.getChildren().length + " emitCount=" + emitCount);

        // contrôles maintenant prêts : on réapplique la sélection éventuellement en file d'attente
        controlsReady = true;
        if (pendingSelection != null) {
            org.eclipse.ui.IWorkbenchPart p = pendingPart;
            org.eclipse.jface.viewers.ISelection s = pendingSelection;
            pendingPart = null;
            pendingSelection = null;
            ArcPluginLogger.logToView("#FEAT_024 réapplication de la sélection en file d'attente");
            setInput(p, s);
        }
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

    /** Filtre les lignes de la table (clé + valeur, AND par termes) via le viewer de la section. */
    private void applyRowFilter(String filter) {
        try {
            java.lang.reflect.Field f = findField(getClass(), "fTableViewer");
            if (f == null) {
                return;
            }
            f.setAccessible(true);
            Object v = f.get(this);
            if (v instanceof org.eclipse.jface.viewers.TableViewer viewer) {
                final String filt = filter == null ? "" : filter.toLowerCase();
                if (filt.isBlank()) {
                    viewer.setFilters(new org.eclipse.jface.viewers.ViewerFilter[0]);
                } else {
                    viewer.setFilters(new org.eclipse.jface.viewers.ViewerFilter[] {
                            new org.eclipse.jface.viewers.ViewerFilter() {
                                @Override
                                public boolean select(org.eclipse.jface.viewers.Viewer v, Object pe, Object el) {
                                    if (el instanceof com.archimatetool.model.IProperty p) {
                                        String line = (p.getKey() == null ? "" : p.getKey()) + " "
                                                + (p.getValue() == null ? "" : p.getValue());
                                        return ArcConsoleFilter.matches(line, filt);
                                    }
                                    return true;
                                }
                            } });
                }
            }
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_024 filtre section: erreur " + t);
        }
    }

    private static java.lang.reflect.Field findField(Class<?> c, String name) {
        while (c != null) {
            try {
                return c.getDeclaredField(name);
            } catch (NoSuchFieldException e) {
                c = c.getSuperclass();
            }
        }
        return null;
    }

    private static ToolBar firstToolBar(Composite root) {
        for (Control c : root.getChildren()) {
            if (c instanceof ToolBar tb) {
                return tb;
            }
            if (c instanceof Composite comp) {
                ToolBar t = firstToolBar(comp);
                if (t != null) {
                    return t;
                }
            }
        }
        return null;
    }
}
