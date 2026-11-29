package org.artec.archanet.archi.constraints;


public interface IRelationConstraint<E, F> {
    boolean isSatisfiedBy(E source, F target);
}