package org.artec.doma.base.predicates;

import com.archimatetool.model.IArchimateRelationship;

public class ArcArchimateSeachConstraintRelation extends ArcArchimateSeachConstraint<ArcArchimateSeachConstraintAble> {

	IArchimateRelationship relationer = null;
	
	public ArcArchimateSeachConstraintRelation(IArchimateRelationship rel) {
		super();
	}
	
	@Override
	public boolean test(ArcArchimateSeachConstraintAble t) {
		return super.test(t);
	}

}
