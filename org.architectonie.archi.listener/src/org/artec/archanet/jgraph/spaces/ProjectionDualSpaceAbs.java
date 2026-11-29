package org.artec.archanet.jgraph.spaces;

import java.util.Set;

import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;


/**
 * Espace de projection : éléments cibles + contraintes de projection.
 */
public class ProjectionDualSpaceAbs<E,F,E_STRUCT extends IInitialSpace<E>> implements IProjectionDualSpace<E,F,E_STRUCT> {
	

	private E_STRUCT initialSpace;
    private Set<IRelationConstraint<E, F>> constraintTypes;
    private ITransitivityLimit projectionLimitConstraint;
   
    private ProjectionDualSpaceAbs() {
    	super();
    }
    
    
	public ProjectionDualSpaceAbs(E_STRUCT initialSpace, Set<IRelationConstraint<E, F>> constraintTypes,
			ITransitivityLimit projectionLimitConstraint) {
		this();
		this.initialSpace = initialSpace;
		this.constraintTypes = constraintTypes;
		this.projectionLimitConstraint = projectionLimitConstraint;
	}
	

 
    public Set<IRelationConstraint<E,F>> getConstraintTypes() {
        return constraintTypes;
    }

    public ITransitivityLimit getProjectionLimitConstraint() {
        return projectionLimitConstraint;
    }

	@Override
	public Set<E> getInitialElements() {
		return initialSpace.getInitialElements();
	}


	@Override
	public Set<E> getElements() {
		return initialSpace.getElements();
	}

    @Override
    public boolean isSatisfiedBy(E element) {
        return true;  // For one constraintTypes : constraintTypes.contains(element);
    }




}