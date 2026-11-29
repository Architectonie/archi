package org.artec.archanet.archi.constraints;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Interface de base pour les contraintes de relation.
 */
public interface IArchiRelationConstraint<E extends IArchimateModelObject,F extends IArchimateModelObject> extends IRelationConstraint<E,F>{
    boolean isSatisfiedBy(E source, F target);
}