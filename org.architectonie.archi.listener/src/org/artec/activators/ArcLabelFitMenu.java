package org.artec.activators;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.archi.model.layout.ArcLabelFitLayout;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.editor.commands.ArcCmdApplyLabelFit;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.soe.geom.LabelFitMode;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelObject;

/**
 * FEAT_042 « LabelFit » — sous-menu « <b>Label...</b> » du menu « Shape... »
 * (Local View du Menu Contextuel sur entité) : redimensionne la
 * <b>forme</b> (DiagramObject) sélectionnée pour l'affichage de son label.
 *
 * <p>Entrées (libellés traduits via NLS {@link Messages}) :</p>
 * <ul>
 *   <li><b>On one line</b> — texte sur une seule ligne, sans surcharge par
 *       l'icône (largeur ajustée) ;</li>
 *   <li><b>Width — Small/Medium/Large</b> — largeur limitée, hauteur
 *       augmentée pour que tout le label (wrapé) soit affiché ;</li>
 *   <li><b>Height — Small/Medium/Large</b> — hauteur limitée, largeur
 *       augmentée pour que tout le label soit affiché.</li>
 * </ul>
 *
 * <p>Architecture 3 couches (comme FEAT_040) :</p>
 * <ul>
 *   <li><b>artec-sync</b> {@code org.soe.geom} : {@link LabelFitMode},
 *       {@code LabelMetrics}, {@code LabelLayoutPolicy},
 *       {@code LabelLayoutCalculator} — pur JDK ;</li>
 *   <li><b>artec-archi</b> {@link ArcLabelFitLayout} (extraction métriques +
 *       calcul headless) + {@link ArcCmdApplyLabelFit} (commande GEF
 *       undoable) ;</li>
 *   <li><b>listener</b> (cette classe) : rendu du menu et exécution via le
 *       CommandStack de l'éditeur — fallback headless
 *       {@link ArcLabelFitLayout#apply} si pas de CommandStack.</li>
 * </ul>
 *
 * <p>Gated par {@link ArcFeatureId#FEAT_042_LABEL_FIT}. Position x/y
 * conservée. Les connexions sont exclues naturellement.</p>
 */
public final class ArcLabelFitMenu {

    /** Id stable du sous-menu « Label... ». */
    public static final String MENU_ID = "local.view.shape.label.menu";

    private ArcLabelFitMenu() {
    }

    /**
     * Remplit le sous-menu « Label... » dans le menu « Shape... » si un
     * DiagramObject est sélectionné et si FEAT_042 est active.
     *
     * @param shapeMenu          le menu « Shape... » parent
     * @param selectedComponent  le composant sélectionné
     */
    public static void fill(IMenuManager shapeMenu, IDiagramModelArchimateComponent selectedComponent) {
        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_042_LABEL_FIT)) {
            return;
        }
        if (!(selectedComponent instanceof IDiagramModelObject dmo)) {
            return;
        }
        MenuManager labelMenu = new MenuManager(Messages.LabelFitMenu_label, MENU_ID);

        addAction(labelMenu, dmo, LabelFitMode.ON_ONE_LINE,
                Messages.LabelFitMenu_onOneLine_label,
                Messages.LabelFitMenu_onOneLine_tooltip);

        addAction(labelMenu, dmo, LabelFitMode.WIDTH_SMALL,
                Messages.LabelFitMenu_widthSmall_label,
                Messages.LabelFitMenu_widthSmall_tooltip);
        addAction(labelMenu, dmo, LabelFitMode.WIDTH_MEDIUM,
                Messages.LabelFitMenu_widthMedium_label,
                Messages.LabelFitMenu_widthMedium_tooltip);
        addAction(labelMenu, dmo, LabelFitMode.WIDTH_LARGE,
                Messages.LabelFitMenu_widthLarge_label,
                Messages.LabelFitMenu_widthLarge_tooltip);

        addAction(labelMenu, dmo, LabelFitMode.HEIGHT_SMALL,
                Messages.LabelFitMenu_heightSmall_label,
                Messages.LabelFitMenu_heightSmall_tooltip);
        addAction(labelMenu, dmo, LabelFitMode.HEIGHT_MEDIUM,
                Messages.LabelFitMenu_heightMedium_label,
                Messages.LabelFitMenu_heightMedium_tooltip);
        addAction(labelMenu, dmo, LabelFitMode.HEIGHT_LARGE,
                Messages.LabelFitMenu_heightLarge_label,
                Messages.LabelFitMenu_heightLarge_tooltip);

        shapeMenu.add(labelMenu);
    }

    private static void addAction(IMenuManager menu, IDiagramModelObject dmo,
            LabelFitMode mode, String label, String tooltip) {
        Action action = new Action(label) {
            @Override
            public void run() {
                applyMode(dmo, mode);
            }
        };
        action.setToolTipText(tooltip);
        menu.add(action);
    }

    /**
     * Applique le mode de label fit : via le <b>CommandStack</b> de l'éditeur
     * (commande undoable {@link ArcCmdApplyLabelFit}) si disponible, sinon en
     * <b>headless</b> ({@link ArcLabelFitLayout#apply} — tests, hors workbench).
     */
    static void applyMode(IDiagramModelObject dmo, LabelFitMode mode) {
        IArchimateModel model = rootModel(dmo);
        CommandStack commandStack = model != null ? ArcArchimateModelUtils.getCommandStack(model) : null;
        if (commandStack != null) {
            commandStack.execute(new ArcCmdApplyLabelFit(dmo, mode, ArcLabelFitLayout.DEFAULT_POLICY));
        } else {
            ArcLabelFitLayout.apply(dmo, mode, ArcLabelFitLayout.DEFAULT_POLICY);
        }
        System.out.println("[LabelFit] mode " + mode.label() + " appliqué ("
                + dmo.getBounds().getWidth() + "x" + dmo.getBounds().getHeight() + " px)");
    }

    /** @return le modèle racine conteneur du DMO, ou null si hors modèle (tests). */
    private static IArchimateModel rootModel(IDiagramModelObject dmo) {
        Object root = EcoreUtil.getRootContainer(dmo);
        return root instanceof IArchimateModel model ? model : null;
    }
}
