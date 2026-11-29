package org.artec.archanet.jgraph.spaces;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.abs.IRelationConstraint;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.jgraph.ArcJGraph;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.naming.impl.ArcNamespacedID;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Espace étendu qui contient un graphe interne (ArcJGraph) et implémente
 * IInternGraphAble. Les éléments atteignables sont extraits du graphe de
 * support.
 */
public abstract class  ExtendedGraphenSpace<E, E_STRUCT extends IInitialSpace<E>>
		implements IExtendedSpace<E, E_STRUCT>, IInternGraphAble, ITransitivityLimit, IRelationConstraint<E,E> {

	protected ExtendedSpaceAbs<E, E_STRUCT> dual;
	private ArcJGraph internGraph = null;

	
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
	protected ExtendedGraphenSpace(E_STRUCT initialSpace, Set<IArchiRelationConstraint> relationTypes,
			ITransitivityLimit extensionLimitConstraint, BiPredicate<E, E> validator, ArcJGraph graphSupport) {

		this.dual = new ExtendedSpaceAbs(initialSpace, extensionLimitConstraint, relationTypes, validator, null) {
			@Override
			public void setExtension() {
				ExtendedStructureAbs ext = new ExtendedStructureAbs();
				this.setExtension(ext);
			}
		};
		this.dual.setExtension();
		
		if (graphSupport==null) {
			graphSupport = new ArcJGraph(new ArcNamespacedID("No name", "No Phasing"));
		}
		
		this.setInternGraph(graphSupport);		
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

		// Définir les éléments atteignables dans la classe parente (ExtendedSpace)
		dual.setReachedElements(reachedElements);
	}

	@Override
	public ArcJGraph getInternGraph() {
		return internGraph;
	}

	@Override
	public void setInternGraph(ArcJGraph internGraph) {
		this.internGraph = internGraph;
	}

	@Override
	public void setReachedElements(Set<E> reachedElements) {
		dual.setReachedElements(reachedElements);

	}

	@Override
	public Set<E> getReachedElements() {
		return dual.getReachedElements();
	}

	@Override
	public Set<E> getInitialElements() {
		return dual.getInitialElements();
	}

	@Override
	public boolean isSatisfiedBy(E element) {
		return true;
	}

	@Override
	public int getLimit() {
		return dual.getLimit();
	}

	@Override
	public Set<E> getElements() {
		return this.getReachedElements();
	}

	@Override
	public Set<IArchiRelationConstraint> getRelationTypes() {
		return this.dual.getRelationTypes();
	}
}
