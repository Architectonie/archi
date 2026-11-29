package org.artec.archanet.archi.constraints;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateModelObject;
import java.util.Objects;

/**
 * Contrainte de classe de relation, encapsulant un RelationClassType.
 */
public class ArchimateRelationConstraint implements IArchimateRelationConstraint {
    private final ArchimateRelationClassType relationClassType;

    public ArchimateRelationConstraint(ArchimateRelationClassType relationClassType) {
        this.relationClassType = Objects.requireNonNull(relationClassType, "RelationClassType cannot be null");
    }

    public ArchimateRelationClassType getRelationClassType() {
        return relationClassType;
    }

    @Override
    public boolean isSatisfiedBy(IArchimateConcept source, IArchimateConcept target) {
        return relationClassType.isSatisfiedBy(source, target);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ArchimateRelationConstraint that = (ArchimateRelationConstraint) o;
        return relationClassType.equals(that.relationClassType);
    }

    @Override
    public int hashCode() {
        return Objects.hash(relationClassType);
    }


}