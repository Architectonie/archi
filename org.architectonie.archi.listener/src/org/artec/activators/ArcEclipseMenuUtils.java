package org.artec.activators;

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

public class ArcEclipseMenuUtils {

	public static MenuManager searchInMenuManager(IMenuManager manager, String targetId) {
	    if (manager instanceof MenuManager) {
	        MenuManager menuManager = (MenuManager) manager;
	        if (targetId.equals(menuManager.getId())) {
	            return menuManager;
	        }
	    }
	    // Parcourir les sous-menus
	    for (IContributionItem subMenu : manager.getItems()) {
	        MenuManager found = searchInMenuManager(subMenu, targetId);
	        if (found != null) {
	            return found;
	        }
	    }
	    return null;
	}

	private static MenuManager searchInMenuManager(IContributionItem subMenu, String targetId) {
	    // Vérifier si l'élément est un MenuManager
	    if (subMenu instanceof MenuManager) {
	        MenuManager menuManager = (MenuManager) subMenu;
	        // Vérifier si l'ID correspond
	        if (targetId.equals(menuManager.getId())) {
	            return menuManager;
	        }
	        // Sinon, parcourir récursivement ses sous-menus
	        for (IContributionItem item : menuManager.getItems()) {
	            MenuManager found = searchInMenuManager(item, targetId);
	            if (found != null) {
	                return found;
	            }
	        }
	    }
	    // Retourner null si rien n'est trouvé
	    return null;
	}
}
