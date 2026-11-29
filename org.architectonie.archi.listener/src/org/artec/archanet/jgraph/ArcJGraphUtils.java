package org.artec.archanet.jgraph;

import java.util.Map;


import org.artec.archanet.jgraph.results.ResultiveProjection;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.graph.abs.IGraph;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IIdentifier;

/**
 * Classe utilitaire pour manipuler et afficher les résultats de
 * ResultiveProjection. Méthodes statiques pour l'affichage des sommets, arêtes,
 * et cardinalités.
 */
public final class ArcJGraphUtils {

	// Constructeur privé pour empêcher l'instanciation
	private ArcJGraphUtils() {
		throw new IllegalStateException("Utility class");
	}

	/**
	 * Affiche les sommets du graphe avec leur nom et leur ID.
	 *
	 * @param graph Le graphe JGraphT à parcourir.
	 */
	public static void printVertices(IGraph<ArchimateVertex, ArchimateEdge> graph) {
		System.out.println("---------------------------------------------------");
		System.out.println("=== Sommets du graphe ===");
		graph.vertexSet().forEach(vertex -> {
			IArchimateModelObject element = vertex.getElement();
			String elementName = (element instanceof IArchimateElement) ? element.getName()
					: element.getClass().getSimpleName();
			System.out.println("- " + elementName + " (ID: " + (vertex).getId() + ")");
		});
		System.out.println("---------------------------------------------------");
	}

	/**
	 * Affiche les arêtes du graphe avec leur type et leur ID.
	 *
	 * @param graph Le graphe JGraphT à parcourir.
	 */
	public static void printEdges(IGraph<?, ArchimateEdge> graph) {
		System.out.println("---------------------------------------------------");
		System.out.println("=== Arêtes du graphe ===");
		graph.edgeSet().forEach(edge -> {
			String edgeTypeLabel = edge.getEdgeType().getLabel(); // Utilisation de getEdgeType().getLabel()
			String edgeId = ((IIdentifier) edge).getId();
			System.out.println("- " + edgeTypeLabel + " (ID: " + edgeId + ")");
		});
		System.out.println("---------------------------------------------------");
	}

	/**
	 * Affiche les cardinalités par type d'élément.
	 *
	 * @param cardinalitiesByType Map des cardinalités par type.
	 */
	public static void printCardinalities(Map<String, Integer> cardinalitiesByType) {
		System.out.println("---------------------------------------------------");
		System.out.println("=== Cardinalités par type ===");
		cardinalitiesByType.forEach((type, count) -> System.out.println("  - " + type + ": " + count));
		System.out.println("---------------------------------------------------");
	}

	/**
	 * Affiche un résumé complet du résultat de la projection.
	 *
	 * @param result Le résultat de la projection (ResultiveProjection) à afficher.
	 */
	public static void printProjectionSummary(ResultiveProjection result) {
		result.printSummary();
		printVertices(result.getGraph());
		printEdges(result.getGraph());
		printCardinalities(result.getCardinalitiesByType());
	}
}