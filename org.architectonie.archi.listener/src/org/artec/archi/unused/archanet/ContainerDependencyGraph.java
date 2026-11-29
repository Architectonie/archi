package org.artec.archi.unused.archanet;


import org.artec.doma.ArcArchimateConceptUtils;
import org.artec.naming.impl.ArcNamespacedID;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateRelationship;
import java.util.*;

/**
 * Graphe spécialisé pour les dépendances de type "container" (héritage, agrégation, composition, réalisation).
 * Utilisé pour la résolution de variables en tenant compte des dépendances structurelles entre concepts Archimate.
 */
public class ContainerDependencyGraph extends ArchaNet {

    // --- Constructeur ---
    public ContainerDependencyGraph() {
        super(new ArcNamespacedID("dependency","container"));
    }

    // --- Méthodes pour ajouter des relations de type "container" ---

    /**
     * Ajoute une relation de type "container" au graphe.
     * @param source Le concept source.
     * @param target Le concept cible.
     * @param relationship La relation à ajouter (doit être de type "container").
     * @throws IllegalArgumentException Si la relation n'est pas de type "container".
     */
    public void addContainerRelationship(IArchimateConcept source, IArchimateConcept target, IArchimateRelationship relationship) {
        if (!ArcArchimateConceptUtils.isContainerRelationship(relationship)) {
            throw new IllegalArgumentException("La relation doit être de type 'container' (héritage, agrégation, composition, réalisation).");
        }
        addEdge(source, target, relationship);
    }

    // --- Méthodes pour obtenir les dépendances ---

    /**
     * Obtient les concepts parents d'un concept donné (via les relations de type "container").
     * @param concept Le concept pour lequel obtenir les parents.
     * @return Un set non modifiable des concepts parents.
     */
    @Override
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
     * @param concept Le concept pour lequel obtenir les enfants.
     * @return Un set non modifiable des concepts enfants.
     */
    @Override
    public Set<IArchimateConcept> getChildConcepts(IArchimateConcept concept) {
        Set<IArchimateConcept> children = new HashSet<>();
        for (IArchimateRelationship edge : getOutgoingEdges(concept)) {
            if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                children.add(edge.getTarget());
            }
        }
        return Collections.unmodifiableSet(children);
    }

    // --- Méthodes pour le tri topologique des dépendances ---

    /**
     * Effectue un tri topologique des concepts en fonction des dépendances de type "container".
     * Utilise l'algorithme de Kahn pour garantir un ordre valide.
     * @return Une liste ordonnée des concepts, ou lève une exception si le graphe contient des cycles.
     * @throws IllegalStateException Si le graphe contient des cycles.
     */
    @Override
    public List<IArchimateConcept> topologicalSort() {
        List<IArchimateConcept> sortedConcepts = new ArrayList<>();
        Set<IArchimateConcept> visited = new HashSet<>();
        Map<IArchimateConcept, Integer> inDegree = new HashMap<>();

        // Initialiser le degré entrant pour chaque node (uniquement pour les relations "container")
        for (IArchimateConcept node : vertexSet()) {
            inDegree.put(node, 0);
        }
        for (IArchimateRelationship edge : edgeSet()) {
            if (ArcArchimateConceptUtils.isContainerRelationship(edge)) {
                IArchimateConcept target = edge.getTarget();
                inDegree.put(target, inDegree.get(target) + 1);
            }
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
            throw new IllegalStateException("Le graphe contient des cycles. Impossible de résoudre les dépendances.");
        }

        return Collections.unmodifiableList(sortedConcepts);
    }

    // --- Méthodes utilitaires pour la résolution de variables ---

    /**
     * Résout l'ordre de dépendance pour un concept donné, en remontant les dépendances de type "container".
     * @param concept Le concept de départ.
     * @return Une liste ordonnée des concepts, du plus dépendant au moins dépendant.
     */
    public List<IArchimateConcept> resolveDependencyOrder(IArchimateConcept concept) {
        List<IArchimateConcept> dependencyOrder = new ArrayList<>();
        Set<IArchimateConcept> visited = new HashSet<>();
        resolveDependencyOrderRecursive(concept, dependencyOrder, visited);
        Collections.reverse(dependencyOrder); // Pour avoir l'ordre du plus dépendant au moins dépendant
        return Collections.unmodifiableList(dependencyOrder);
    }

    private void resolveDependencyOrderRecursive(
            IArchimateConcept concept,
            List<IArchimateConcept> dependencyOrder,
            Set<IArchimateConcept> visited) {
        if (visited.contains(concept)) {
            return; // Éviter les cycles
        }
        visited.add(concept);

        // Résoudre les dépendances des parents d'abord
        for (IArchimateConcept parent : getParentConcepts(concept)) {
            resolveDependencyOrderRecursive(parent, dependencyOrder, visited);
        }

        // Ajouter le concept actuel à la liste
        dependencyOrder.add(concept);
    }

    // --- Méthodes pour vérifier les dépendances circulaires ---
    /**
     * Vérifie si le graphe contient des dépendances circulaires (cycles) pour les relations de type "container".
     * @return true si le graphe contient des cycles, false sinon.
     */
    public boolean hasCircularDependencies() {
        try {
            topologicalSort();
            return false;
        } catch (IllegalStateException e) {
            return true;
        }
    }
}