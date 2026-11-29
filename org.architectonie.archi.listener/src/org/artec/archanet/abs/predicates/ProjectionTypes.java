package org.artec.archanet.abs.predicates;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.BiPredicate;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Énumération des types de projection (ex : "est inclus directement").
 * Chaque type porte son label UI et son prédicat de valeur de vérité.
 */
public enum ProjectionTypes {

    DIRECTLY_INCLUDED("est inclus directement", ArchiRelationPredicates.ATOMIC_INCLUSION),
    TRANSITIVELY_INCLUDED("est inclus transitivement", ArchiRelationPredicates.transitivelyIncluded()),
    NON_VISIBLE("est non visible", ArchiRelationPredicates.RELATION_VISIBLE.negate());

    private final String label;
    private final BiPredicate<IArchimateModelObject, IArchimateModelObject> predicate;

    ProjectionTypes(String label,
                   BiPredicate<IArchimateModelObject, IArchimateModelObject> predicate) {
        this.label = label;
        this.predicate = predicate;
    }

    public String getLabel() { return label; }

    @Override
    public String toString() { return label; }

    /** Teste la contrainte : la valeur de vérité de la relation. */
    public final boolean test(IArchimateModelObject source, IArchimateModelObject target) {
        return predicate.test(source, target);
    }

    /** Le prédicat nu, pour composition externe (and/or/negate). */
    public final BiPredicate<IArchimateModelObject, IArchimateModelObject> asPredicate() {
        return predicate;
    }

    public static Set<ProjectionTypes> getAlls() {
        return EnumSet.allOf(ProjectionTypes.class);
    }

    /** Prédicat composite : vrai si au moins une contrainte du set est satisfaite. */
    public static BiPredicate<IArchimateModelObject, IArchimateModelObject>
            anyOf(Set<ProjectionTypes> types) {
        return (s, t) -> types.stream().anyMatch(p -> p.test(s, t));
    }

    /** Prédicat composite : vrai si toutes les contraintes du set sont satisfaites. */
    public static BiPredicate<IArchimateModelObject, IArchimateModelObject>
            allOf(Set<ProjectionTypes> types) {
        return (s, t) -> types.stream().allMatch(p -> p.test(s, t));
    }
}