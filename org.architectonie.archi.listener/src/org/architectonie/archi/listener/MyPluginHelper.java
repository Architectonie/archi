package org.architectonie.archi.listener;

import org.eclipse.ui.IWorkbenchWindow;

import com.archimatetool.editor.model.IEditorModelManager;

public class MyPluginHelper {

	static final String MY_RCP_LISTENER = "My RCP Listener - ";
	static final String _BAR__ = "______________________________________________________________________________________";

    public static IEditorModelManager getModelManager(IWorkbenchWindow window) throws Exception {
        // Implémentez ici la logique pour obtenir le modelManager
        // Exemple :
        // return (IEditorModelManager) window.getService(IEditorModelManager.class);
    	IEditorModelManager mm = (IEditorModelManager) window.getService(IEditorModelManager.class);
    	if (mm == null) {
    		throw new Exception("Getting the active model was impossible...");
    	}
    	return mm;
    }
    

}
