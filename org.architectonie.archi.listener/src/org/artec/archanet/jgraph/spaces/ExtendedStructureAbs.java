package org.artec.archanet.jgraph.spaces;

import java.util.Set;

import org.artec.archanet.archi.constraints.PrimoSpaceConstraint;


public class ExtendedStructureAbs<E> implements IExtendedStructure<E>, PrimoSpaceConstraint<E> {

    private Set<E> reachedElements;
    
    
    public void setReachedElements(Set<E> reachedElements) {
		this.reachedElements = reachedElements;
	}

	public Set<E> getReachedElements() {
		return reachedElements;
	}

	@Override
	public boolean isSatisfiedBy(E element) {
		// TODO Auto-generated method stub
		return true;
	}

	@Override
	public Set<E> getInitialElements() {
		return reachedElements;
	}



}
