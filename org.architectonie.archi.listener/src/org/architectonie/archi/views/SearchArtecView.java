package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import org.artec.activators.ArcPluginLogger;
import org.artec.archi.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.editor.views.tree.ITreeModelView;
import com.archimatetool.editor.views.tree.TreeModelView;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.IFolder;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.filter.ArcFilters;
import org.artec.archi.model.feature.ArcFeatures;

/**
 * FEAT_034 — vue « Search - Artec » : recherche d'entités dans tous les modèles ArchiMate ouverts,
 * avec la barre de filtre « ArcConsole » (même ergonomie que Logger - Artec / MCP - Artec).
 *
 * Comportement : la saisie (Entrée ou bouton Filtrer) lance la recherche sur nom + id + type +
 * propriétés (AND par termes, {@link ArcConsoleFilter#matches}). Les résultats s'affichent dans
 * un tableau (Nom | Type | ID | Modèle) ; double-clic ou Entrée sur un résultat révèle l'entité
 * dans l'arbre de la vue Models ({@link TreeModelView}) et propage la sélection aux Properties.
 *
 * Toggling : {@link ArcFeatures#isActive}({@link ArcFeatureId#FEAT_034_SEARCH}).
 */
public class SearchArtecView extends ViewPart implements IArtecViewPart {

    public static final String ID = "org.architectonie.archi.views.SearchArtecView";

    /** Un résultat de recherche. */
    public static final class SearchHit {
        public final IArchimateModelObject object;
        public final String modelName;
        public SearchHit(IArchimateModelObject object, String modelName) {
            this.object = object;
            this.modelName = modelName;
        }
        public String name() { return object.getName() == null ? "" : object.getName(); }
        public String type() { return object.eClass() == null ? object.getClass().getSimpleName()
                : object.eClass().getName(); }
        public String id() { return object.getId(); }
    }

    private ArcConsolePalette consolePalette;
    private ArcConsoleFilterBar filterBar;
    private TableViewer results;
    private Label status;
    // Cache des clés de properties connues (tous modèles ouverts) — rafraîchi à chaque recherche
    // et recalculé paresseusement si vide (ex. vue créée avant l'ouverture des modèles).
    private volatile java.util.Set<String> knownKeysCache = java.util.Collections.emptySet();
    private volatile java.util.Set<String> knownTypesCache = java.util.Collections.emptySet();
    private org.eclipse.swt.widgets.Button cbPropsButton;
    // Filtre par modèle : ids des modèles actifs (tous par défaut) + debounce 800 ms comme MCP - Artec
    private final java.util.Set<String> activeModelIds = java.util.concurrent.ConcurrentHashMap.newKeySet();
    private org.eclipse.swt.widgets.Composite modelChecksComp;
    private org.eclipse.swt.custom.ScrolledComposite modelScroll;
    private int modelFilterGeneration;

    /** Point 1 : « Link to View » — quand actif, la sélection dans l'arbre Models anime cette vue. */
    private boolean linkWithModels = false;
    /** « Link to Properties » : quand actif, la sélection d'un résultat est visualisée dans Properties - Artec. */
    private volatile boolean linkWithProperties = false;
    private final java.util.List<org.eclipse.swt.graphics.Image> syncBarImages = new java.util.ArrayList<>();
    private ISelectionListener modelsLinkListener;
    /** Point 2 : filtre réciproque posé sur le TreeViewer de la vue Models. */
    private ViewerFilter modelsTreeFilter;
    private ViewerFilter lastArchiFilter; // filtre d'expression réutilisé pour l'arbre Models
    private String lastSearchTerms = "";
    private boolean optName = true;               // option checkbox « Nom » — ENGAGÉE PAR DÉFAUT
    private boolean optDocumentation = false; // option checkbox « Documentation »
    private boolean optProperties = false;      // option checkbox « Propriétés »

    /** Relance la recherche courante (après changement d'option). */
    private void rerunCurrentSearch() {
        if (filterBar != null) {
            runSearch(filterBar.getFilter());
        }
    }

    @Override
    public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
        consolePalette = new ArcConsolePalette(parent);
        parent.setLayout(new GridLayout(1, false));

