package org.artec.doma;

import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.impl.SpecializationRelationship;
import com.archimatetool.model.impl.AggregationRelationship;
import com.archimatetool.model.impl.CompositionRelationship;
import com.archimatetool.model.impl.RealizationRelationship;

public class ArcArchimateConceptUtils {

    /**
     * Vérifie si une relation est de type "héritage" (SpecializationRelationship).
     */
    public static boolean isInheritanceRelationship(IArchimateRelationship relationship) {
        return relationship instanceof SpecializationRelationship;
    }

    /**
     * Vérifie si une relation est de type "agrégation" (AggregationRelationship).
     */
    public static boolean isAggregationRelationship(IArchimateRelationship relationship) {
        return relationship instanceof AggregationRelationship;
    }

    /**
     * Vérifie si une relation est de type "composition" (CompositionRelationship).
     */
    public static boolean isCompositionRelationship(IArchimateRelationship relationship) {
        return relationship instanceof CompositionRelationship;
    }

    /**
     * Vérifie si une relation est de type "réalisation" (RealizationRelationship).
     */
    public static boolean isRealizationRelationship(IArchimateRelationship relationship) {
        return relationship instanceof RealizationRelationship;
    }

    /**
     * Vérifie si une relation est de type "container" (héritage, agrégation, composition, réalisation).
     */
    public static boolean isContainerRelationship(IArchimateRelationship relationship) {
        return isInheritanceRelationship(relationship) ||
               isAggregationRelationship(relationship) ||
               isCompositionRelationship(relationship) ||
               isRealizationRelationship(relationship);
    }
}