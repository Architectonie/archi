package org.artec.archanet.jgraph.spaces;

import java.util.Set;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Espace initial : ensemble d'éléments de départ (ex : un modèle Archimate, un
 * ensemble d'éléments).
 */
public class ArcArchiInitialSpace extends InitialSpaceAbs<IArchimateModelObject> {

	public ArcArchiInitialSpace(Set<IArchimateModelObject> elements) {
		super(elements);

	}
}