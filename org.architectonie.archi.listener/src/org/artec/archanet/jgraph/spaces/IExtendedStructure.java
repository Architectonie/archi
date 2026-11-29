package org.artec.archanet.jgraph.spaces;

import java.util.Set;



public interface IExtendedStructure<E> {

    
    public void setReachedElements(Set<E> reachedElements);

	public Set<E> getReachedElements();
}
