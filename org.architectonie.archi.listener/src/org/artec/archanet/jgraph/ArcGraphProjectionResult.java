package org.artec.archanet.jgraph;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;

import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.naming.impl.ArcNamespacedID;
import org.jgrapht.Graph;

import java.util.*;


/**
 * Résultat de la projection du graphe, incluant le graphe, les métadonnées, et les informations de projection.
 */
public class ArcGraphProjectionResult {
    private final Graph<ArchimateVertex, ArchimateEdge> graph;
    private final ArcNamespacedID namespacedID;
    private final Set<IArchimateModel> models;
    private final Map<String, Integer> cardinalitiesByType;
    private final Set<String> projectionTypes; // On garde les labels pour l'affichage
    private final Set<IArchimateModelObject> projectedElements;

    public ArcGraphProjectionResult(
            Graph<ArchimateVertex, ArchimateEdge> graph,
            ArcNamespacedID namespacedID,
            Set<IArchimateModel> models,
            Map<String, Integer> cardinalitiesByType,
            Set<String> projectionTypes, // On stocke les labels des ProjectionType
            Set<IArchimateModelObject> projectedElements) {
        this.graph = Objects.requireNonNull(graph, "Graph cannot be null");
        this.namespacedID = Objects.requireNonNull(namespacedID, "NamespacedID cannot be null");
        this.models = Collections.unmodifiableSet(new HashSet<>(models));
        this.cardinalitiesByType = Collections.unmodifiableMap(new HashMap<>(cardinalitiesByType));
        this.projectionTypes = Collections.unmodifiableSet(new HashSet<>(projectionTypes));
        this.projectedElements = Collections.unmodifiableSet(new HashSet<>(projectedElements));
    }



    public ArcNamespacedID getNamespacedID() {
        return namespacedID;
    }

    public Set<IArchimateModel> getModels() {
        return models;
    }

    public Map<String, Integer> getCardinalitiesByType() {
        return cardinalitiesByType;
    }

    public Set<String> getProjectionTypes() {
        return projectionTypes;
    }

    public Set<IArchimateModelObject> getProjectedElements() {
        return projectedElements;
    }

    public void printSummary() {
        System.out.println("---------------------------------------------------");
        System.out.println("=== Résumé de la projection (namespace: " + namespacedID.getNamespace() +
                           ", id: " + namespacedID.getId() + ") ===");
        System.out.println("Nombre de modèles Archimate: " + models.size());
        System.out.println("Nombre de sommets dans le graphe: " + graph.vertexSet().size());
        System.out.println("Nombre d'arêtes dans le graphe: " + graph.edgeSet().size());
        System.out.println("Types de projection utilisés: " + String.join(", ", projectionTypes));
        System.out.println("Cardinalités par type:");
        cardinalitiesByType.forEach((type, count) ->
            System.out.println("  - " + type + ": " + count));
        System.out.println("---------------------------------------------------");
    }
}