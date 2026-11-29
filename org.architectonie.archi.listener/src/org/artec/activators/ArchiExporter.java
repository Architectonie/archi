package org.artec.activators;

import java.util.*;

import org.artec.doma.*;

import com.archimatetool.model.*;

public class ArchiExporter {
    public static String getStructuredOutput(IDiagramModelArchimateObject groupingObject) {
        return getStructuredOutput(groupingObject, true);
    }

    /**
     * Génère la sortie structurée avec option pour exclure le profil 'Default'
     * @param groupingObject L'objet grouping à analyser
     * @param excludeDefault Si true, exclut le profil 'Default' des relations
     */
    public static String getStructuredOutput(IDiagramModelArchimateObject groupingObject, boolean excludeDefault) {
        // Créer une collection des objets diagramme enfants
        Collection<IDiagramModelArchimateObject> diagramObjects = new ArrayList<>();
        for (IDiagramModelObject child : groupingObject.getChildren()) {
            if (child instanceof IDiagramModelArchimateObject) {
                diagramObjects.add((IDiagramModelArchimateObject) child);
            }
        }

        // Utiliser la nouvelle classe pour générer la sortie complète
        ArcDiagramProfileHierarchyAndRelation relationManager =
            new ArcDiagramProfileHierarchyAndRelation(diagramObjects, excludeDefault);

        return relationManager.getFullYamlOutput();
    }

    /**
     * Génère la sortie structurée complète incluant le profil 'Default'
     */
    public static String getFullStructuredOutput(IDiagramModelArchimateObject groupingObject) {
        return getStructuredOutput(groupingObject, false);
    }
}