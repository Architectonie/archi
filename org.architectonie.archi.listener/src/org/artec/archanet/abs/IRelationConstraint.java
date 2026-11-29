package org.artec.archanet.abs;

import java.util.Set;

import org.artec.archanet.archi.constraints.IArchiRelationConstraint;

public interface IRelationConstraint<E, F> {

	Set<IArchiRelationConstraint> getRelationTypes();

}