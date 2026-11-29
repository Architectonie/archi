package org.artec.archi.unused.archanet;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateRelationship;
import java.util.*;

import org.artec.naming.impl.ArcNamespacedID;



public class ArchaNetUtil {
    private static final ArchaNetRegistry registry = ArchaNetRegistry.getInstance();

    // Créer un graphe "archi-base" (structurel)
    public static IArchaNet createBaseGraph(Set<IArchimateConcept> concepts, Set<IArchimateRelationship> relationships) {
        IArchaNet graph = new ArchaNet(new ArcNamespacedID("archi","archi-env"));
        for (IArchimateConcept concept : concepts) {
            graph.addVertex(concept);
        }
        for (IArchimateRelationship relationship : relationships) {
            graph.addEdge(
                relationship.getSource(),
                relationship.getTarget(),
                relationship
            );
        }
        registry.registerGraph("archi-base", graph);
        return graph;
    }

    // Créer un graphe "archi-env" (avec directions et ascendances)
    public static IArchaNet createEnvGraph(IArchaNet baseGraph) {
        IArchaNet envGraph = new ArchaNet(new ArcNamespacedID("archi","archi-env"));
        // Copier les nodes et edges du graphe de base
        for (IArchimateConcept node : baseGraph.vertexSet()) {
            envGraph.addVertex(node);
        }
        for (IArchimateRelationship edge : baseGraph.edgeSet()) {
            envGraph.addEdge(
                edge.getSource(),
                edge.getTarget(),
                edge
            );
        }
        // Ajouter des métadonnées pour les directions (ex: héritage = A > B)
        // ...
        registry.registerGraph("archi-env", envGraph);
        return envGraph;
    }

    // Obtenir un graphe par namespace
    public static IArchaNet getGraph(String namespace) {
        return registry.getGraph(namespace);
    }
}