        Label header = new Label(parent, SWT.NONE);
        header.setText(ArtecViewRegistry.tabLabel(ID) + " — recherche d'entités (#FEAT_034)");
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_034_SEARCH)) {
            status = new Label(parent, SWT.WRAP);
            status.setText("#FEAT_034 désactivée — toggle via ArcFeatures.setActive(FEAT_034_SEARCH, true)");
            status.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            return;
        }

        // Ligne de recherche : barre de filtre « ArcConsole » à gauche + options checkboxed à droite
        Composite searchRow = new Composite(parent, SWT.NONE);
        searchRow.setLayout(new GridLayout(1, false)); // le textfield de filtre prend toute la largeur (gauche)
        searchRow.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // Barre de filtre « ArcConsole » : Entrée = lancer la recherche, ↑/↓ = historique, Ctrl+F = presse-papiers
        filterBar = new ArcConsoleFilterBar(searchRow, consolePalette,
                (ArcConsoleFilterBar.FilterListener) f -> runSearch(f),
                org.artec.archi.console.FilterSyntaxHelp.help() + " — #FEAT_034");
        filterBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        // @propriété connue -> highlight jaune gras ; en construction -> orange clair non gras.
        // Le cache est dynamique : recalculé si vide (vue ouverte avant les modèles) et à chaque
        // recherche, pour que la transition orange -> jaune (et son retour) suive la saisie.
        filterBar.setPropertyKeyChecker(k -> {
            java.util.Set<String> cache = knownKeysCache;
            if (cache.isEmpty()) {
                cache = knownPropertyKeys();
                knownKeysCache = cache;
            }
            boolean known = cache.contains(k);
            if (known) {
                ArcPluginLogger.logToView("#FEAT_034 highlight @property reconnu (jaune gras): @" + k + " — cache=" + cache.size() + " clés");
            }
            return known;
        });
        // Type connu (préfixe « Type.nom ») -> violet soutenu gras ; inconnu -> violet clair non gras.
        // Même cache dynamique que les clés de propriétés.
        filterBar.setTypeChecker(t -> {
            java.util.Set<String> cache = knownTypesCache;
            if (cache.isEmpty()) {
                cache = knownTypes();
                knownTypesCache = cache;
            }
            return cache.contains(t);
        });
        // Report live TEXTFIELD -> TEXTFIELD uniquement : dès que le texte satisfait les critères
        // de validité (longueur >= 3 caractères) et la synchro active, il est copié tel quel dans
        // le search de Models. Aucun filtre n'est touché ici (ça reste le rôle de runSearch/Entrée).
        filterBar.addTextModifyListener(e -> {
            if (!linkWithModels) {
                return;
            }
            String t = ((org.eclipse.swt.custom.StyledText) e.widget).getText().trim();
            transferTextToModels(t);
        });

        // Corps : table de résultats à GAUCHE, panneau droit (options + filtre par modèle) à DROITE
        Composite bodyRow = new Composite(parent, SWT.NONE);
        bodyRow.setLayout(new GridLayout(2, false));
        bodyRow.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        Composite rightPanel = new Composite(bodyRow, SWT.BORDER);
        rightPanel.setLayout(new GridLayout(1, false)); // en colonne : options, puis filtre par modèle
        GridData rightGd = new GridData(SWT.FILL, SWT.FILL, false, true);
        rightGd.widthHint = 190;
        rightPanel.setLayoutData(rightGd);

        // Options de recherche checkboxed (pattern visuel ArcConsole, fond jaune) :
        // activées sur le SearchFilter d'Archi -> mêmes résultats que la recherche de Models
        Composite options = new Composite(rightPanel, SWT.NONE);
        options.setLayout(new GridLayout(1, false)); // en colonne : une option par ligne
        options.setBackground(consolePalette.yellowBg);
        options.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false));
        // EN PREMIER et cochée par défaut : la recherche sur le NOM de l'entité
        org.eclipse.swt.widgets.Button cbName = new org.eclipse.swt.widgets.Button(options, SWT.CHECK);
        cbName.setText("Name");
        cbName.setSelection(true);
        cbName.setBackground(consolePalette.yellowBg);
        cbName.setToolTipText("Rechercher sur le nom de l'entité (engagé par défaut, comme la recherche Models)");
        cbName.addListener(SWT.Selection, e -> { optName = cbName.getSelection(); rerunCurrentSearch(); });
        org.eclipse.swt.widgets.Button cbDoc = new org.eclipse.swt.widgets.Button(options, SWT.CHECK);
        cbDoc.setText("Documentation");
        cbDoc.setBackground(consolePalette.yellowBg);
        cbDoc.setToolTipText("Inclure la documentation dans la recherche (comme l'option de la recherche Models)");
        cbDoc.addListener(SWT.Selection, e -> { optDocumentation = cbDoc.getSelection(); rerunCurrentSearch(); });
        org.eclipse.swt.widgets.Button cbProps = new org.eclipse.swt.widgets.Button(options, SWT.CHECK);
        cbPropsButton = cbProps;
        cbProps.setText("Propriétés (" + countKnownPropertyKeys() + " clés connues)"); // cf. UserPropertiesManagerDialog
        cbProps.setBackground(consolePalette.yellowBg);
        cbProps.setToolTipText("Inclure les valeurs des propriétés dans la recherche (comme l'option de la recherche Models)");
        cbProps.addListener(SWT.Selection, e -> { optProperties = cbProps.getSelection(); rerunCurrentSearch(); });

        // Table de résultats à GAUCHE (dans bodyRow, à côté du panneau droit)
        results = new TableViewer(bodyRow, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI | SWT.V_SCROLL);
        Table table = results.getTable();
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        addColumn("Name", 260, 0);
        addColumn("Type", 220, 1);
        addColumn("ID", 280, 2);
        addColumn("Model", 200, 3);
        installSorter();
        // la sélection d'un résultat se propage au workbench, en publiant l'OBJET (pas le SearchHit)
        getSite().setSelectionProvider(new org.eclipse.jface.viewers.ISelectionProvider() {
            @Override public void addSelectionChangedListener(org.eclipse.jface.viewers.ISelectionChangedListener l) {
                results.addSelectionChangedListener(l);
            }
            @Override public void removeSelectionChangedListener(org.eclipse.jface.viewers.ISelectionChangedListener l) {
                results.removeSelectionChangedListener(l);
            }
            @Override public org.eclipse.jface.viewers.ISelection getSelection() {
                org.eclipse.jface.viewers.ISelection sel = results.getSelection();
                if (sel instanceof StructuredSelection ss) {
                    java.util.List<Object> mapped = new java.util.ArrayList<>();
                    for (Object o : ss.toList()) {
                        mapped.add(o instanceof SearchHit hit ? hit.object : o);
                    }
                    return new StructuredSelection(mapped);
                }
                return sel;
            }
            @Override public void setSelection(org.eclipse.jface.viewers.ISelection sel) {
                results.setSelection(sel);
            }
        });
        results.setContentProvider((IStructuredContentProvider) input -> {
            if (input instanceof List<?> list) {
                return list.toArray();
            }
            return new Object[0];
        });

        // Double-clic / Entrée = révéler dans la vue Models + propager la sélection
        results.addDoubleClickListener(e -> revealSelection());
        results.getControl().addListener(SWT.DefaultSelection, e -> revealSelection());

        // Popup contextuel « Artec » : fusion (Merge #FEAT_029) de 2 entités sélectionnées
        installArtecPopupMenu();

        // Section « Filtre par modèle » : dans le panneau droit, sous les options de recherche
        createModelFilterSection(rightPanel);

        status = new Label(parent, SWT.WRAP);
        status.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
        status.setText("Saisir un terme puis Entrée — double-clic sur un résultat pour le révéler dans Models.");

        installLinkWithModelsToggle(parent);
    }

    /**
     * Point 1 — « Link to View » (fonction classique RCP) : un toggle dans la toolbar de la vue.
     * Quand actif, toute sélection dans l'arbre Models (TreeModelView) est répercutée ici :
     * le résultat correspondant est sélectionné dans la table (s'il est dans les résultats courants).
     */
    private void installLinkWithModelsToggle(Composite parent) {
        // Widgets de synchro DANS la toolbar de la vue (bordure titre/fermeture du tab) :
        // actions CHECK avec TEXTE + icône d'état (flèche = inactif, « linked » = actif) — refreshSyncIcon.
        org.eclipse.jface.action.Action linkModels =
                new org.eclipse.jface.action.Action("Search -> Models", org.eclipse.jface.action.IAction.AS_CHECK_BOX) {
            @Override
            public void run() {
                linkWithModels = isChecked();
                transferTextToModels(linkWithModels ? lastSearchTerms : "");
                ArcPluginLogger.logToView("#FEAT_034 Link to Models " + (linkWithModels ? "ACTIVÉ (filtre imposé à Models)" : "désactivé (filtre levé)"));
                refreshSyncIcon(this);
            }
        };
        linkModels.setToolTipText("Sens Search -> Models : le filtre de Search - Artec s'impose à la recherche de la vue Models (#FEAT_034)");
        refreshSyncIcon(linkModels);
        getViewSite().getActionBars().getToolBarManager().add(linkModels);

        org.eclipse.jface.action.Action linkProps =
                new org.eclipse.jface.action.Action("Search -> Properties (Artec)", org.eclipse.jface.action.IAction.AS_CHECK_BOX) {
            @Override
            public void run() {
                linkWithProperties = isChecked();
                if (linkWithProperties) {
                    try {
                        PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage()
                                .showView("org.architectonie.archi.views.ArcPropertiesView", null,
                                        org.eclipse.ui.IWorkbenchPage.VIEW_VISIBLE);
                    } catch (PartInitException ex) {
                        ArcPluginLogger.logToView("#FEAT_034 Link to Properties: erreur showView " + ex);
                    }
                    results.addSelectionChangedListener(ev -> {
                        if (linkWithProperties && ev.getSelection() instanceof StructuredSelection ss
                                && !ss.isEmpty()) {
                            ArcPluginLogger.logToView("#FEAT_034 Link to Properties -> sélection publiée: " + ss.getFirstElement());
                        }
                    });
                    ArcPluginLogger.logToView("#FEAT_034 Link to Properties ACTIVÉ");
                } else {
                    ArcPluginLogger.logToView("#FEAT_034 Link to Properties désactivé");
                }
                refreshSyncIcon(this);
            }
        };
        linkProps.setToolTipText("Sens Search -> Properties (Artec) : la sélection d'un résultat y est visualisée (#FEAT_034)");
        refreshSyncIcon(linkProps);
        getViewSite().getActionBars().getToolBarManager().add(linkProps);
    }

    /**
     * Icône d'état d'une action de synchro de la toolbar : « linked » quand l'action est
     * cochée (synchro active), « flèche vers le haut » sinon. Simple bascule entre deux
     * icônes existantes — pas de teintage pixel (un ToolItem de toolbar ne permet pas de
     * colorer le label ni une bordure ; arbitrage utilisateur 2026-12-27, option A).
     */
    private static void refreshSyncIcon(org.eclipse.jface.action.Action action) {
        try {
            String icon = action.isChecked()
                    ? com.archimatetool.editor.ui.IArchiImages.ICON_LINKED
                    : com.archimatetool.editor.ui.IArchiImages.ICON_NAVIGATOR_UPWARD;
            action.setImageDescriptor(com.archimatetool.editor.ui.IArchiImages.ImageFactory
                    .getImageDescriptor(icon));
        } catch (Throwable ignored) {
        }
    }

    /** Sélectionne dans les résultats le hit correspondant à l'objet sélectionné dans Models. */
    private void syncFromModelsSelection(IArchimateModelObject obj) {
        Object input = results.getInput();
        if (input instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof SearchHit hit && hit.object == obj) {
                    results.setSelection(new StructuredSelection(hit), true);
                    return;
                }
            }
        }
        // pas dans les résultats courants : recherche implicite par id
        runSearch(obj.getId());
    }

    private int sortColumnIndex = 0;   // colonne de tri courante
    private int sortDirection = 1;       // 1 = croissant, -1 = décroissant

    private void addColumn(String text, int width, int index) {
        TableViewerColumn col = new TableViewerColumn(results, SWT.NONE);
        col.getColumn().setText(text);
        col.getColumn().setWidth(width);
        col.setLabelProvider(new ColumnLabelProvider() {
            @Override
            public String getText(Object element) {
                return element instanceof SearchHit hit ? hitColumnText(hit, text) : "";
            }
        });
        // clic sur l'en-tête = tri croissant/décroissant sur cette colonne
        col.getColumn().addListener(SWT.Selection, e -> {
            if (sortColumnIndex == index) {
                sortDirection = -sortDirection;
            } else {
                sortColumnIndex = index;
                sortDirection = 1;
            }
            results.refresh();
        });
    }

    /**
     * Section « Filtre par modèle » : un toggle ▼/▽ déplie une ligne de cases à cocher (un modèle
     * ouvert par case, toutes cochées par défaut). Toute modification est prise en compte avec
     * un debounce de 800 ms (même mécanisme que la barre de filtre MCP - Artec) avant de relancer
     * la recherche restreinte aux modèles cochés.
     */
    private void createModelFilterSection(Composite panel) {
        // Le filtre par modèle vient DANS le panneau droit (sous les options Nom/Documentation/Propriétés),
        // à droite de la table de résultats.
        // séparateur visuel
        org.eclipse.swt.widgets.Label sep = new org.eclipse.swt.widgets.Label(panel, SWT.SEPARATOR | SWT.HORIZONTAL);
        sep.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        Composite toggleRow = new Composite(panel, SWT.NONE);
        toggleRow.setLayout(new GridLayout(2, false));
        toggleRow.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        org.eclipse.swt.widgets.Button toggle = new org.eclipse.swt.widgets.Button(toggleRow, SWT.TOGGLE);
        toggle.setText("▶ Modèles");
        toggle.setToolTipText("Restreindre la recherche à certains modèles ouverts (délai de prise en compte 800 ms)");

        org.eclipse.swt.widgets.Label count = new org.eclipse.swt.widgets.Label(toggleRow, SWT.NONE);
        count.setToolTipText("Nombre de modèles pris en compte par la recherche");

        // liste scrollable des cases à cocher (peut contenir beaucoup de modèles)
        org.eclipse.swt.custom.ScrolledComposite scroll =
                new org.eclipse.swt.custom.ScrolledComposite(panel, SWT.V_SCROLL | SWT.BORDER);
        scroll.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        scroll.setExpandHorizontal(true);
        scroll.setExpandVertical(true);
        modelChecksComp = new Composite(scroll, SWT.NONE);
        modelChecksComp.setLayout(new GridLayout(1, false)); // une case par ligne, en colonne
        scroll.setContent(modelChecksComp);
        scroll.setVisible(false); // replié par défaut
        modelScroll = scroll;

        Runnable refreshCount = () -> {
            int n = activeModelIds.isEmpty() ? countAllOpenModels() : activeModelIds.size();
            count.setText("(" + n + ")");
            panel.layout();
        };

        toggle.addListener(SWT.Selection, e -> {
            boolean show = toggle.getSelection();
            scroll.setVisible(show);
            toggle.setText((show ? "▽" : "▶") + " Modèles");
            panel.layout();
            panel.getParent().layout();
        });

        rebuildModelCheckboxes(refreshCount);
        refreshCount.run();
    }

    /** (Re)construit les cases à cocher « un modèle ouvert par case » ; toutes cochées par défaut. */
    private void rebuildModelCheckboxes(Runnable after) {
        if (modelChecksComp == null || modelChecksComp.isDisposed()) {
            return;
        }
        for (org.eclipse.swt.widgets.Control c : modelChecksComp.getChildren()) {
            c.dispose();
        }
        activeModelIds.clear();
        java.util.List<IArchimateModel> models = openModels();
        for (IArchimateModel model : models) {
            String id = model.getId();
            String label = model.getName() == null ? id : model.getName();
            org.eclipse.swt.widgets.Button cb = new org.eclipse.swt.widgets.Button(modelChecksComp, SWT.CHECK);
            cb.setText(shortModelLabel(label)); // nom raccourci (peut être long) — tooltip = nom complet
            cb.setToolTipText(label + "  (id: " + id + ")");
            cb.setData(id);
            cb.setSelection(true);
            activeModelIds.add(id);
            cb.addListener(SWT.Selection, e -> scheduleModelFilterApply());
        }
        // raccourcis Tout / Aucun
        org.eclipse.swt.widgets.Button all = new org.eclipse.swt.widgets.Button(modelChecksComp, SWT.PUSH);
        all.setText("Tous");
        all.setToolTipText("Cocher tous les modèles");
        all.addListener(SWT.Selection, e -> setAllModelsChecked(true));
        org.eclipse.swt.widgets.Button none = new org.eclipse.swt.widgets.Button(modelChecksComp, SWT.PUSH);
        none.setText("Aucun");
        none.setToolTipText("Décocher tous les modèles");
        none.addListener(SWT.Selection, e -> setAllModelsChecked(false));
        modelChecksComp.layout();
        if (modelScroll != null) {
            modelScroll.setMinSize(modelChecksComp.computeSize(SWT.DEFAULT, SWT.DEFAULT));
        }
        if (after != null) {
            after.run();
        }
    }

    /** Raccourcit un nom de modèle pour la case à cocher (le nom complet reste en tooltip). */
    private static String shortModelLabel(String name) {
        return name.length() > 20 ? name.substring(0, 19) + "…" : name;
    }

    private void setAllModelsChecked(boolean checked) {
        activeModelIds.clear();
        if (modelChecksComp != null && !modelChecksComp.isDisposed()) {
            for (org.eclipse.swt.widgets.Control c : modelChecksComp.getChildren()) {
                if (c instanceof org.eclipse.swt.widgets.Button b && b.getData() instanceof String id) {
                    b.setSelection(checked);
                    if (checked) {
                        activeModelIds.add(id);
                    }
                }
            }
        }
        scheduleModelFilterApply();
    }

    /** Debounce 800 ms (comme la barre de filtre MCP - Artec) avant de propager le filtre modèles. */
    private void scheduleModelFilterApply() {
        final int gen = ++modelFilterGeneration;
        org.eclipse.swt.widgets.Display.getDefault().timerExec(800, () -> {
            if (gen != modelFilterGeneration || modelChecksComp == null || modelChecksComp.isDisposed()) {
                return;
            }
            activeModelIds.clear();
            for (org.eclipse.swt.widgets.Control c : modelChecksComp.getChildren()) {
                if (c instanceof org.eclipse.swt.widgets.Button b && b.getData() instanceof String id && b.getSelection()) {
                    activeModelIds.add(id);
                }
            }
            ArcPluginLogger.logToView("#FEAT_034 filtre par modèle: " + activeModelIds.size() + " modèle(s) actif(s)");
            rerunCurrentSearch();
        });
    }

    private static java.util.List<IArchimateModel> openModels() {
        java.util.List<IArchimateModel> out = new ArrayList<>();
        if (IEditorModelManager.INSTANCE != null) {
            out.addAll(IEditorModelManager.INSTANCE.getModels());
        }
        return out;
    }

    private static int countAllOpenModels() {
        return IEditorModelManager.INSTANCE == null ? 0 : IEditorModelManager.INSTANCE.getModels().size();
    }

    /** Comparateur de la table de résultats selon la colonne de tri courante. */
    private void installSorter() {
        results.setComparator(new org.eclipse.jface.viewers.ViewerComparator() {
            @Override
            public int compare(org.eclipse.jface.viewers.Viewer viewer, Object a, Object b) {
                if (a instanceof SearchHit ha && b instanceof SearchHit hb) {
                    String[] cols = { "Name", "Type", "ID", "Model" };
                    String va = hitColumnText(ha, cols[Math.min(sortColumnIndex, cols.length - 1)]);
                    String vb = hitColumnText(hb, cols[Math.min(sortColumnIndex, cols.length - 1)]);
                    return va.compareToIgnoreCase(vb) * sortDirection;
                }
                return 0;
            }
        });
    }

    private static String hitColumnText(SearchHit hit, String column) {
        return switch (column) {
            case "Name" -> hit.name();
            case "Type" -> hit.type();
            case "ID" -> hit.id();
            default -> hit.modelName;
        };
    }

    /** Seuil minimal de caractères pour lancer une recherche (évite les recherches vides coûteuses). */
    private static final int MIN_FILTER_LENGTH = 3;

    /**
     * Filtre de recherche d'Archi (SearchFilter du widget de la vue Models), instancié par réflexion
     * (constructeur package-private) : garantit un résultat STRICTEMENT identique à la recherche Models.
     * @return l'instance SearchFilter (ViewerFilter) ou null si indisponible.
     */
    private static ViewerFilter newArchiSearchFilter(String text) {
        return newArchiSearchFilter(text, false, false);
    }

    /** Instancie le SearchFilter d'Archi avec les options de recherche (doc, propriétés). */
    private static ViewerFilter newArchiSearchFilter(String text, boolean doc, boolean props) {
        try {
            Class<?> cls = Class.forName("com.archimatetool.editor.views.tree.search.SearchFilter");
            java.lang.reflect.Constructor<?> c = cls.getDeclaredConstructor();
            c.setAccessible(true);
            ViewerFilter sf = (ViewerFilter) c.newInstance();
            java.lang.reflect.Method reset = cls.getDeclaredMethod("reset"); // flags par défaut (nom ON, etc.)
            reset.setAccessible(true);
            reset.invoke(sf);
            java.lang.reflect.Method m = cls.getDeclaredMethod("setSearchText", String.class);
            m.setAccessible(true);
            m.invoke(sf, text);
            // options checkboxed : mêmes setters que le menu d'options du widget de Models
            java.lang.reflect.Method setDoc = cls.getDeclaredMethod("setFilterOnDocumentation", boolean.class);
            setDoc.setAccessible(true);
            setDoc.invoke(sf, doc);
            java.lang.reflect.Method setProps = cls.getDeclaredMethod("setFilterOnPropertyValues", boolean.class);
            setProps.setAccessible(true);
            setProps.invoke(sf, props);
            return sf;
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 SearchFilter Archi indisponible, repli matching interne: " + t);
            return null;
        }
    }

    /** @return true si l'élément matche le filtre Archi (méthode publique matchesFilter). */
    private static boolean archiMatches(ViewerFilter archiFilter, Object element) {
        try {
            java.lang.reflect.Method m = archiFilter.getClass().getMethod("matchesFilter", Object.class);
            return (Boolean) m.invoke(archiFilter, element);
        } catch (Throwable t) {
            return false;
        }
    }


    /**
     * Transfert du label : renseigne le champ de recherche de la vue Models
     * (TreeModelView.fSearchWidget -> SearchWidget.fSearchText) avec le texte de Search - Artec.
     * Le ModifyListener du widget applique alors lui-même la recherche dans l'arbre.
     */
    private static void setModelsSearchText(TreeModelView treeView, String terms) {
        try {
            java.lang.reflect.Field fw = TreeModelView.class.getDeclaredField("fSearchWidget");
            fw.setAccessible(true);
            Object widget = fw.get(treeView);
            if (widget == null) {
                return;
            }
            java.lang.reflect.Field ft = widget.getClass().getDeclaredField("fSearchText");
            ft.setAccessible(true);
            Object text = ft.get(widget);
            if (text instanceof org.eclipse.swt.widgets.Text t && !t.isDisposed()) {
                String value = terms == null ? "" : terms;
                if (!t.getText().equals(value)) {
                    t.setText(value);
                }
                return;
            }
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 setModelsSearchText (réflexion): " + t);
        }
        // repli : parcours de l'arbre SWT de la vue Models pour trouver le Text SWT.SEARCH
        setSearchTextInTree(treeView.getSite().getPart() instanceof org.eclipse.swt.widgets.Control c ? c : treeView.getAdapter(org.eclipse.swt.widgets.Control.class), terms == null ? "" : terms);
    }

    /** Repli : trouve le champ de recherche (Text SWT.SEARCH) dans l'arbre de contrôles de la vue Models. */
    private static void setSearchTextInTree(org.eclipse.swt.widgets.Control root, String value) {
        if (root == null || root.isDisposed()) {
            return;
        }
        if (root instanceof org.eclipse.swt.widgets.Text t
                && (t.getStyle() & SWT.SEARCH) != 0 && !t.isDisposed()) {
            if (!t.getText().equals(value)) {
                t.setText(value);
            }
            return;
        }
        if (root instanceof org.eclipse.swt.widgets.Composite c) {
            for (org.eclipse.swt.widgets.Control child : c.getChildren()) {
                setSearchTextInTree(child, value);
            }
        }
    }

    /**
     * Report textfield -> textfield : copie le texte SAISI tel quel dans le champ de recherche
     * de la vue Models, UNIQUEMENT s'il satisfait les critères de validité (>= 3 caractères).
     * Sinon le champ de Models est vidé. Aucun filtre n'est posé ici.
     */
    private void transferTextToModels(String text) {
        TreeModelView tv = findModelsView();
        if (tv == null) {
            return;
        }
        if (text != null && text.length() >= MIN_FILTER_LENGTH) {
            setModelsSearchText(tv, text); // tel quel
        } else {
            setModelsSearchText(tv, ""); // critères non satisfaits : on vide
        }
    }

    /**
     * @return le nombre de clés de propriétés connues sur tous les modèles ouverts — même source
     *         que la fenêtre « Manage Property Keys » d'Archi : {@code UserPropertiesManagerDialog}
     *         (balayage {@code IArchimateModel.eAllContents()} + {@code IProperties.getProperties()}).
     */
    private static int countKnownPropertyKeys() {
        return knownPropertyKeys().size();
    }

    /** @return l'ensemble des clés de propriétés connues sur tous les modèles ouverts. */
    private static java.util.Set<String> knownPropertyKeys() {
        java.util.Set<String> keys = new java.util.HashSet<>();
        try {
            if (IEditorModelManager.INSTANCE != null) {
                for (IArchimateModel model : IEditorModelManager.INSTANCE.getModels()) {
                    for (java.util.Iterator<org.eclipse.emf.ecore.EObject> it = model.eAllContents(); it.hasNext();) {
                        org.eclipse.emf.ecore.EObject eo = it.next();
                        if (eo instanceof com.archimatetool.model.IProperties props) {
                            for (IProperty p : props.getProperties()) {
                                if (p.getKey() != null) {
                                    keys.add(p.getKey());
                                }
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 knownPropertyKeys: " + t);
        }
        return keys;
    }

    /**
     * @return l'ensemble des noms de Types connus : classifieurs du métamodèle Archi
     *         ({@code ArchimatePackage.eINSTANCE}) + eClass (et super-types) de tous les objets
     *         des modèles ouverts — couvre donc la liste des Types et Stereotypes présents.
     */
    private static java.util.Set<String> knownTypes() {
        java.util.Set<String> types = new java.util.HashSet<>();
        try {
            // 1) métamodèle Archi complet : tous les classifieurs (Types du langage)
            for (org.eclipse.emf.ecore.EClassifier c : com.archimatetool.model.impl.ArchimatePackage.eINSTANCE.getEClassifiers()) {
                if (c instanceof org.eclipse.emf.ecore.EClass) {
                    types.add(((org.eclipse.emf.ecore.EClass) c).getName());
                }
            }
            // 2) modèles ouverts : eClass de chaque objet + tous leurs super-types
            //    (couvre aussi les Stereotypes présents dans les modèles)
            if (IEditorModelManager.INSTANCE != null) {
                for (IArchimateModel model : IEditorModelManager.INSTANCE.getModels()) {
                    for (java.util.Iterator<org.eclipse.emf.ecore.EObject> it = model.eAllContents(); it.hasNext();) {
                        org.eclipse.emf.ecore.EClass ec = it.next().eClass();
                        if (ec != null) {
                            types.add(ec.getName());
                            for (org.eclipse.emf.ecore.EClass st : ec.getEAllSuperTypes()) {
                                types.add(st.getName());
                            }
                        }
                    }
                }
            }
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 knownTypes: " + t);
        }
        return types;
    }

    /**
     * Texte simple sans marqueur : cible le contenu (value) des sélecteurs complémentaires cochés —
     * documentation si « Documentation », valeurs des propriétés si « Propriétés ».
     */
    private boolean extraFieldsMatch(IArchimateModelObject obj, String query) {
        if (!optDocumentation && !optProperties) {
            return false;
        }
        StringBuilder line = new StringBuilder();
        if (optDocumentation && obj instanceof com.archimatetool.model.IDocumentable doc && doc.getDocumentation() != null) {
            line.append(doc.getDocumentation()).append(' ');
        }
        if (optProperties && obj instanceof com.archimatetool.model.IProperties props) {
            for (IProperty p : props.getProperties()) {
                if (p.getValue() != null) {
                    line.append(p.getValue()).append(' ');
                }
            }
        }
        return line.length() > 0
                && org.artec.archi.console.ArcConsoleFilter.matchesExpression(line.toString(), query);
    }

    /** Lance la recherche sur tous les modèles ouverts (forêt des modèles du IEditorModelManager). */
    private void runSearch(String filter) {
        String f = filter == null ? "" : filter.trim();
        if (f.length() < MIN_FILTER_LENGTH) {
            // seuil non atteint : on n'affiche rien et on lève le filtre de l'arbre Models
            results.setInput(new ArrayList<SearchHit>());
            status.setText("Saisir au moins " + MIN_FILTER_LENGTH + " caractères pour lancer la recherche (#FEAT_034).");
            lastSearchTerms = "";
            if (linkWithModels) {
                transferTextToModels(""); // synchro : on vide aussi le champ de Models
            }
            return;
        }
        // 1) AVANT toute interprétation : si synchro active, le texte BRUT est reporté tel quel
        //    dans le search de Models (textfield -> textfield) — la recherche de Models reste
        //    100 % native (son propre SearchFilter), non perturbée par Search - Artec.
        if (linkWithModels) {
            transferTextToModels(f);
        }
        // Rafraîchit le cache des clés connues pour le highlight @propriété (transition jaune)
        knownKeysCache = knownPropertyKeys();
        knownTypesCache = knownTypes();
        if (cbPropsButton != null && !cbPropsButton.isDisposed()) {
            cbPropsButton.setText("Propriétés (" + knownKeysCache.size() + " clés connues)");
        }
        // Le balayage des modèles passe par le POOL DE THREADS IRIDIUM (comme la vue MCP - Artec) :
        // jamais de scan synchrone sur le thread UI. Le modèle est lu hors UI, les résultats
        // remontent sur le thread SWT via Display.asyncExec.
        org.artec.hexa.iridium.ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
        List<SearchHit> hits = new ArrayList<>();
        int[] scanned = { 0 };
        int[] models = { 0 };
        try {
            // même source que la vue Models : le singleton IEditorModelManager.INSTANCE
            // (TreeModelView fait fTreeViewer.setInput(IEditorModelManager.INSTANCE))
            IEditorModelManager mm = IEditorModelManager.INSTANCE;
            // Langage de filtre artec-archi (Projector/Projections, L1) : AND/OR/NOT/XOR, parenthèses.
            // Les termes nus sont adaptés en name="*terme*" : évaluation sur l'ENTITÉ via son attribut name
            // (sémantique « contains » sur le nom, identique à la recherche native de Models).
            String adapted = adaptQueryForEntitySearch(f);
            // trace de mise en forme : requête BRUTE du textfield -> requête fabriquée (adaptée L1)
            ArcPluginLogger.logToView("#FEAT_034 requête textfield='" + f + "' -> fabriquée='" + adapted + "'");
            java.util.function.Predicate<IArchimateModelObject> l1 = ArcFilters.compileOrBypass(adapted);
            // texte simple cible aussi le CONTENU (value) des sélecteurs cochés (documentation, propriétés)
            final String query = f;
            java.util.function.Predicate<IArchimateModelObject> pred = obj ->
                    l1.test(obj) || extraFieldsMatch(obj, query);
            if (mm != null) {
                for (IArchimateModel model : mm.getModels()) {
                    // filtre par modèle (section dépliable) : on ne balaie que les modèles cochés
                    if (!activeModelIds.isEmpty() && !activeModelIds.contains(model.getId())) {
                        continue;
                    }
                    models[0]++;
                    String modelName = model.getName() == null ? model.getId() : model.getName();
                    for (IFolder folder : model.getFolders()) {
                        scanned[0] += collect(folder, modelName, pred, hits);
                    }
                }
            }
            ArcPluginLogger.logToView("#FEAT_034 modèles ouverts=" + models[0] + " entités parcourues=" + scanned[0]);
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 recherche: erreur " + t);
        }
        final int total = scanned[0];
        // remontée UI sur le thread SWT
        org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
            if (results.getControl() == null || results.getControl().isDisposed()) {
                return;
            }
            results.setInput(hits);
            status.setText(hits.size() + " résultat(s) pour '" + f + "' — " + total + " entité(s) parcourue(s)");
            ArcPluginLogger.logToView("#FEAT_034 recherche '" + f + "' -> " + hits.size() + " résultat(s), "
                    + total + " entité(s) parcourue(s)");
            lastSearchTerms = f;
        });
        // (le transfert vers Models a déjà été fait en tête de runSearch, texte brut d'abord)
        });
    }

    /**
     * Point 2 — réciproque : pose un ViewerFilter sur le TreeViewer de la vue Models pour que
     * l'arbre (forêt des modèles ouverts) ne montre que les entités matchant la recherche.
     * (Même principe que le SearchWidget d'Archi : un ViewerFilter sur le TreeViewer.)
     */
    /** @return la vue Models de la page active (findView + unwrap CompatibilityPart e4), ou null. */
    private static TreeModelView findModelsView() {
        try {
            IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            if (page == null) {
                return null;
            }
            IViewPart view = page.findView(ITreeModelView.ID);
            org.eclipse.ui.IWorkbenchPart real = view;
            if (view instanceof org.eclipse.ui.internal.e4.compatibility.CompatibilityPart cp && cp.getPart() != null) {
                real = cp.getPart();
            }
            if (real instanceof TreeModelView modelsView) {
                return modelsView;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }


    /** Parcours récursif des dossiers du modèle ; @return le nombre d'entités parcourues. */
    private int collect(IFolder folder, String modelName,
                        java.util.function.Predicate<IArchimateModelObject> pred, List<SearchHit> hits) {
        int n = 0;
        for (org.eclipse.emf.ecore.EObject eo : folder.getElements()) {
            if (eo instanceof IArchimateModelObject obj) {
                n++;
                if (pred.test(obj)) { // langage de filtre artec-archi (AND/OR/NOT/XOR)
                    hits.add(new SearchHit(obj, modelName));
                }
            }
        }
        for (IFolder sub : folder.getFolders()) {
            n += collect(sub, modelName, pred, hits);
        }
        return n;
    }

    /**
     * Adapte une requête utilisateur pour l'évaluation sur l'entité elle-même (objet) :
     * chaque terme nu {@code t} devient {@code name="*t*"} (contains sur le nom, comme la
     * recherche Models) ; opérateurs AND/OR/NOT/XOR, parenthèses et termes structurés
     * ({@code name=}, {@code Type.attr}, {@code @prop}, {@code /regex/}, {@code "..."}) inchangés.
     */
    String adaptQueryForEntitySearch(String q) {
        if (q == null || q.isBlank()) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        String[] toks = q.trim().split("\\s+");
        for (int i = 0; i < toks.length; i++) {
            String tok = toks[i];
            if (tok.isEmpty()) {
                continue;
            }
            StringBuilder pre = new StringBuilder();
            StringBuilder post = new StringBuilder();
            String core = tok;
            while (core.startsWith("(")) { pre.append('('); core = core.substring(1); }
            while (core.endsWith(")")) { post.append(')'); core = core.substring(0, core.length() - 1); }
            // un mot-clé en PREMIÈRE position n'est PAS un opérateur : terme littéral (name="*AND*")
            boolean keyword = i > 0 && (ArcConsoleFilter.isAndKeyword(core) || ArcConsoleFilter.isOrKeyword(core)
                    || core.equalsIgnoreCase("NOT") || core.equalsIgnoreCase("XOR"));
            boolean structured = core.contains("=") || core.contains(".") || core.contains("@")
                    || core.startsWith("/") || core.startsWith("\"");
            out.append(pre);
            if (keyword || structured || core.isEmpty() || !optName) {
                out.append(core); // Nom décoché : terme brut (laissé au langage)
            } else {
                out.append("name=\"*").append(core).append("*\"");
            }
            out.append(post).append(' ');
        }
        return out.toString().trim();
    }



    /** Révèle le résultat sélectionné dans l'arbre de la vue Models et propage la sélection. */
    /**
     * Popup contextuel « Artec » sur la table de résultats : mutualise le sous-menu
     * « o Refatoe o » (FEAT_029) de {@code ArcRefactorMenu} — Compare, Get distance, Merge >
     * Cumulate, résolutions auto/manuelles, Clean, 5T grisé — en mode « relaxed » (exactement
     * 2 entités sélectionnées, pas d'exigence d'Arcons de même classe).
     */
    private void installArtecPopupMenu() {
        Table table = results.getTable();
        org.eclipse.jface.action.MenuManager artecMenu = new org.eclipse.jface.action.MenuManager("Artec");
        org.eclipse.jface.action.MenuManager refactorMenu = new org.eclipse.jface.action.MenuManager(
                org.artec.doma.arcon.ArcGenericArchifieds.REFACTOR_SUBMENU,
                org.artec.activators.ArcRefactorMenu.REFACTOR_MENU_ID);
        artecMenu.add(refactorMenu);
        Menu popup = artecMenu.createContextMenu(table);
        popup.addMenuListener(new MenuAdapter() {
            @Override public void menuShown(MenuEvent e) {
                java.util.List<Object> sel = selectedResultElements();
                boolean featActive = org.artec.archi.model.feature.ArcFeatures.isActive(
                        org.artec.archi.model.feature.ArcFeatureId.FEAT_029_MERGE);
                refactorMenu.removeAll();
                if (featActive) {
                    org.artec.activators.ArcRefactorMenu.fillRefactorMenu(refactorMenu, sel, true);
                } else {
                    org.eclipse.jface.action.Action disabled = new org.eclipse.jface.action.Action(
                            "#FEAT_029 inactive — toggle via ArcFeatures") { };
                    disabled.setEnabled(false);
                    refactorMenu.add(disabled);
                }
                artecMenu.updateAll(true);
                ArcPluginLogger.logToView("#FEAT_034 popup Artec: sel=" + sel.size() + " feat029=" + featActive
                        + " — menu refactor reconstruit (relaxed)");
            }
        });
        table.setMenu(popup);
    }

    /** @return les entités Archi des résultats sélectionnés (SearchHit -> objet sous-jacent). */
    private java.util.List<Object> selectedResultElements() {
        java.util.List<Object> out = new ArrayList<>();
        if (results.getSelection() instanceof StructuredSelection ss) {
            for (Object o : ss.toList()) {
                out.add(o instanceof SearchHit hit ? hit.object : o);
            }
        }
        return out;
    }

    /** Exécute l'action popup Merge (FEAT_029) sur les 2 entités sélectionnées. */
    private void revealSelection() {
        if (!(results.getSelection() instanceof StructuredSelection sel) || sel.isEmpty()) {
            return;
        }
        Object first = sel.getFirstElement();
        if (!(first instanceof SearchHit hit)) {
            return;
        }
        try {
            IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            IViewPart view = page.showView(TreeModelView.ID);
            org.eclipse.ui.IWorkbenchPart real = view;
            if (view instanceof org.eclipse.ui.internal.e4.compatibility.CompatibilityPart cp && cp.getPart() != null) {
                real = cp.getPart();
            }
            if (real instanceof TreeModelView treeView) {
                treeView.getViewer().setSelection(new StructuredSelection(hit.object), true); // reveal + sélection
                ArcPluginLogger.logToView("#FEAT_034 reveal dans Models: " + hit.name() + " (" + hit.id() + ")");
            }
        } catch (PartInitException e) {
            ArcPluginLogger.logToView("#FEAT_034 reveal: erreur " + e);
        }
    }

    @Override
    public void setFocus() {
        if (filterBar != null) {
            filterBar.setFocus();
        }
    }

    @Override
    public void dispose() {
        if (modelsLinkListener != null) {
            IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
            if (page != null) {
                page.removePostSelectionListener(modelsLinkListener);
            }
            modelsLinkListener = null;
        }
        for (org.eclipse.swt.graphics.Image im : syncBarImages) {
            if (im != null && !im.isDisposed()) {
                im.dispose();
            }
        }
        super.dispose();
    }
}
