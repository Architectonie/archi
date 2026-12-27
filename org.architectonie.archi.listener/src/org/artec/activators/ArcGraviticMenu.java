package org.artec.activators;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.archi.model.layout.ArcAnimator;
import org.artec.archi.model.layout.ArcGraviticLayout;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.editor.commands.ArcCmdApplyGraviticResolve;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.soe.geom.Anchorage;
import org.soe.geom.Elasticity;
import org.soe.geom.GraviticNode;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IBounds;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelObject;

/**
 * FEAT_043 « Gravitic » — sous-menu « <b>Gravitic...</b> » du Menu Contextuel
 * sur entité : placement relatif de formes par moteur physique à ressorts.
 *
 * <p><b>Collecte transitive depuis n'importe quelle forme</b> (arbitrage
 * utilisateur) : « Resolve placement » peut être invoqué depuis
 * <b>n'importe quel DiagramObject</b> (simple forme ou grouping). La
 * collecte explore <b>transitivement</b> toutes les connexions diagramme
 * (BFS) : les formes flexibles ({@code @visual.pos.*}, FEAT_044) atteintes sont
 * résolues <b>ensemble comme un seul système physique</b>. Si une forme
 * atteinte est un conteneur, ses enfants flexibles sont inclus aussi.</p>
 *
 * <p><b>Undoable (Ctrl+Z)</b> : chaque résolution est poussée sur le
 * {@link CommandStack} de l'éditeur via
 * {@link ArcCmdApplyGraviticResolve} — {@code undo()} restaure les positions
 * d'origine de TOUTES les formes concernées, {@code redo()} ré-applique les
 * positions résolues. Fonctionne en mode immédiat ET animé.</p>
 *
 * <p><b>Élasticité par relations</b> : les relations entre formes deviennent
 * des liens élastiques ({@link org.soe.geom.ElasticLink}) — une relation est
 * <b>toujours élastique</b> ({@code @visual.elas.elas_r} avec valeur par défaut).
 * Deux formes reliées s'attirent, en compétition avec leur inertie
 * Visual.</p>
 *
 * <p><b>Contraintes de Confinement</b> : les bords d'un grouping résistent
 * aux débordements de ses enfants (repère relatif), avec priorité
 * <b>inférieure</b> à l'exclusion par collision.</p>
 *
 * <p><b>Animation</b> : « Resolve placement (animated) » anime le
 * déplacement progressif sur <b>1 seconde</b> via {@link ArcAnimationService}
 * — steps Iridium + {@code display.asyncExec}, easing ease-in-out cubique.
 * Une seule timeline synchronisée pour toutes les formes.</p>
 *
 * <p>Gated par {@link ArcFeatureId#FEAT_043_GRAVITIC}.</p>
 */
public final class ArcGraviticMenu {

    /** Id stable du sous-menu « Gravitic... ». */
    public static final String MENU_ID = "local.view.gravitic.menu";

    /** Id stable du sous-menu « Anchorage... » (modalité @visual.pos.anchorage). */
    public static final String ANCHORAGE_MENU_ID = "local.view.gravitic.anchorage.menu";

    private ArcGraviticMenu() {
    }

