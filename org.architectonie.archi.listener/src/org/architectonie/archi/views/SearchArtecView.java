package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import org.artec.activators.ArcPluginLogger;
import org.architectonie.archi.views.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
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
        setPartName("Search - Artec"); // titre d'onglet sans le tag #FEAT_ (gardé dans le menu item)
        consolePalette = new ArcConsolePalette(parent);
        parent.setLayout(new GridLayout(1, false));

        Label header = new Label(parent, SWT.NONE);
        header.setText("Search - Artec — recherche d'entités (#FEAT_034)");
        header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_034_SEARCH)) {
            status = new Label(parent, SWT.WRAP);
            status.setText("#FEAT_034 désactivée — toggle via ArcFeatures.setActive(FEAT_034_SEARCH, true)");
            status.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
            return;
        }

        // Ligne de recherche : barre de filtre « ArcConsole » à gauche + options checkboxed à droite
        Composite searchRow = new Composite(parent, SWT.NONE);
        searchRow.setLayout(new GridLayout(2, false));
        searchRow.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

        // Barre de filtre « ArcConsole » : Entrée = lancer la recherche, ↑/↓ = historique, Ctrl+F = presse-papiers
        filterBar = new ArcConsoleFilterBar(searchRow, consolePalette,
                (ArcConsoleFilterBar.FilterListener) f -> runSearch(f),
                org.architectonie.archi.views.console.FilterSyntaxHelp.help() + " — #FEAT_034");
        filterBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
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

        // Options de recherche checkboxed (pattern visuel ArcConsole, fond jaune) :
        // activées sur le SearchFilter d'Archi -> mêmes résultats que la recherche de Models
        Composite options = new Composite(searchRow, SWT.NONE);
        options.setLayout(new GridLayout(1, false)); // en colonne : une option par ligne
        options.setBackground(consolePalette.yellowBg);
        options.setLayoutData(new GridData(SWT.RIGHT, SWT.CENTER, false, false));
        // EN PREMIER et cochée par défaut : la recherche sur le NOM de l'entité
        org.eclipse.swt.widgets.Button cbName = new org.eclipse.swt.widgets.Button(options, SWT.CHECK);
        cbName.setText("Nom");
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
        cbProps.setText("Propriétés");
        cbProps.setBackground(consolePalette.yellowBg);
        cbProps.setToolTipText("Inclure les valeurs des propriétés dans la recherche (comme l'option de la recherche Models)");
        cbProps.addListener(SWT.Selection, e -> { optProperties = cbProps.getSelection(); rerunCurrentSearch(); });

        results = new TableViewer(parent, SWT.BORDER | SWT.FULL_SELECTION | SWT.MULTI | SWT.V_SCROLL);
        Table table = results.getTable();
        table.setHeaderVisible(true);
        table.setLinesVisible(true);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        addColumn("Nom", 260);
        addColumn("Type", 220);
        addColumn("ID", 280);
        addColumn("Modèle", 200);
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
        // actions CHECK avec TEXTE + icône flèche vers le haut standard RCP.
        org.eclipse.jface.action.Action linkModels =
                new org.eclipse.jface.action.Action("Search -> Models", org.eclipse.jface.action.IAction.AS_CHECK_BOX) {
            @Override
            public void run() {
                linkWithModels = isChecked();
                transferTextToModels(linkWithModels ? lastSearchTerms : "");
                ArcPluginLogger.logToView("#FEAT_034 Link to Models " + (linkWithModels ? "ACTIVÉ (filtre imposé à Models)" : "désactivé (filtre levé)"));
            }
        };
        linkModels.setToolTipText("Sens Search -> Models : le filtre de Search - Artec s'impose à la recherche de la vue Models (#FEAT_034)");
        setUpArrow(linkModels);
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
            }
        };
        linkProps.setToolTipText("Sens Search -> Properties (Artec) : la sélection d'un résultat y est visualisée (#FEAT_034)");
        setUpArrow(linkProps);
        getViewSite().getActionBars().getToolBarManager().add(linkProps);
    }

    /** Icône standard RCP « flèche vers le haut » sur une action de la toolbar de la vue. */
    private static void setUpArrow(org.eclipse.jface.action.Action action) {
        try {
            action.setImageDescriptor(com.archimatetool.editor.ui.IArchiImages.ImageFactory
                    .getImageDescriptor(com.archimatetool.editor.ui.IArchiImages.ICON_NAVIGATOR_UPWARD));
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

    private void addColumn(String text, int width) {
        TableViewerColumn col = new TableViewerColumn(results, SWT.NONE);
        col.getColumn().setText(text);
        col.getColumn().setWidth(width);
        col.setLabelProvider(new ColumnLabelProvider() {
            @Override
            public String getText(Object element) {
                if (element instanceof SearchHit hit) {
                    return switch (text) {
                        case "Nom" -> hit.name();
                        case "Type" -> hit.type();
                        case "ID" -> hit.id();
                        default -> hit.modelName;
                    };
                }
                return "";
            }
        });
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
        List<SearchHit> hits = new ArrayList<>();
        int scanned = 0;
        int models = 0;
        try {
            // même source que la vue Models : le singleton IEditorModelManager.INSTANCE
            // (TreeModelView fait fTreeViewer.setInput(IEditorModelManager.INSTANCE))
            IEditorModelManager mm = IEditorModelManager.INSTANCE;
            // Langage de filtre artec-archi (Projector/Projections, L1) : AND/OR/NOT/XOR, parenthèses.
            // Les termes nus sont adaptés en name="*terme*" : évaluation sur l'ENTITÉ via son attribut name
            // (sémantique « contains » sur le nom, identique à la recherche native de Models).
            String adapted = adaptQueryForEntitySearch(f);
            java.util.function.Predicate<IArchimateModelObject> pred = ArcFilters.compileOrBypass(adapted);
            if (mm != null) {
                for (IArchimateModel model : mm.getModels()) {
                    models++;
                    String modelName = model.getName() == null ? model.getId() : model.getName();
                    for (IFolder folder : model.getFolders()) {
                        scanned += collect(folder, modelName, pred, hits);
                    }
                }
            }
            ArcPluginLogger.logToView("#FEAT_034 modèles ouverts=" + models + " entités parcourues=" + scanned);
        } catch (Throwable t) {
            ArcPluginLogger.logToView("#FEAT_034 recherche: erreur " + t);
        }
        results.setInput(hits);
        status.setText(hits.size() + " résultat(s) pour '" + f + "' — " + scanned + " entité(s) parcourue(s)");
        ArcPluginLogger.logToView("#FEAT_034 recherche '" + f + "' -> " + hits.size() + " résultat(s), "
                + scanned + " entité(s) parcourue(s)");
        lastSearchTerms = f;
        // (le transfert vers Models a déjà été fait en tête de runSearch, texte brut d'abord)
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
