package org.artec.archanet.jgraph.spaces;

import java.util.Collections;
import java.util.Set;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;

/**
 * Espace de projection étendu : éléments atteignables via les contraintes de
 * projection.
 */
public class ExtendedProjectionSpaceAbs<E, E_STRUCT extends IInitialSpace<E>> implements IProjectionDualSpace<E,E,E_STRUCT>, IExtendedStructure<E>   {

	protected ProjectionDualSpaceAbs<E, E, E_STRUCT> dual;
	private Set<E> reachedElements;
	
	@SuppressWarnings({ "unchecked", "rawtypes" })
	protected ExtendedProjectionSpaceAbs(IInitialSpace<E> initialSpace, Set<IRelationConstraint<E, E>> constraintTypes,
			ITransitivityLimit projectionLimitConstraint) {

		this.dual = new ProjectionDualSpaceAbs(initialSpace,constraintTypes, projectionLimitConstraint);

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

	@Override
	public void setReachedElements(Set<E> reachedElements) {
		reachedElements =  Collections.unmodifiableSet(Set.copyOf(reachedElements));
	}

	@Override
	public Set<E> getReachedElements() {
		return reachedElements;
	}

}