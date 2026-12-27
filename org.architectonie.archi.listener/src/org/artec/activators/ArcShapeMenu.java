package org.artec.activators;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.archi.model.layout.ArcPageFormatLayout;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.editor.commands.ArcCmdApplyPageFormat;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.soe.geom.PageFormat;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelObject;

/**
 * Lot G1/G2 « <b>Fiches</b> » (FEAT_040.1) — sous-menu « <b>Shape...</b> » (libellés en anglais,
 * arbitrage utilisateur 2026-12-23) dans « <b>Local View</b> » du Menu Contextuel sur entité :
 * dimensionne la <b>forme</b> (DiagramObject) sélectionnée sur la <b>zone utile</b> d'un format
 * de page A4/A5 (page − zone non imprimable − bord de View, position inchangée).
 *
 * <p>Architecture 3 couches (arbitrage utilisateur) :</p>
 * <ul>
 *   <li><b>artec-sync</b> {@code org.soe.geom} : {@link PageFormat} (formats ISO 216 en mm) +
 *       {@code PageLayoutPolicy} (DPI + marges stockées, formule claire) — pur JDK ;</li>
 *   <li><b>artec-archi</b> {@link ArcPageFormatLayout} (calcul/application headless) +
 *       {@link ArcCmdApplyPageFormat} (commande GEF undoable) ;</li>
 *   <li><b>listener</b> (cette classe) : rendu du menu et exécution via le CommandStack de
 *       l'éditeur — fallback headless {@link ArcPageFormatLayout#apply} si pas de CommandStack
 *       (tests, hors workbench).</li>
 * </ul>
 *
 * <p>La politique appliquée est {@link ArcPageFormatLayout#DEFAULT_POLICY} (DPI 96, NI 5 mm,
 * bord View 7 mm, <b>facteur d'éloignement 1.15</b> — variables stockées, adjustables dans
 * {@code PageLayoutPolicy.DEFAULT} ; l'utilisateur validera la lisibilité à l'impression).</p>
 *
 * <p>Gated par {@link ArcFeatureId#FEAT_040_FICHES}. Les connexions sont exclues
 * naturellement ({@code IDiagramModelArchimateConnection} n'implémente pas
 * {@link IDiagramModelObject}).</p>
 */
public final class ArcShapeMenu {

    /** Id stable du sous-menu « Shape... ». */
    public static final String MENU_ID = "local.view.shape.menu";

    private ArcShapeMenu() {
    }

    /**
     * Remplit le sous-menu « Shape... » dans « Local View » si un DiagramObject est sélectionné
     * et si FEAT_040 est active. Une entrée par {@link PageFormat} (libellé anglais).
     * Intègre également le sous-menu « Label... » (FEAT_042 LabelFit).
     */
    public static void fill(IMenuManager localViewMenu, IDiagramModelArchimateComponent selectedComponent) {
        if (!(selectedComponent instanceof IDiagramModelObject dmo)) {
            return;
        }
        MenuManager shapeMenu = new MenuManager(Messages.ShapeMenu_label, MENU_ID);

        // _____ FEAT_040 — Formats de page A4/A5 (Fiches) _____
        if (ArcFeatures.isActive(ArcFeatureId.FEAT_040_FICHES)) {
            for (PageFormat format : PageFormat.values()) {
                Action action = new Action(format.label()) {
                    @Override
                    public void run() {
                        applyFormat(dmo, format);
                    }
                };
                // Règle skill feature-registry n°7 : référencer la feature dans l'IHM avec « # ».
                action.setToolTipText(Messages.ShapeMenu_tooltip_prefix + " " + format.label()
                        + " " + Messages.ShapeMenu_tooltip_suffix + " — #FEAT_040");
                shapeMenu.add(action);
            }
        }

        // _____ FEAT_042 — LabelFit (sous-menu « Label... ») _____
        ArcLabelFitMenu.fill(shapeMenu, selectedComponent);

        // N'ajouter le menu Shape... que s'il a au moins une entrée
        if (shapeMenu.getItems().length > 0) {
            localViewMenu.add(shapeMenu);
        }
    }

    /**
     * Applique le format à la forme selon la politique stockée
     * {@link ArcPageFormatLayout#DEFAULT_POLICY} : via le <b>CommandStack</b> de l'éditeur
     * (commande undoable {@link ArcCmdApplyPageFormat}) si disponible, sinon en <b>headless</b>
     * ({@link ArcPageFormatLayout#apply} — tests, hors workbench).
     */
    static void applyFormat(IDiagramModelObject dmo, PageFormat format) {
        IArchimateModel model = rootModel(dmo);
        CommandStack commandStack = model != null ? ArcArchimateModelUtils.getCommandStack(model) : null;
        if (commandStack != null) {
            commandStack.execute(new ArcCmdApplyPageFormat(dmo, format, ArcPageFormatLayout.DEFAULT_POLICY));
        } else {
            ArcPageFormatLayout.apply(dmo, format, ArcPageFormatLayout.DEFAULT_POLICY);
        }
        System.out.println("[Fiches] format " + format.label() + " appliqué ("
                + dmo.getBounds().getWidth() + "x" + dmo.getBounds().getHeight() + " px, politique "
                + ArcPageFormatLayout.DEFAULT_POLICY.dpi() + " DPI)");
    }

    /** @return le modèle racine conteneur du DMO, ou null si hors modèle (tests). */
    private static IArchimateModel rootModel(IDiagramModelObject dmo) {
        Object root = EcoreUtil.getRootContainer(dmo);
        return root instanceof IArchimateModel model ? model : null;
    }
}
