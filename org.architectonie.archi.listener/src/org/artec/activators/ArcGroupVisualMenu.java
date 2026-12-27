package org.artec.activators;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IDiagramModelGroup;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProperties;

import org.artec.archi.model.layout.ArcGraviticLayout;
import org.artec.doma.arcon.ArcGenericArchifieds;

/**
 * FEAT_044 — sous-menu « as @ Visual @ » pour l'artefact <b>Group</b>
 * ({@link IDiagramModelGroup}) dans « Local Aspects » du menu contextuel.
 *
 * <p>Un Group porte ses properties {@code @visual.*} <b>sans concept Archimate</b> :
 * le menu générique {@link ArcGenericAspectMenu} (basé {@code IArchimateElement} /
 * {@code getArchimateConcept()}) ne s'applique pas. Ce menu <b>contenu</b> expose
 * Clean/Complete default-valued opérant <b>directement sur {@code group.getProperties()}</b>
 * via {@link ArcGraviticLayout} (Group-aware, testé headless) — sans toucher à la couche
 * Control partagée. Arbitrage utilisateur 2026-12-27 : approche contenue plutôt que refactor
 * profond de {@code ArcGenericArchifieds}.</p>
 *
 * <p>Seul l'aspect <b>Visual</b> est traité : sur un conteneur visuel, les aspects de type
 * métier (Risk/Task/…) sont INELIGIBLE. Le menu est proposé pour tout Group (Visual est
 * « tout support ») afin de permettre « Complete » qui active l'aspect.</p>
 */
public final class ArcGroupVisualMenu {

    /** Clé d'aspect Visual (préfixe {@code @visual.*}). */
    private static final String VISUAL_KEY = "visual";

    private ArcGroupVisualMenu() {
    }

    /**
     * Ajoute le sous-menu « as @ Visual @ » dans « Local Aspects » si l'objet sélectionné
     * est un <b>Group</b> ({@link IDiagramModelGroup}, visuel sans concept).
     *
     * @param localAspectsMenu le menu « Local Aspects » parent
     * @param dmo              le DiagramObject sélectionné, ou null
     */
    public static void fill(IMenuManager localAspectsMenu, IDiagramModelObject dmo) {
        if (!(dmo instanceof IDiagramModelGroup group)) {
            return; // uniquement pour l'artefact « Group » (les concepts sont servis ailleurs)
        }
        final IProperties holder = group; // IDiagramModelGroup extends IProperties

        MenuManager visualMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, VISUAL_KEY);
        MenuManager propsMenu = ArcAspectMenus.ensureDefaultValuedPropertiesMenu(visualMenu,
                ArcAspectMenus.defaultValuedPropertiesMenuId(VISUAL_KEY));
        if (propsMenu.getItems().length > 0) {
            return; // déjà rempli (id-stable, pas de doublon)
        }

        Action clean = new Action(ArcGenericArchifieds.CLEAN_DEFAULT_VALUED_ACTION) {
            @Override
            public void run() {
                int n = ArcGraviticLayout.cleanVisualDefaults(holder);
                System.out.println("[GroupVisual] Clean @visual.* sur Group « " + group.getName()
                        + " » : " + n + " propriété(s) supprimée(s)");
            }
        };
        clean.setToolTipText("Retire les properties @visual.* redondantes (valeur = défaut) du Group, "
                + "en préservant l'activation de l'aspect Visual.");
        propsMenu.add(clean);

        Action complete = new Action(ArcGenericArchifieds.COMPLETE_DEFAULT_VALUED_ACTION) {
            @Override
            public void run() {
                int n = ArcGraviticLayout.completeVisualDefaults(holder);
                System.out.println("[GroupVisual] Complete @visual.* sur Group « " + group.getName()
                        + " » : " + n + " propriété(s) ajoutée(s)");
            }
        };
        complete.setToolTipText("Matérialise les properties @visual.* absentes avec leur valeur par "
                + "défaut sur le Group (active l'aspect Visual).");
        propsMenu.add(complete);
    }
}
