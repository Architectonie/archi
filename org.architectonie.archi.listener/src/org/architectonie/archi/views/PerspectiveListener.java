package org.architectonie.archi.views;

import org.eclipse.ui.IPerspectiveDescriptor;
import org.eclipse.ui.IPerspectiveListener;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;



public class PerspectiveListener  implements IPerspectiveListener {
    @Override
    public void perspectiveActivated(IWorkbenchPage page, IPerspectiveDescriptor perspective) {
        // Vérifier si la perspective activée est la perspective standard (par exemple, "org.eclipse.ui.resourcePerspective")
        if ("org.eclipse.ui.resourcePerspective".equals(perspective.getId())) {
            // Ajouter votre vue à la perspective
            if (page.findView("com.example.archi.views.SimpleView") == null) {
                try {
					page.showView("com.example.archi.views.SimpleView", null, IWorkbenchPage.VIEW_ACTIVATE);
				} catch (PartInitException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
            }
        }
    }

    @Override
    public void perspectiveChanged(IWorkbenchPage page, IPerspectiveDescriptor perspective, String changeId) {
        // Non utilisé ici
    }
}