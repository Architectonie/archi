package org.artec.doma;

import java.util.*;
import java.util.stream.Collectors;

import com.archimatetool.model.*;

/**
 * Gère la hiérarchie et les relations entre objets diagramme Archimate portant un profil.
 * Se concentre sur les relations "inter-profils" en tenant compte des positions visuelles.
 */
public class ArcDiagramProfileHierarchyAndRelation {
    private final ArcProfileHierarchyAndRelation profileRelationManager;
    private final Collection<IDiagramModelArchimateObject> diagramObjects;

    /**
     * Constructeur par défaut (exclut le profil 'Default')
     */
    public ArcDiagramProfileHierarchyAndRelation(Collection<IDiagramModelArchimateObject> diagramObjects) {
        this(diagramObjects, true);
    }

    /**
     * Constructeur avec option pour exclure le profil 'Default'
     * @param excludeDefaultProfile Si true, exclut le profil 'Default' des relations
     */
    public ArcDiagramProfileHierarchyAndRelation(Collection<IDiagramModelArchimateObject> diagramObjects,
                                                   boolean excludeDefaultProfile) {
        this.diagramObjects = diagramObjects;
        this.profileRelationManager = buildProfileRelationManager(excludeDefaultProfile);
    }

    private ArcProfileHierarchyAndRelation buildProfileRelationManager(boolean excludeDefaultProfile) {
        Collection<IArchimateElement> elements = new ArrayList<>();
        Collection<IArchimateRelationship> relationships = new ArrayList<>();

        for (IDiagramModelArchimateObject obj : diagramObjects) {
            IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(obj);
            if (element != null) {
                elements.add(element);
                relationships.addAll(element.getSourceRelationships());
                relationships.addAll(element.getTargetRelationships());
            }
        }

        return new ArcProfileHierarchyAndRelation(elements, relationships, excludeDefaultProfile);
    }

    /**
     * Génère la sortie YAML complète en excluant le profil 'Default' (par défaut)
     */
    public String getFullYamlOutput() {
        return getFullYamlOutput(true);
    }

    /**
     * Génère la sortie YAML complète avec option pour inclure/exclure le profil 'Default'
     * @param excludeDefault Si true, exclut le profil 'Default'
     */
    public String getFullYamlOutput(boolean excludeDefault) {
        // Si le gestionnaire actuel a déjà l'option souhaitée, l'utiliser
        if (excludeDefault == profileRelationManager.excludeDefaultProfile) {
            return getFormattedOutput();
        }
        // Sinon, créer un nouveau gestionnaire avec l'option souhaitée
        else {
            ArcProfileHierarchyAndRelation tempManager = new ArcProfileHierarchyAndRelation(
                profileRelationManager.profileElements.values().stream().flatMap(List::stream).collect(Collectors.toList()),
                profileRelationManager.getAllRelationships(),
                excludeDefault
            );
            return formatOutputFromManager(tempManager);
        }
    }

    // Méthode privée pour formater la sortie à partir d'un gestionnaire donné
    private String getFormattedOutput() {
        return formatOutputFromManager(profileRelationManager);
    }

    // Méthode privée pour formater la sortie à partir d'un gestionnaire donné
    private String formatOutputFromManager(ArcProfileHierarchyAndRelation manager) {
        StringBuilder output = new StringBuilder("=== Contenu Visuel du Grouping ===\n");

        // Ajouter la hiérarchie des profils avec tri visuel
        for (String profile : manager.profileElements.keySet()) {
            output.append("Ensemble de [").append(profile).append("]:\n");

            // Trier les objets diagramme selon leur position visuelle
            List<IDiagramModelArchimateObject> sortedObjects = new ArrayList<>();
            for (IArchimateElement element : manager.profileElements.get(profile)) {
                for (IDiagramModelArchimateObject obj : diagramObjects) {
                    if (ArcDiagramModelArchimateObjectUtils.getArchimateElement(obj) == element) {
                        sortedObjects.add(obj);
                        break;
                    }
                }
            }

            // Trier avec le comparateur visuel
            sortedObjects.sort(new ArcDiagramModelArchimateObjectComparator(
                diagramObjects,
                manager.profileElements.get(profile),
                manager.getAllRelationships()
            ));

            for (IDiagramModelArchimateObject obj : sortedObjects) {
                IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(obj);
                List<String> specializations = ArcElementUtils.getSpecializationNames(element);
                String elementName = element.getName();

                if (!specializations.isEmpty()) {
                    elementName = "[" + String.join(", ", specializations) + "] : " + elementName;
                }

                output.append("  - ").append(elementName).append("\n");
            }

            output.append("\n");
        }

        // Ajouter les relations inter-profils
        output.append(manager.getRelationsYamlOutput());

        return output.toString();
    }
}