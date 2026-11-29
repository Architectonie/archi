package org.artec.archanet.archi.constraints;

import org.artec.logic.predicates.base.ArcRelationPredicate;

import com.archimatetool.model.IArchimateModelObject;

public abstract class ArchiRelationPredicate
        extends ArcRelationPredicate<IArchimateModelObject, IArchimateModelObject> {
    // Hook commun aux contraintes Archi si besoin (tracing, nom, etc.)
}