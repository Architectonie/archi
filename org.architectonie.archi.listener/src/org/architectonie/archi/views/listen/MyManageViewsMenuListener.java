package org.architectonie.archi.views.listen;

import java.util.List;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.IViewDescriptor;

public class MyManageViewsMenuListener implements IMenuListener {

	private static Log logger = ArcPluginLogger.getLogger(MyManageViewsMenuListener.class);

	@Override
    public void menuAboutToShow(IMenuManager manager) {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();

        if (window == null) {
            logger.error("No Active Window when trying and add dynamic nenu.");
        }
        else {
        	IWorkbenchPage page = window.getActivePage();
            manager.removeAll(); // le registre central remplace les commandes statiques de secours
            List<IViewDescriptor> views = ViewRegistryUtils.getManagedViews();
            if (views.isEmpty()) {
				logger.warn("No View to register.");
            }
            else {
            	logger.info("There is some view to registre (nb=" + views.size() + ").");
	            for (IViewDescriptor view : views) {
	                manager.add(new ToggleViewAction(page, view));
	            }
            }
            // Lot B : la voie « menu natif persistant » (event.doit=false) s'est révélée inefficace
            // avec les items JFace — remplacée par la vue « Managed Views » à checkboxes (lot B2).
        }
    }
}
