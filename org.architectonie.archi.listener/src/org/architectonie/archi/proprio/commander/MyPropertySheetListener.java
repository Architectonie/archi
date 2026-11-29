package org.architectonie.archi.proprio.commander;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.views.properties.PropertySheet;

public class MyPropertySheetListener implements IPartListener {

	private static Log logger = ArcPluginLogger.getLogger(MyPropertySheetListener.class);
	
    @Override
    public void partOpened(IWorkbenchPart part) {
        if (part instanceof PropertySheet) {
            logger.info("Vue de propriétés ouverte : " + part.getTitle());
            // Ajoutez ici votre logique pour intercepter l'ajout de UserPropertiesSection
            
            // new MyUserPropertiesExtension().extends_createActionsAndToolbar(part);
        }
    }

    @Override
    public void partClosed(IWorkbenchPart part) {
        // Optionnel : Réagir à la fermeture de la vue de propriétés
    }

    @Override
    public void partActivated(IWorkbenchPart part) {
        // Optionnel : Réagir à l'activation de la vue de propriétés
    }

    @Override
    public void partDeactivated(IWorkbenchPart part) {
        // Optionnel : Réagir à la désactivation de la vue de propriétés
    }

    @Override
    public void partBroughtToTop(IWorkbenchPart part) {
        // Optionnel : Réagir quand la vue de propriétés est mise au premier plan
    }
}