package org.artec.archanet.jgraph.spaces;

import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.jgraph.ArcJGraph;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Espace étendu : espace initial + éléments atteignables via des relations.
 */
public class ArcArchimateExtendedSpace extends ExtendedGraphenSpace<IArchimateModelObject, ArcArchiInitialSpace> {

	public ArcArchimateExtendedSpace(IInitialSpace<IArchimateModelObject> initialSpace,
			Set<IArchiRelationConstraint> relationTypes, ITransitivityLimit extensionLimitConstraint,
			BiPredicate<IArchimateModelObject, IArchimateModelObject> validator, ArcJGraph graphSupport) {
		super((ArcArchiInitialSpace) initialSpace, relationTypes, extensionLimitConstraint, validator, graphSupport);

	}
	
	public ArcArchimateExtendedSpace(IInitialSpace<IArchimateModelObject> initialSpace,
			Set<IArchiRelationConstraint> relationTypes, ITransitivityLimit extensionLimitConstraint) {
		super((ArcArchiInitialSpace) initialSpace, relationTypes, extensionLimitConstraint, null, null);

	}

}