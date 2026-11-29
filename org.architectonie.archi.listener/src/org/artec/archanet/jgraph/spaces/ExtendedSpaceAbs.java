package org.artec.archanet.jgraph.spaces;

import java.util.Collections;
import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.abs.IRelationConstraint;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;


/**
 * Espace étendu : espace initial + éléments atteignables via des relations.
 */
public abstract class ExtendedSpaceAbs<E, E_STRUCT extends IInitialSpace<E>> implements IExtendedSpace<E, E_STRUCT>, ITransitivityLimit, IRelationConstraint<E, E> {

	private final E_STRUCT baseSpace;
	private final ITransitivityLimit transitiveLimitConstraint;
	private final Set<IArchiRelationConstraint> relationTypes;
	private final BiPredicate<E, E> validator;
	protected ExtendedStructureAbs<E> extension;

	public ExtendedStructureAbs<E> getExtension() {
		return extension;
	}

	public void setExtension(ExtendedStructureAbs<E> extension) {
		this.extension = extension;
	}
	
	public abstract void setExtension();

	public ExtendedSpaceAbs(E_STRUCT baseSpace, ITransitivityLimit transitiveLimitConstraint,
			Set<IArchiRelationConstraint> relationTypes, BiPredicate<E, E> validator, Set<E> reachedElements) {
		this.baseSpace = baseSpace;
		this.transitiveLimitConstraint = transitiveLimitConstraint;
		this.relationTypes = Collections.unmodifiableSet(Set.copyOf(relationTypes));
		this.validator = validator;

		if (reachedElements !=null) {
			this.setReachedElements(Collections.unmodifiableSet(Set.copyOf(reachedElements)));
		}
	}

	@Override
	public boolean isSatisfiedBy(E element) {
		return getReachedElements().contains(element);
	}

	@Override
	public Set<E> getInitialElements() {
		return this.baseSpace.getElements();
	}

	public E_STRUCT getBaseSpace() {
		return baseSpace;
	}

	public ITransitivityLimit getTransitiveLimitConstraint() {
		return transitiveLimitConstraint;
	}

	@Override
	public Set<IArchiRelationConstraint> getRelationTypes() {
		return relationTypes;
	}

	@Override
	public void setReachedElements(Set<E> reachedElements) {
		extension.setReachedElements(reachedElements);

	}

	@Override
	public Set<E> getReachedElements() {
		return extension.getReachedElements();
	}

	@Override
	public int getLimit() {
		return this.getTransitiveLimitConstraint().getLimit();
	}

	@Override
	public Set<E> getElements() {
		return extension.getReachedElements();
	}

}