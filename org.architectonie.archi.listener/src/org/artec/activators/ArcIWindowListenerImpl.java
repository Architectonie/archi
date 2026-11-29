package org.artec.activators;


import org.apache.commons.logging.Log;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbenchWindow;


public class ArcIWindowListenerImpl implements IWindowListener {

	private static Log logger = ArcPluginLogger.getLogger(ArcIWindowListenerImpl.class);
	
	
    @Override
    public void windowOpened(IWorkbenchWindow window) {
        // Ce code est exécuté après la création de la fenêtre, mais avant l'initialisation des vues
    	logger.info("Window opened : " + window.getShell().getText());

    	ArcViewPartRegister.registerPartListener(window);
    	//setupMenus((WorkbenchWindow)window);
    	

    }

    @Override
    public void windowClosed(IWorkbenchWindow window) {
        ArcViewPartRegister.unregisterPartListener();
    }

    @Override
    public void windowActivated(IWorkbenchWindow window) {
       	logger.info("Window activated : " + window.getShell().getText());
    }

    @Override
    public void windowDeactivated(IWorkbenchWindow window) {
        // Optionnel : Réagir à la désactivation de la fenêtre
    }

//    @SuppressWarnings("restriction")
//	private void setupMenus(WorkbenchWindow window) {
//        // Ajouter ici la logique pour configurer vos menus
//        MenuManager vboMenu = new MenuManager("VBO", "org.architectonie.archi.menu.vbo");
//        MenuManager vboManageViewsMenu = new MenuManager("Gérer les Vues", "org.architectonie.archi.menu.vbo.manageViews");
//        vboManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//        vboMenu.add(vboManageViewsMenu);
//
//        MenuManager myViewMenu = new MenuManager("MyViews", "org.architectonie.archi.menu.myViews");
//        MenuManager myViewManageViewsMenu = new MenuManager("Gérer les Vues", "org.architectonie.archi.menu.myViews.manageViews");
//        myViewManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//        myViewMenu.add(myViewManageViewsMenu);
//
//        // Ajouter les menus à la barre de menu de la fenêtre
//        window.getMenuBarManager().add(vboMenu);
//        window.getMenuBarManager().add(myViewMenu);
//
//        // Mettre à jour la barre de menu
//        window.getMenuBarManager().update(true);
//    }
}
