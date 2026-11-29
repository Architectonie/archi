package org.artec.archi.unused.archanet;

import org.artec.doma.ArcArchimateConceptUtils;
import org.artec.graph.base.IndexedGraph;
import org.artec.naming.abs.IArcNamespacedID;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateRelationship;
import java.util.*;

/**
 * Implémentation d'un graphe ArchiMate (ArchaNet) étendant IndexedGraph.
 */
public class ArchaNet extends IndexedGraph<IArchimateConcept, IArchimateRelationship> implements IArchaNet {

    // --- Constructeur ---
    public ArchaNet(IArcNamespacedID namespace) {
        super(namespace);
    }

    // --- Méthodes de IArchaNet ---

    @Override
    public Set<IArchimateConcept> getRootConcepts() {
        Set<IArchimateConcept> roots = new HashSet<>();
        for (IArchimateConcept node : vertexSet()) {
            if (getIncomingEdges(node).isEmpty()) {
                roots.add(node);
            }
        }
        return Collections.unmodifiableSet(roots);
    }

    @Override
    public Set<IArchimateConcept> getLeafConcepts() {
        Set<IArchimateConcept> leaves = new HashSet<>();
        for (IArchimateConcept node : vertexSet()) {
            if (getOutgoingEdges(node).isEmpty()) {
                leaves.add(node);
            }
        }
        return Collections.unmodifiableSet(leaves);
    }

    @Override
    public Set<IArchimateRelationship> getInheritanceRelationships() {
        Set<IArchimateRelationship> inheritanceEdges = new HashSet<>();
        for (IArchimateRelationship edge : edgeSet()) {
            if (ArcArchimateConceptUtils.isInheritanceRelationship(edge)) {
                inheritanceEdges.add(edge);
            }
        }
        return Collections.unmodifiableSet(inheritanceEdges);
    }

    @Override
    public Set<IArchimateRelationship> getAggregationRelationships() {
        Set<IArchimateRelationship> aggregationEdges = new HashSet<>();
        for (IArchimateRelationship edge : edgeSet()) {
            if (ArcArchimateConceptUtils.isAggregationRelationship(edge)) {
                aggregationEdges.add(edge);
            }
        }
        return Collections.unmodifiableSet(aggregationEdges);
    }

    @Override
    public Set<IArchimateRelationship> getCompositionRelationships() {
        Set<IArchimateRelationship> compositionEdges = new HashSet<>();
        for (IArchimateRelationship edge : edgeSet()) {
            if (ArcArchimateConceptUtils.isCompositionRelationship(edge)) {
                compositionEdges.add(edge);
            }
        }
        return Collections.unmodifiableSet(compositionEdges);
    }

    // --- Méthodes supplémentaires pour les relations "container" ---

    /**
     * Obtient toutes les relations de type "container" (héritage, agrégation, composition, réalisation).
     */
    public Set<IArchimateRelationship> getContainerRelationships() {
        Set<IArchimateRelationship> containerEdges = new HashSet<>();
        for (IArchimateRelationship edge : edgeSet()) {
            if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                containerEdges.add(edge);
            }
        }
        return Collections.unmodifiableSet(containerEdges);
    }

    // --- Méthodes pour les dépendances ---

    /**
     * Obtient les concepts parents d'un concept donné (via les relations de type "container").
     */
    public Set<IArchimateConcept> getParentConcepts(IArchimateConcept concept) {
        Set<IArchimateConcept> parents = new HashSet<>();
        for (IArchimateRelationship edge : getIncomingEdges(concept)) {
            if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                parents.add(edge.getSource());
            }
        }
        return Collections.unmodifiableSet(parents);
    }

    /**
     * Obtient les concepts enfants d'un concept donné (via les relations de type "container").
     */
    public Set<IArchimateConcept> getChildConcepts(IArchimateConcept concept) {
        Set<IArchimateConcept> children = new HashSet<>();
        for (IArchimateRelationship edge : getOutgoingEdges(concept)) {
            if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                children.add(edge.getTarget());
            }
        }
        return Collections.unmodifiableSet(children);
    }

    // --- Méthodes pour le tri topologique ---

    /**
     * Effectue un tri topologique des concepts en fonction des dépendances de type "container".
     */
    public List<IArchimateConcept> topologicalSort() {
        List<IArchimateConcept> sortedConcepts = new ArrayList<>();
        Set<IArchimateConcept> visited = new HashSet<>();
        Map<IArchimateConcept, Integer> inDegree = new HashMap<>();

        // Initialiser le degré entrant pour chaque node
        for (IArchimateConcept node : vertexSet()) {
            inDegree.put(node, (int) getIncomingEdges(node).stream()
                .filter(ArcArchimateConceptUtils::isContainerRelationship)
                .count());
        }

        // File d'attente pour les nodes sans dépendances entrantes
        Queue<IArchimateConcept> queue = new LinkedList<>();
        for (IArchimateConcept node : vertexSet()) {
            if (inDegree.get(node) == 0) {
                queue.add(node);
            }
        }

        // Traiter les nodes
        while (!queue.isEmpty()) {
            IArchimateConcept current = queue.poll();
            sortedConcepts.add(current);
            visited.add(current);

            // Réduire le degré entrant des voisins (uniquement pour les relations "container")
            for (IArchimateRelationship edge : getOutgoingEdges(current)) {
                if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                    IArchimateConcept target = edge.getTarget();
                    if (!visited.contains(target)) {
                        inDegree.put(target, inDegree.get(target) - 1);
                        if (inDegree.get(target) == 0) {
                            queue.add(target);
                        }
                    }
                }
            }
        }

        // Vérifier si le graphe contient des cycles
        if (sortedConcepts.size() != vertexSet().size()) {
            throw new IllegalStateException("Le graphe contient des cycles, impossible de faire un tri topologique.");
        }

        return Collections.unmodifiableList(sortedConcepts);
    }
}