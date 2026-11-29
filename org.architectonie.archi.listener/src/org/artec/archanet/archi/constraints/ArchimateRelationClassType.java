package org.artec.archanet.archi.constraints;

import com.archimatetool.model.IArchimateConcept;


import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

/**
 * Type de classe de relation (ex : AssignmentRelationship, AssociationRelationship...).
 */
public class ArchimateRelationClassType implements IArchimateRelationConstraint {
    private final Class<?> relationClass;

    public ArchimateRelationClassType(Class<?> relationClass) {
        this.relationClass = Objects.requireNonNull(relationClass, "Relation class cannot be null");
    }

    public Class<?> getRelationClass() {
        return relationClass;
    }

    @Override
    public boolean isSatisfiedBy(IArchimateConcept source, IArchimateConcept target) {
        return relationClass.isInstance(target);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ArchimateRelationClassType that = (ArchimateRelationClassType) o;
        return relationClass.equals(that.relationClass);
    }

    @Override
    public int hashCode() {
        return Objects.hash(relationClass);
    }
    
    public static Set<ArchimateRelationClassType> buildSetOf(Set<Class<?>> classTypesSet) {
    	Set<ArchimateRelationClassType> ret = new HashSet<ArchimateRelationClassType>();
    	for (Class<?> c : classTypesSet) {
    		ret.add(new ArchimateRelationClassType(c));
    	}
    	return ret;
    }
    
    // IArcArchimateRelationConstraint
    
    public static Set<IArchiRelationConstraint> buildSetOfRelationConstraint(Set<Class<?>> classTypesSet) {
    	Set<IArchiRelationConstraint> ret = new HashSet<IArchiRelationConstraint>();
    	for (Class<?> c : classTypesSet) {
    		ret.add(new ArchimateRelationClassType(c));
    	}
    	return ret;
    }


    
}