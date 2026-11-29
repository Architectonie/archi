package org.artec.archanet.archi.constraints;



/**
 * Interface de base pour toutes les contraintes utilisées dans les espaces.
 */
public interface PrimoConstraint<E> {
    boolean isSatisfiedBy(E element);
}