package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.architectonie.archi.views.listen.ViewRegistryUtils;
import org.artec.archi.model.feature.ArcFeatureId;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableColumn;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.part.ViewPart;
import org.eclipse.ui.views.IViewDescriptor;

/**
 * Lot B2 — vue « 📚 Managed Views - Artec » : <b>table à cases à cocher</b> pour engager/désengager
 * les vues managées par le listener Architectonie, <b>sans voler le focus</b> à ce panneau.
 *
 * <p>Remplace la voie « menu natif persistant » (lot B1, {@code event.doit = false}), inefficace
 * avec les items JFace.</p>
 *
 * <p>Colonnes : <b>☐</b> (état d'ouverture), <b>Vue</b> (libellé court), <b>Feature</b> (lien
 * {@code #FEAT_xxx}), <b>Description</b> (fonctionnelle, résolue via {@link ArcFeatureId}).</p>
 *
 * <p><b>Focus (correctif)</b> : l'ouverture utilise {@code showView(viewId, null, VIEW_VISIBLE)} —
 * qui rend la vue visible <b>sans l'activer</b> — au lieu de {@code showView(viewId)} qui activait
 * la vue et lui donnait le focus (faisant sauter le focus à chaque case cochée). Le focus reste ainsi
 * sur ce panneau pour enchaîner les toggles.</p>
 *
 * <p>La vue s'exclut elle-même (récursion). {@link #setFocus()} ne reconstruit la table que si la
 * structure a changé, sinon se contente de rafraîchir les cases (pas de scintillement).</p>
 */
public class ManagedViewsView extends ViewPart {

    /** Identifiant de la vue (déclaré dans plugin.xml et {@link ArtecViewDefinition}). */
    public static final String ID = "org.architectonie.archi.views.ManagedViewsView";

    /** Clé de data stockant l'état d'ouverture connu d'une ligne (pour détecter un vrai toggle). */
    private static final String DATA_OPEN = "artec.managedViews.open";
    private static final String DATA_VIEW_ID = "viewId";

    private Composite container;
    private Table table;

    @Override
    public void createPartControl(Composite parent) {
        container = new Composite(parent, SWT.NONE);
        container.setLayout(new GridLayout(1, false));

        Label header = new Label(container, SWT.NONE);
        header.setText("Vues managées Architectonie — cocher = ouvrir, décocher = fermer (sans quitter ce panneau) :");

        table = new Table(container, SWT.CHECK | SWT.BORDER | SWT.FULL_SELECTION | SWT.V_SCROLL);
        table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
        table.setHeaderVisible(true);
        table.setLinesVisible(true);

        addColumn("Vue", 220);
        addColumn("Feature", 110);
        addColumn("Description fonctionnelle", 520);

        table.addListener(SWT.Selection, e -> onTableSelection());

        rebuild();
    }

    private void addColumn(String title, int width) {
        TableColumn col = new TableColumn(table, SWT.NONE);
        col.setText(title);
        col.setWidth(width);
    }

    /** Reconstruit les lignes (structure). Appelé à la création et si la liste des vues change. */
    private void rebuild() {
        if (table == null || table.isDisposed()) {
            return;
        }
        table.removeAll();
        IWorkbenchPage page = getSite().getPage();
        for (IViewDescriptor view : ViewRegistryUtils.getManagedViews()) {
            if (ID.equals(view.getId())) {
                continue; // ne pas se lister soi-même (récursion)
            }
            String viewId = view.getId();
            boolean open = page.findView(viewId) != null;

            TableItem item = new TableItem(table, SWT.NONE);
            // Lot C — colonne Vue en label synthétique court (shortLabel), pas le label complet.
            item.setText(0, ArtecViewRegistry.shortLabel(viewId));
            String featureRef = featureRefOf(viewId);
            item.setText(1, featureRef);
            item.setText(2, functionalDescription(featureRef));
            item.setChecked(open);
            item.setData(DATA_OPEN, open);
            item.setData(DATA_VIEW_ID, viewId);
        }
        table.layout(true, true);
    }

