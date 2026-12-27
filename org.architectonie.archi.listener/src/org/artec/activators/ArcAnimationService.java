package org.artec.activators;

import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import org.artec.archi.model.layout.ArcAnimator;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.soe.geom.AnimationTimeline;
import org.soe.geom.GraviticNode;

import com.archimatetool.model.IDiagramModelObject;

/**
 * FEAT_043 « Gravitic » (extension « Animation ») — **service d'orchestration
 * de l'animation progressive** de DiagramObjects.
 *
 * <p>Anime le déplacement de formes de leurs positions courantes vers leurs
 * positions cibles (résultat Gravitic) sur <b>1 seconde</b>, step by step :</p>
 *
 * <ol>
 *   <li>Un thread du pool <b>Iridium</b> exécute la boucle d'animation ;</li>
 *   <li>À chaque step : calcul des positions interpolées
 *       ({@link AnimationTimeline}) → {@code display.asyncExec} pour
 *       l'application UI → {@code Thread.sleep(stepIntervalMs)} ;</li>
 *   <li>Au dernier step : positions finales appliquées + refresh.</li>
 * </ol>
 *
 * <p><b>Threading</b> : le calcul et le timing sont sur le thread Iridium ;
 * seule l'application des positions (setBounds EMF) est sur le thread UI.
 * Un {@link AtomicBoolean} permet d'annuler une animation en cours.</p>
 */
public final class ArcAnimationService {

    private static final AtomicBoolean animationRunning = new AtomicBoolean(false);

    private ArcAnimationService() {
    }

    /** @return true si une animation est en cours. */
    public static boolean isAnimationRunning() {
        return animationRunning.get();
    }

    /**
     * Annule l'animation en cours (le thread Iridium s'arrêtera au prochain
     * step). Sans effet si aucune animation ne tourne.
     */
    public static void cancelAnimation() {
        animationRunning.set(false);
    }

    /**
     * Anime le déplacement des DiagramObjects de leurs positions courantes
     * vers les positions cibles, sur la durée et avec l'easing par défaut
     * (1 s, 30 steps, ease-in-out cubique).
     *
     * @param currentPositions positions de départ (nœuds capturés avant résolution)
     * @param targetPositions  positions d'arrivée (nœuds résolus par Gravitic)
     * @param onComplete       callback exécuté sur le thread UI à la fin
     *                         (peut être null)
     * @return true si l'animation a été lancée, false si une autre tournait déjà
     */
    public static boolean animate(
            List<GraviticNode<IDiagramModelObject>> currentPositions,
            List<GraviticNode<IDiagramModelObject>> targetPositions,
            Runnable onComplete) {
        return animate(currentPositions, targetPositions,
                ArcAnimator.DEFAULT_DURATION_MS,
                ArcAnimator.DEFAULT_STEPS,
                ArcAnimator.DEFAULT_EASING,
                onComplete);
    }

    /**
     * Anime le déplacement avec paramètres personnalisés.
     *
     * @param currentPositions positions de départ
     * @param targetPositions  positions d'arrivée
     * @param durationMs       durée totale (ms)
     * @param steps            nombre de steps
     * @param easing           fonction d'easing
     * @param onComplete       callback UI de fin (peut être null)
     * @return true si lancée, false si une animation tournait déjà
     */
    public static boolean animate(
            List<GraviticNode<IDiagramModelObject>> currentPositions,
            List<GraviticNode<IDiagramModelObject>> targetPositions,
            long durationMs, int steps,
            org.soe.geom.EasingFunction easing,
            Runnable onComplete) {
        if (!animationRunning.compareAndSet(false, true)) {
            System.out.println("[Animation] une animation est déjà en cours — ignorée");
            return false;
        }

        AnimationTimeline<IDiagramModelObject> timeline =
                ArcAnimator.timeline(currentPositions, targetPositions,
                        durationMs, steps, easing);

        long intervalMs = timeline.stepIntervalMs();
        int totalSteps = timeline.totalSteps();

        // Boucle d'animation sur le thread Iridium
        ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
            try {
                for (int step = 0; step <= totalSteps; step++) {
                    if (!animationRunning.get()) {
                        System.out.println("[Animation] annulée au step " + step);
                        return;
                    }
                    final int currentStep = step;
                    // Application UI sur le thread SWT
                    org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
                        if (animationRunning.get()) {
                            ArcAnimator.applyStep(timeline, currentStep);
                        }
                    });
                    // Attente avant le prochain step (sauf au dernier)
                    if (step < totalSteps) {
                        try {
                            Thread.sleep(intervalMs);
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            return;
                        }
                    }
                }
                // Fin : callback UI
                if (onComplete != null) {
                    org.eclipse.swt.widgets.Display.getDefault().asyncExec(onComplete);
                }
                System.out.println("[Animation] terminée (" + totalSteps
                        + " steps, " + durationMs + " ms)");
            } finally {
                animationRunning.set(false);
            }
        });
        return true;
    }
}
