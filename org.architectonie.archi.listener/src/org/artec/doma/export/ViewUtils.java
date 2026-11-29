package org.artec.doma.export;

import org.eclipse.draw2d.geometry.Rectangle;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IBounds;

/**
 * Utilitaire pour manipuler les informations visuelles des éléments ArchiMate.
 */
public class ViewUtils {

    /**
     * Récupère les bounds (position et taille) d'un élément du diagramme.
     * @param object Élément du diagramme (IArchimateConcept ou IDiagramModelObject).
     * @return Rectangle représentant les bounds de l'élément.
     */
    public static Rectangle getBounds(Object object) {
        if (object instanceof IDiagramModelObject) {
            IBounds bounds = ((IDiagramModelObject) object).getBounds();
            return getBounds(bounds);
        }
        // Gestion d'erreur si l'objet n'est pas un élément visuel
        throw new IllegalArgumentException("L'objet n'est pas un élément visuel valide : " + object);
    }
    
    /**
     * 
     * @param bounds
     * @return
     */
    public static Rectangle getBounds(IBounds bounds) {
            return new Rectangle(bounds.getX(), bounds.getY(), bounds.getWidth(), bounds.getHeight());
    }
}