    /**
     * Détecte les vrais toggles (case cochée/décochée) puis les applique. Deux passes pour ne pas
     * modifier la table pendant qu'on l'itère. Un simple clic de ligne (sans changement de case)
     * est ignoré.
     */
    private void onTableSelection() {
        IWorkbenchPage page = getSite().getPage();
        List<TableItem> toggled = new ArrayList<>();
        for (TableItem item : table.getItems()) {
            boolean nowOpen = item.getChecked();
            Object was = item.getData(DATA_OPEN);
            boolean wasOpen = was instanceof Boolean b && b;
            if (nowOpen != wasOpen) {
                item.setData(DATA_OPEN, nowOpen);
                toggled.add(item);
            }
        }
        for (TableItem item : toggled) {
            toggleView(page, (String) item.getData(DATA_VIEW_ID), item.getChecked());
        }
    }

    /** Bascule l'ouverture d'une vue <b>sans activer</b> la vue cible (le focus reste ici). */
    private void toggleView(IWorkbenchPage page, String viewId, boolean open) {
        try {
            if (open) {
                page.showView(viewId, null, IWorkbenchPage.VIEW_VISIBLE);
            } else {
                org.eclipse.ui.IViewPart part = page.findView(viewId);
                if (part != null) {
                    page.hideView(part);
                }
            }
        } catch (PartInitException e) {
            org.artec.activators.ArcPluginLogger.getLogger(ManagedViewsView.class)
                    .error("toggleView " + viewId + " failed", e);
        }
        // Lot C — pilote de tag à la source : trace chaque bascule avec le tag FEAT_037, pour
        // démontrer le filtrage par feature dans « Logger - Artec ».
        org.artec.activators.ArcPluginLogger.logToView("FEAT_037",
                (open ? "Ouverture" : "Fermeture") + " de la vue « " + viewId + " » (📚Managed Views)");
    }

    @Override
    public void setFocus() {
        refreshOrRebuild();
        // Réserve revue groupée UI n°1 : rendre le focus clavier à la table (navigation flèches/Espace
        // pour toggler) quand le workbench active la vue — sans cela le focus restait où il était.
        if (table != null && !table.isDisposed()) {
            table.setFocus();
        }
    }

    /**
     * Au retour du focus : ne reconstruit la table que si la structure (liste des vues) a changé ;
     * sinon se contente de rafraîchir les cases cochées (léger, pas de scintillement).
     */
    private void refreshOrRebuild() {
        if (table == null || table.isDisposed()) {
            return;
        }
        IWorkbenchPage page = getSite().getPage();

        Set<String> expected = new HashSet<>();
        for (IViewDescriptor v : ViewRegistryUtils.getManagedViews()) {
            if (!ID.equals(v.getId())) {
                expected.add(v.getId());
            }
        }
        Set<String> current = new HashSet<>();
        for (TableItem it : table.getItems()) {
            current.add((String) it.getData(DATA_VIEW_ID));
        }
        if (!expected.equals(current)) {
            rebuild(); // structure changée
            return;
        }
        // Structure identique : simple refresh des états cochés.
        for (TableItem it : table.getItems()) {
            String viewId = (String) it.getData(DATA_VIEW_ID);
            boolean open = page.findView(viewId) != null;
            it.setChecked(open);
            it.setData(DATA_OPEN, open);
        }
    }

    /** @return la référence feature (« #FEAT_xxx ») déclarée pour cette vue, ou "" si aucune. */
    private static String featureRefOf(String viewId) {
        return ArtecViewRegistry.findByViewId(viewId)
                .map(ArtecViewDefinition::getFeature)
                .orElse("");
    }

    /**
     * @return la description fonctionnelle de la feature référencée, résolue via {@link ArcFeatureId}
     *         (source unique de vérité, réserve revue UI n°3) tronquée à la 1re phrase ; "" si absente.
     */
    private static String functionalDescription(String featureRef) {
        ArcFeatureId f = ArcFeatureId.fromKey(featureRef);
        return f != null ? firstSentence(f.description()) : "";
    }

    /** @return la 1re phrase d'un texte (jusqu'au premier ". "), tronquée à ~90 caractères. */
    private static String firstSentence(String text) {
        if (text == null) {
            return "";
        }
        int dot = text.indexOf(". ");
        String s = dot > 0 ? text.substring(0, dot + 1) : text;
        return s.length() <= 90 ? s : s.substring(0, 89) + "…";
    }
}
