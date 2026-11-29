package org.artec.archanet.jgraph.spaces;


import java.util.Set;
import java.util.Collection;


/**
 * Espace initial : ensemble d'éléments de départ (ex : un modèle Archimate, un ensemble d'éléments).
 * Immuable !
 */
public class InitialSpaceAbs<E> implements IInitialSpace<E> {
    private final Set<E> elements;

    public InitialSpaceAbs(Collection<? extends E> elements) {
    	this.elements = Set.copyOf(elements);
    }

    @Override
    public Set<E> getInitialElements() {
        return elements;
    }

    @Override
    public boolean isSatisfiedBy(E element) {
        return elements.contains(element);
    }

	@Override
	public Set<E> getElements() {
		return elements;
	}



}