package org.artec.archanet.jgraph.spaces;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.PrimoSpaceConstraint;
import org.artec.spaces.abs.ISpace;

import java.util.Set;


/**
 * Espace de projection : éléments cibles + contraintes de projection.
 */
public interface IProjectionDualSpace<E,F,E_STRUCT extends IInitialSpace<E>> extends PrimoSpaceConstraint<E>, ISpace<E>, IInitialSpace<E> {

    public Set<IRelationConstraint<E,F>> getConstraintTypes();

    public ITransitivityLimit getProjectionLimitConstraint() ;


}