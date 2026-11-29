package org.artec.archanet.jgraph.results;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;


import org.artec.archanet.abs.predicates.ProjectionTypes;


import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedProjectionSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedSpace;
import org.artec.archanet.jgraph.spaces.ArcArchiInitialSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateProjectionSpace;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.graph.abs.IGraph;
import org.artec.naming.impl.ArcNamespacedID;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;

/**
 * Résultat final de la projection, contenant : - Le graphe résultant. - Les
 * métadonnées (modèles, cardinalités, types de projection utilisés). - Les
 * espaces utilisés pour la construction.
 */
public class ResultiveProjection {
	private final IGraph<ArchimateVertex, ArchimateEdge> graph;
	private final ArcNamespacedID namespacedID;
	private final Set<IArchimateModel> models;
	private final Map<String, Integer> cardinalitiesByType;
	private final Set<ProjectionTypes> usedProjectionTypes; // <-- Set<ProjectionType>
	private final Set<IArchimateModelObject> projectedElements;

	// Espaces utilisés pour la construction
	private final ArcArchiInitialSpace initialSpace;
	private final ArcArchimateExtendedSpace extendedInitialSpace;
	private final ArcArchimateProjectionSpace projectionSpace;
	private final ArcArchimateExtendedProjectionSpace extendedProjectionSpace;

	public ResultiveProjection(IGraph<ArchimateVertex, ArchimateEdge> graph, ArcNamespacedID namespacedID,
			Set<IArchimateModel> models, Map<String, Integer> cardinalitiesByType,
			Set<ProjectionTypes> usedProjectionTypes, // <-- Set<ProjectionType>
			Set<IArchimateModelObject> projectedElements, ArcArchiInitialSpace initialSpace,
			ArcArchimateExtendedSpace extendedInitialSpace, ArcArchimateProjectionSpace projectionSpace,
			ArcArchimateExtendedProjectionSpace extendedProjectionSpace) {

		this.graph = Objects.requireNonNull(graph, "Graph cannot be null");
		this.namespacedID = Objects.requireNonNull(namespacedID, "NamespacedID cannot be null");
		this.models = Collections.unmodifiableSet(new HashSet<>(models));
		this.cardinalitiesByType = Collections.unmodifiableMap(new HashMap<>(cardinalitiesByType));
		this.usedProjectionTypes = Collections.unmodifiableSet(new HashSet<>(usedProjectionTypes));
		this.projectedElements = Collections.unmodifiableSet(new HashSet<>(projectedElements));
		this.initialSpace = Objects.requireNonNull(initialSpace, "InitialSpace cannot be null");
		this.extendedInitialSpace = Objects.requireNonNull(extendedInitialSpace, "ExtendedInitialSpace cannot be null");
		this.projectionSpace = Objects.requireNonNull(projectionSpace, "ProjectionSpace cannot be null");
		this.extendedProjectionSpace = Objects.requireNonNull(extendedProjectionSpace,
				"ExtendedProjectionSpace cannot be null");
	}

	// Getters
	public IGraph<ArchimateVertex, ArchimateEdge> getGraph() {
		return graph;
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

	public Set<ProjectionTypes> getUsedProjectionTypes() {
		return usedProjectionTypes;
	}

	public Set<IArchimateModelObject> getProjectedElements() {
		return projectedElements;
	}

	public ArcArchiInitialSpace getInitialSpace() {
		return initialSpace;
	}

	public ArcArchimateExtendedSpace getExtendedInitialSpace() {
		return extendedInitialSpace;
	}

	public ArcArchimateProjectionSpace getProjectionSpace() {
		return projectionSpace;
	}

	public ArcArchimateExtendedProjectionSpace getExtendedProjectionSpace() {
		return extendedProjectionSpace;
	}

	public void printSummary() {
		System.out.println("---------------------------------------------------");
		System.out.println("=== Résumé de la projection (namespace: " + namespacedID.getNamespace() + ", id: "
				+ namespacedID.getId() + ") ===");
		System.out.println("Nombre de modèles Archimate: " + models.size());
		System.out.println("Nombre de sommets dans le graphe: " + graph.vertexSet().size());
		System.out.println("Nombre d'arêtes dans le graphe: " + graph.edgeSet().size());
		System.out.println("Types de projection utilisés: "
				+ usedProjectionTypes.stream().map(ProjectionTypes::getLabel).collect(Collectors.joining(", ")));
		System.out.println("Cardinalités par type:");
		cardinalitiesByType.forEach((type, count) -> System.out.println("  - " + type + ": " + count));
		System.out.println("---------------------------------------------------");
	}
}