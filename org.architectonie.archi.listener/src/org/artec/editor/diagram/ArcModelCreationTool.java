package org.artec.editor.diagram;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.eclipse.gef.SharedCursors;
import org.eclipse.gef.tools.AbstractTool;

/**
 * Crée un modèle racine ArcModel puis ouvre son éditeur, sans en faire un objet de diagramme GEF.
 * Le clic dans le diagramme sert uniquement de déclencheur : aucune CreateRequest n'est créée.
 */
public class ArcModelCreationTool extends AbstractTool {

    private static final Log LOGGER = ArcPluginLogger.getLogger(ArcModelCreationTool.class);

    /**
     * Numéro du bouton gauche dans {@code MouseEvent.button}. Ne pas utiliser
     * {@code SWT.BUTTON1} : cette constante est un masque de {@code stateMask}
     * (1 &lt;&lt; 19), pas la valeur transmise à {@link #handleButtonUp(int)}.
     */
    private static final int MOUSE_BUTTON_LEFT = 1;

    @Override
    public void activate() {
        super.activate();
        setDefaultCursor(SharedCursors.CURSOR_TREE_ADD);
        // Pas de disabledCursor : currentCommand reste null sans CreationTool et
        // AbstractTool utilise alors le curseur par défaut au lieu d'afficher « interdit ».
    }

    @Override
    protected String getCommandName() {
        return ArcModel.MSG_CREATE_TOOLTIPS;
    }

    @Override
    protected boolean handleButtonUp(int button) {
        if (button != MOUSE_BUTTON_LEFT || !isInState(STATE_INITIAL)) {
            return false;
        }

        try {
            newCreationAction().run();
        } catch (RuntimeException ex) {
            LOGGER.error("[Palette] Échec de la création de l'ArcModel", ex);
        } finally {
            setState(STATE_TERMINAL);
            handleFinished();
        }
        return true;
    }

    /** Action existante qui crée le modèle et ouvre son diagramme par défaut. */
    protected Runnable newCreationAction() {
        return () -> ArcArchimateViewUtils.createANewModel_andUI_it();
    }
}
