package org.artec.editor.diagram;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.eclipse.gef.dnd.TemplateTransfer;
import org.eclipse.jface.util.TransferDropTargetListener;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetEvent;
import org.eclipse.swt.dnd.Transfer;

/** Ouvre un nouvel éditeur ArcModel lors d'un drop, sans CreateRequest ni objet de diagramme. */
public class ArcModelCreationDropTargetListener implements TransferDropTargetListener {

    private static final Log LOGGER = ArcPluginLogger.getLogger(ArcModelCreationDropTargetListener.class);

    @Override
    public Transfer getTransfer() {
        return TemplateTransfer.getInstance();
    }

    @Override
    public boolean isEnabled(DropTargetEvent event) {
        if (!isArcModelDrag()) {
            return false;
        }
        event.detail = DND.DROP_COPY;
        return true;
    }

    @Override
    public void dragEnter(DropTargetEvent event) {
        updateDropDetail(event);
    }

    @Override
    public void dragOver(DropTargetEvent event) {
        updateDropDetail(event);
    }

    @Override
    public void dragOperationChanged(DropTargetEvent event) {
        updateDropDetail(event);
    }

    @Override
    public void dropAccept(DropTargetEvent event) {
        updateDropDetail(event);
    }

    @Override
    public void drop(DropTargetEvent event) {
        if (!isArcModelDrag()) {
            event.detail = DND.DROP_NONE;
            return;
        }

        try {
            newCreationAction().run();
            event.detail = DND.DROP_COPY;
        } catch (RuntimeException ex) {
            LOGGER.error("[Palette] Échec du drop de l'ArcModel", ex);
            event.detail = DND.DROP_NONE;
        }
    }

    @Override
    public void dragLeave(DropTargetEvent event) {
        // Aucun feedback GEF n'est installé par ce listener dédié.
    }

    /** Même action UI que l'outil de clic : création puis ouverture du diagramme. */
    protected Runnable newCreationAction() {
        return () -> ArcArchimateViewUtils.createANewModel_andUI_it();
    }

    private static boolean isArcModelDrag() {
        return ArcModelCreationToolEntry.isArcModelTemplate(TemplateTransfer.getInstance().getTemplate());
    }

    private static void updateDropDetail(DropTargetEvent event) {
        event.detail = isArcModelDrag() ? DND.DROP_COPY : DND.DROP_NONE;
    }
}