    /**
     * Remplit le sous-menu « Gravitic... » si un DiagramObject est sélectionné
     * et si FEAT_043 est active.
     */
    public static void fill(IMenuManager menu, IDiagramModelArchimateComponent selectedComponent) {
        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_043_GRAVITIC)) {
            return;
        }
        // Installe le mesureur de hauteur RÉELLE de titre (mesure UI via
        // syncExec) — sans lui la couche modèle replie sur l'estimation
        // headless qui sous-dimensionne le titre (recouvrement constaté IHM).
        ArcGraviticLayout.setTitleHeightProvider(ArcTitleHeightMeasurer.INSTANCE);
        if (!(selectedComponent instanceof IDiagramModelObject dmo)) {
            return;
        }
        MenuManager graviticMenu = new MenuManager(Messages.GraviticMenu_label, MENU_ID);

        // _____ Self-Repositioning : uniquement la forme sélectionnée _____
        Action selfAction = new Action(Messages.GraviticMenu_selfReposition_label) {
            @Override
            public void run() {
                resolveSelfPlacement(dmo, false);
            }
        };
        selfAction.setToolTipText(Messages.GraviticMenu_selfReposition_tooltip);
        graviticMenu.add(selfAction);

        Action selfAnimatedAction = new Action(Messages.GraviticMenu_selfRepositionAnimated_label) {
            @Override
            public void run() {
                resolveSelfPlacement(dmo, true);
            }
        };
        selfAnimatedAction.setToolTipText(Messages.GraviticMenu_selfRepositionAnimated_tooltip);
        graviticMenu.add(selfAnimatedAction);

        graviticMenu.add(new Separator());

        // _____ Content-Repositioning : tout le contenu éligible récursif _____
        // Visible uniquement si le DMO est un conteneur avec du contenu
        if (dmo instanceof com.archimatetool.model.IDiagramModelContainer c
                && !c.getChildren().isEmpty()) {
            Action contentAction = new Action(Messages.GraviticMenu_contentReposition_label) {
                @Override
                public void run() {
                    resolveContentPlacement(dmo, false);
                }
            };
            contentAction.setToolTipText(Messages.GraviticMenu_contentReposition_tooltip);
            graviticMenu.add(contentAction);

            Action contentAnimatedAction = new Action(Messages.GraviticMenu_contentRepositionAnimated_label) {
                @Override
                public void run() {
                    resolveContentPlacement(dmo, true);
                }
            };
            contentAnimatedAction.setToolTipText(Messages.GraviticMenu_contentRepositionAnimated_tooltip);
            graviticMenu.add(contentAnimatedAction);

            graviticMenu.add(new Separator());
        }

        // Freeze privileged position (confère l'aspect Visual)
        Action freezeAction = new Action(Messages.GraviticMenu_freeze_label) {
            @Override
            public void run() {
                ArcGraviticLayout.freezePrivilegedPosition(dmo);
            }
        };
        freezeAction.setToolTipText(Messages.GraviticMenu_freeze_tooltip);
        graviticMenu.add(freezeAction);

        graviticMenu.add(new Separator());

        // Elasticity presets (confèrent l'aspect Visual)
        addElasticityAction(graviticMenu, dmo, Elasticity.RIGID,
                Messages.GraviticMenu_elasRigid_label,
                Messages.GraviticMenu_elasRigid_tooltip);
        addElasticityAction(graviticMenu, dmo, Elasticity.DEFAULT,
                Messages.GraviticMenu_elasDefault_label,
                Messages.GraviticMenu_elasDefault_tooltip);
        addElasticityAction(graviticMenu, dmo, Elasticity.LOOSE,
                Messages.GraviticMenu_elasLoose_label,
                Messages.GraviticMenu_elasLoose_tooltip);

        graviticMenu.add(new Separator());

        // _____ Modalité d'ancrage (@visual.pos.anchorage) — FEAT_043/044 _____
        MenuManager anchorageMenu = new MenuManager(
                Messages.GraviticMenu_anchorage_label, ANCHORAGE_MENU_ID);
        addAnchorageAction(anchorageMenu, dmo, Anchorage.FREE,
                Messages.GraviticMenu_anchorageFree_label,
                Messages.GraviticMenu_anchorageFree_tooltip);
        addAnchorageAction(anchorageMenu, dmo, Anchorage.ELASTIC,
                Messages.GraviticMenu_anchorageElastic_label,
                Messages.GraviticMenu_anchorageElastic_tooltip);
        addAnchorageAction(anchorageMenu, dmo, Anchorage.HEAVY,
                Messages.GraviticMenu_anchorageHeavy_label,
                Messages.GraviticMenu_anchorageHeavy_tooltip);
        addAnchorageAction(anchorageMenu, dmo, Anchorage.FIXED,
                Messages.GraviticMenu_anchorageFixed_label,
                Messages.GraviticMenu_anchorageFixed_tooltip);

        // « Ancrer tout le contenu » — uniquement si conteneur avec enfants :
        // applique la modalité aux entités SANS position privilégiée (récursif)
        if (dmo instanceof com.archimatetool.model.IDiagramModelContainer c
                && !c.getChildren().isEmpty()) {
            anchorageMenu.add(new Separator());
            addAnchorageContentAction(anchorageMenu, dmo, Anchorage.HEAVY,
                    Messages.GraviticMenu_anchorageHeavyContent_label,
                    Messages.GraviticMenu_anchorageHeavyContent_tooltip);
            addAnchorageContentAction(anchorageMenu, dmo, Anchorage.FIXED,
                    Messages.GraviticMenu_anchorageFixedContent_label,
                    Messages.GraviticMenu_anchorageFixedContent_tooltip);
        }
        graviticMenu.add(anchorageMenu);

        menu.add(graviticMenu);
    }

    private static void addAnchorageAction(IMenuManager menu, IDiagramModelObject dmo,
            Anchorage anchorage, String label, String tooltip) {
        Action action = new Action(label) {
            @Override
            public void run() {
                ArcGraviticLayout.writeAnchorage(dmo, anchorage);
            }
        };
        action.setToolTipText(tooltip);
        menu.add(action);
    }

    private static void addAnchorageContentAction(IMenuManager menu,
            IDiagramModelObject container, Anchorage anchorage,
            String label, String tooltip) {
        Action action = new Action(label) {
            @Override
            public void run() {
                ArcGraviticLayout.writeAnchorageToContent(container, anchorage);
            }
        };
        action.setToolTipText(tooltip);
        menu.add(action);
    }

    private static void addElasticityAction(IMenuManager menu, IDiagramModelObject dmo,
            Elasticity elasticity, String label, String tooltip) {
        Action action = new Action(label) {
            @Override
            public void run() {
                ArcGraviticLayout.writeElasticity(dmo, elasticity);
            }
        };
        action.setToolTipText(tooltip);
        menu.add(action);
    }

    /**
     * <b>Self-Repositioning</b> — repositionne <b>uniquement</b> le DMO
     * sélectionné dans son container parent principal, <b>sans toucher au
     * reste</b>. Undoable via Ctrl+Z.
     *
     * @param dmo      le DiagramObject sélectionné
     * @param animated true pour une animation sur 1 seconde
     */
    static void resolveSelfPlacement(IDiagramModelObject dmo, boolean animated) {
        executeResolve(dmo, animated, ArcGraviticLayout::resolveSelf,
                "Self-Reposition");
    }

    /**
     * <b>Content-Repositioning</b> — repositionne <b>tout le contenu
     * éligible</b> (visuellement présenté) du conteneur de manière
     * <b>récursive</b>, <b>sans déplacer le conteneur lui-même</b>.
     * Undoable via Ctrl+Z.
     *
     * @param dmo      le conteneur (grouping) sélectionné
     * @param animated true pour une animation synchronisée sur 1 seconde
     */
    static void resolveContentPlacement(IDiagramModelObject dmo, boolean animated) {
        executeResolve(dmo, animated, ArcGraviticLayout::resolveContent,
                "Content-Reposition");
    }

    /**
     * Moteur commun d'exécution d'une résolution Gravitic (Self ou Content).
     *
     * @param dmo       le DMO source
     * @param animated  true pour animer
     * @param resolver  la fonction de résolution (resolveSelf ou resolveContent)
     * @param modeLabel le label du mode pour les logs
     */
    private static void executeResolve(
            IDiagramModelObject dmo,
            boolean animated,
            java.util.function.Function<IDiagramModelObject,
                    List<GraviticNode<IDiagramModelObject>>> resolver,
            String modeLabel) {

        final IDiagramModelObject sourceDmo = dmo;

        // 1. Capture des bounds d'origine AVANT résolution (pour l'undo).
        //    On capture large : le DMO source + son parent + ses frères
        //    (contexte de collision du Self) ou tout le contenu (Content).
        final Map<IDiagramModelObject, IBounds> originalBounds = new HashMap<>();
        captureBoundsRecursive(dmo, originalBounds);

        // CommandStack de l'éditeur (pour l'undo)
        final CommandStack commandStack = getCommandStack(sourceDmo);

        // 2. Résolution dans le pool Iridium
        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
            List<GraviticNode<IDiagramModelObject>> resolved = resolver.apply(dmo);

            if (resolved.isEmpty()) {
                org.eclipse.swt.widgets.Display.getDefault().asyncExec(() ->
                        System.out.println("[Gravitic:" + modeLabel
                                + "] rien à repositionner"));
                return;
            }

            // Capturer les positions courantes des nœuds résolus (pour l'animation)
            final List<GraviticNode<IDiagramModelObject>> currentPositions =
                    new ArrayList<>();
            for (GraviticNode<IDiagramModelObject> r : resolved) {
                currentPositions.add(ArcGraviticLayout.toNode(r.item()));
            }

            // Filtrer les nœuds qui ont réellement bougé
            List<GraviticNode<IDiagramModelObject>> moved = new ArrayList<>();
            List<GraviticNode<IDiagramModelObject>> movedCurrent = new ArrayList<>();
            for (int i = 0; i < resolved.size(); i++) {
                GraviticNode<IDiagramModelObject> r = resolved.get(i);
                GraviticNode<IDiagramModelObject> c = currentPositions.get(i);
                if (r.x() != c.x() || r.y() != c.y()) {
                    moved.add(r);
                    movedCurrent.add(c);
                }
            }

            // 3. Retour sur le thread UI
            org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
                ArcCmdApplyGraviticResolve command =
                        new ArcCmdApplyGraviticResolve(originalBounds, resolved);

                if (animated && !moved.isEmpty()) {
                    ArcAnimationService.animate(movedCurrent, moved, () -> {
                        pushToCommandStack(commandStack, command);
                        refreshContainer(sourceDmo);
                        System.out.println("[Gravitic:" + modeLabel
                                + "] animation terminée : " + moved.size()
                                + " forme(s) — undoable Ctrl+Z");
                    });
                } else {
                    pushToCommandStack(commandStack, command);
                    refreshContainer(sourceDmo);
                    System.out.println("[Gravitic:" + modeLabel + "] "
                            + moved.size() + " forme(s) déplacée(s)"
                            + " — undoable Ctrl+Z");
                }
            });
        });
    }

    /**
     * Capture les bounds d'origine de manière extensive pour l'undo :
     * le DMO + son parent + tous ses frères + récursivement les enfants.
     */
    private static void captureBoundsRecursive(
            IDiagramModelObject dmo,
            Map<IDiagramModelObject, IBounds> bounds) {
        if (dmo == null || bounds.containsKey(dmo)) {
            return;
        }
        if (dmo.getBounds() != null) {
            bounds.put(dmo, dmo.getBounds().getCopy());
        }
        // Parent
        Object parent = dmo.eContainer();
        if (parent instanceof IDiagramModelObject parentDmo) {
            captureBoundsRecursive(parentDmo, bounds);
            // Frères
            if (parent instanceof com.archimatetool.model.IDiagramModelContainer pc) {
                for (IDiagramModelObject sibling : pc.getChildren()) {
                    captureBoundsRecursive(sibling, bounds);
                }
            }
        }
        // Enfants (récursif)
        if (dmo instanceof com.archimatetool.model.IDiagramModelContainer c) {
            for (IDiagramModelObject child : c.getChildren()) {
                captureBoundsRecursive(child, bounds);
            }
        }
    }

    /**
     * Pousse la commande sur le CommandStack si disponible, sinon exécute
     * directement (fallback headless — pas d'undo dans ce cas).
     */
    private static void pushToCommandStack(CommandStack commandStack,
            ArcCmdApplyGraviticResolve command) {
        if (commandStack != null) {
            commandStack.execute(command);
        } else {
            // Fallback : pas de CommandStack (hors éditeur) — execution directe
            command.execute();
            System.out.println("[Gravitic] pas de CommandStack — undo non disponible");
        }
    }

    /** @return le CommandStack de l'éditeur pour ce DMO, ou null. */
    private static CommandStack getCommandStack(IDiagramModelObject dmo) {
        try {
            Object root = EcoreUtil.getRootContainer(dmo);
            if (root instanceof IArchimateModel model) {
                return ArcArchimateModelUtils.getCommandStack(model);
            }
        } catch (Throwable t) {
            // Ignoré — fallback géré par l'appelant
        }
        return null;
    }

    /**
     * Rafraîchit l'affichage après repositionnement.
     */
    private static void refreshContainer(IDiagramModelObject container) {
        try {
            org.eclipse.ui.IWorkbenchPage page = org.eclipse.ui.PlatformUI
                    .getWorkbench().getActiveWorkbenchWindow().getActivePage();
            if (page != null) {
                org.eclipse.ui.IEditorPart editor = page.getActiveEditor();
                if (editor != null) {
                    org.eclipse.gef.GraphicalViewer viewer = editor
                            .getAdapter(org.eclipse.gef.GraphicalViewer.class);
                    if (viewer != null) {
                        viewer.getControl().redraw();
                    }
                    editor.getSite().getShell().redraw();
                }
            }
        } catch (Throwable t) {
            System.out.println("[Gravitic] refresh visuel différé : " + t.getMessage());
        }
    }
}
