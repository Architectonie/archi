package org.artec.archanet.jgraph.spaces;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.jgraph.ArcJGraph;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Espace de projection étendu qui contient un graphe interne (ArcJGraph) et
 * implémente IInternGraphAble. Les éléments atteignables sont extraits du
 * graphe de support.
 */
public class ExtendedProjectionGraphenSpace<E, E_STRUCT extends IInitialSpace<E>>
		implements IProjectionDualSpace<E, E, E_STRUCT>, IInternGraphAble {

	protected ExtendedProjectionSpaceAbs<E, E_STRUCT> dual;
	private ArcJGraph grapSupport = null;

	/**
	 * Construit un ExtendedProjectionGraphenSpace à partir d'un espace de
	 * projection de base, de contraintes de transitivité, de types de contraintes
	 * de relation, et d'un graphe de support.
	 *
	 * @param initialSpace              Espace de projection de base.
	 * @param transitiveLimitConstraint Contrainte de limite de transitivité.
	 * @param relationConstraints       Contraintes de relation pour étendre
	 *                                  l'espace.
	 * @param graphSupport              Graphe de support (ArcJGraph) contenant les
	 *                                  éléments atteignables.
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	protected ExtendedProjectionGraphenSpace(IInitialSpace<E> initialSpace,
			Set<IRelationConstraint<E, E>> constraintTypes, ITransitivityLimit projectionLimitConstraint,
			BiPredicate<IArchimateModelObject, IArchimateModelObject> validator,
			ArcJGraph graphSupport) {

		this.dual = new ExtendedProjectionSpaceAbs(initialSpace, constraintTypes, projectionLimitConstraint);
		this.setInternGraph(grapSupport);
		this.setReachedElements(graphSupport);
	}

	/**
	 * Définit les éléments atteignables à partir du graphe de support.
	 *
	 * @param grapSupport Graphe de support (ArcJGraph).
	 */
	private void setReachedElements(ArcJGraph grapSupport) {
		Set<ArchimateVertex> vertexSet = grapSupport.vertexSet();
		Set<ArchimateEdge> edgeSet = grapSupport.edgeSet();
		this.setReachedElements(edgeSet, vertexSet);
	}

	/**
	 * Définit les éléments atteignables à partir des sommets et des arêtes du
	 * graphe.
	 *
	 * @param edgeSet   Ensemble des arêtes du graphe.
	 * @param vertexSet Ensemble des sommets du graphe.
	 */
	private void setReachedElements(Set<ArchimateEdge> edgeSet, Set<ArchimateVertex> vertexSet) {
		Set<E> reachedElements = new HashSet<E>();

		// Ajouter les éléments des sommets
		for (ArchimateVertex vertex : vertexSet) {
			reachedElements.add((E) vertex.getElement());
		}

		// Ajouter les éléments des arêtes (relations)
		for (ArchimateEdge edge : edgeSet) {
			IArchimateModelObject relationship = edge.getRelationship();
			if (relationship != null) {
				reachedElements.add((E) relationship);
			}
		}

		// Mettre à jour les éléments atteignables dans la classe parente
		// (ExtendedProjectionSpace)
		// Comme ExtendedProjectionSpace n'a pas de méthode setReachedElements,
		// nous devons recréer l'instance avec les nouveaux éléments.
		// Cela suppose que ExtendedProjectionSpace a un constructeur qui accepte les
		// éléments.
		// Si ce n'est pas le cas, il faudra ajouter une méthode setElements dans
		// ExtendedProjectionSpace.
		dual.setReachedElements(reachedElements);
	}

	@Override
	public ArcJGraph getInternGraph() {
		return grapSupport;
	}

	@Override
	public void setInternGraph(ArcJGraph internGraph) {
		this.grapSupport = internGraph;
	}

	@Override
	public Set<E> getInitialElements() {
		return dual.getInitialElements();
	}

	@Override
	public boolean isSatisfiedBy(E element) {
		return dual.isSatisfiedBy(element);
	}

	@Override
	public Set<E> getElements() {
		return dual.getElements();
	}

	@Override
	public Set<IRelationConstraint<E, E>> getConstraintTypes() {
		return dual.getConstraintTypes();
	}

	@Override
	public ITransitivityLimit getProjectionLimitConstraint() {
		return getProjectionLimitConstraint();
	}

}