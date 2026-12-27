package org.artec.activators;

import org.artec.archi.model.layout.ArcTitleHeightProvider;
import org.eclipse.draw2d.FigureUtilities;
import org.eclipse.draw2d.IFigure;
import org.eclipse.gef.GraphicalEditPart;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.swt.graphics.Font;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;

import com.archimatetool.model.IDiagramModelObject;

/**
 * Mesure la hauteur <b>réelle</b> du titre d'un grouping depuis sa figure
 * (métriques de police réelles via {@link FigureUtilities}) — FEAT_043
 * « Gravitic » (extension « Zone de Placement Possible »).
 *
 * <p><b>Pourquoi</b> : l'estimation headless (ratio caractères) ne colle pas
 * au rendu réel → les entités recouvraient le titre. Cette mesure utilise la
 * <b>vraie font</b> de la figure pour un dimensionnement fidèle.</p>
 *
 * <p><b>Threading</b> : la résolution Gravitic tourne sur le pool
 * <b>Iridium</b> (thread de fond), mais {@code FigureUtilities} et les
 * figures SWT exigent le <b>thread UI</b>. La mesure est donc déléguée au
 * thread UI via {@link Display#syncExec} (l'UI est libre après le dispatch
 * Iridium → pas de deadlock). Défensif : retourne {@code -1} en cas d'échec
 * → la couche modèle replie sur l'estimation headless.</p>
 */
public final class ArcTitleHeightMeasurer implements ArcTitleHeightProvider {

    /** Instance unique (stateless). */
    public static final ArcTitleHeightMeasurer INSTANCE = new ArcTitleHeightMeasurer();

    /** Marge horizontale totale du texte dans la figure (gauche+droite, px). */
    private static final int HORIZONTAL_MARGIN = 24;

    /** Padding vertical total du titre (haut+bas, px). */
    private static final int VERTICAL_PADDING = 8;

    private ArcTitleHeightMeasurer() {
    }

    @Override
    public int titleHeightOf(IDiagramModelObject groupingDmo) {
        if (groupingDmo == null) {
            return -1;
        }
        final int[] result = {-1};
        try {
            Display display = Display.getDefault();
            if (display == null || display.isDisposed()) {
                return -1;
            }
            // Mesure sur le thread UI (FigureUtilities/figures l'exigent)
            display.syncExec(() -> result[0] = measureOnUiThread(groupingDmo));
        } catch (Throwable t) {
            return -1; // repli estimation
        }
        return result[0];
    }

    /** Mesure effective — appelée sur le thread UI via syncExec. */
    private int measureOnUiThread(IDiagramModelObject groupingDmo) {
        try {
            String title = groupingDmo.getName();
            if (title == null || title.isBlank()) {
                return 0; // pas de titre → aucune réservation
            }
            IFigure figure = findFigure(groupingDmo);
            if (figure == null) {
                return -1;
            }
            Font font = figure.getFont();
            if (font == null) {
                return -1;
            }
            // Largeur réelle du texte sur une ligne (métriques réelles)
            int textWidth = FigureUtilities.getTextExtents(title, font).width;
            int fontHeight = FigureUtilities.getFontMetrics(font).getHeight();
            int figureWidth = figure.getBounds().width;
            int availWidth = Math.max(1, figureWidth - HORIZONTAL_MARGIN);
            // Nombre de lignes wrapées (approximation par ratio réel)
            int lines = Math.max(1, (int) Math.ceil((double) textWidth / availWidth));
            return lines * fontHeight + VERTICAL_PADDING;
        } catch (Throwable t) {
            return -1; // repli estimation
        }
    }

    /** @return la figure du DMO via l'éditeur actif, ou null (thread UI). */
    private static IFigure findFigure(IDiagramModelObject dmo) {
        try {
            IWorkbenchPage page = PlatformUI.getWorkbench()
                    .getActiveWorkbenchWindow().getActivePage();
            if (page == null) {
                return null;
            }
            IEditorPart editor = page.getActiveEditor();
            if (editor == null) {
                return null;
            }
            GraphicalViewer viewer = editor.getAdapter(GraphicalViewer.class);
            if (viewer == null) {
                return null;
            }
            Object ep = viewer.getEditPartRegistry().get(dmo);
            if (ep instanceof GraphicalEditPart editPart) {
                return editPart.getFigure();
            }
        } catch (Throwable t) {
            // ignoré → null
        }
        return null;
    }
}
