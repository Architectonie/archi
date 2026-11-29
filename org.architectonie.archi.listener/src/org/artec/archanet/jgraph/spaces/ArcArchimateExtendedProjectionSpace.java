package org.artec.archanet.jgraph.spaces;

import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.jgraph.ArcJGraph;

import com.archimatetool.model.IArchimateModelObject;

public class ArcArchimateExtendedProjectionSpace extends ExtendedProjectionGraphenSpace<IArchimateModelObject, ArcArchiInitialSpace> {

	public ArcArchimateExtendedProjectionSpace(IInitialSpace<IArchimateModelObject> initialSpace,
			Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> constraintTypes,
			ITransitivityLimit projectionLimitConstraint, BiPredicate<IArchimateModelObject, IArchimateModelObject> validator, ArcJGraph graphSupport) {
		super(initialSpace, constraintTypes, projectionLimitConstraint, validator, graphSupport);

	}

}
