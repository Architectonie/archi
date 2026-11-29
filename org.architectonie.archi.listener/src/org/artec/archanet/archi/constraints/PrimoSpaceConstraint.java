package org.artec.archanet.archi.constraints;

import java.util.Set;

/**
 * Interface pour les contraintes d'espace (ex : ensemble d'éléments).
 */
public interface PrimoSpaceConstraint<E> extends PrimoConstraint<E> {
    Set<E> getInitialElements(); 
}