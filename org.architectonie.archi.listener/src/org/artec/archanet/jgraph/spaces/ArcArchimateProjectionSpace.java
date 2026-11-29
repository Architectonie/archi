package org.artec.archanet.jgraph.spaces;

import java.util.Set;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Espace de projection : éléments cibles + contraintes de projection.
 */
public class ArcArchimateProjectionSpace
		extends ProjectionDualSpaceAbs<IArchimateModelObject, IArchimateModelObject, InitialSpaceAbs<IArchimateModelObject>> {

	public ArcArchimateProjectionSpace(InitialSpaceAbs<IArchimateModelObject> initialSpace,
			Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> constraintTypes,
			ITransitivityLimit projectionLimitConstraint) {
		super(initialSpace, constraintTypes, projectionLimitConstraint);

	    }


}