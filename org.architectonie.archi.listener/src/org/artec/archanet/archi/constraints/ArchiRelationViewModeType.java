package org.artec.archanet.archi.constraints;


import com.archimatetool.model.IArchimateModelObject;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Type de classe de relation (ex : AssignmentRelationship, AssociationRelationship...).
 */
public class ArchiRelationViewModeType implements IArchiRelationConstraint<IArchimateModelObject, IArchimateModelObject> {
    private final Class<?> relationClass;

    public ArchiRelationViewModeType(Class<?> relationClass) {
        this.relationClass = Objects.requireNonNull(relationClass, "Relation class cannot be null");
    }

    public Class<?> getRelationClass() {
        return relationClass;
    }

    @Override
    public boolean isSatisfiedBy(IArchimateModelObject source, IArchimateModelObject target) {
        return relationClass.isInstance(target);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ArchiRelationViewModeType that = (ArchiRelationViewModeType) o;
        return relationClass.equals(that.relationClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(relationClass);
    }
    
    public static Set<ArchiRelationViewModeType> buildSetOf(Set<Class<?>> classTypesSet) {
    	Set<ArchiRelationViewModeType> ret = new HashSet<ArchiRelationViewModeType>();
    	for (Class<?> c : classTypesSet) {
    		ret.add(new ArchiRelationViewModeType(c));
    	}
    	return ret;
    }
    
    // IArcArchimateRelationConstraint
    
    public static Set<IArchiRelationConstraint<?,?>> buildSetOfRelationConstraint(Set<Class<?>> classTypesSet) {
    	Set<IArchiRelationConstraint<?,?>> ret = new HashSet<IArchiRelationConstraint<?,?>>();
    	for (Class<?> c : classTypesSet) {
    		ret.add(new ArchiRelationViewModeType(c));
    	}
    	return ret;
    }




    
}