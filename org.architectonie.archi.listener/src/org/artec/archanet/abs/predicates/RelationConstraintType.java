package org.artec.archanet.abs.predicates;

import java.util.EnumSet;
import java.util.function.BiPredicate;

import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IFolder;

public enum RelationConstraintType {

    /** "est inclus directement". */
    DIRECTLY_INCLUDED(Predicates.ATOMIC_INCLUSION),

    /** "est inclus transitivement". */
    TRANSITIVELY_INCLUDED(Predicates.transitivelyIncluded()),

    /** "n'est pas visible". */
    NON_VISIBLE(Predicates.RELATION_VISIBLE.negate());

    // ---- Prédicats atomiques : holder imbriqué, initialisé à la demande ----

    private static final class Predicates {

        private static final BiPredicate<IArchimateModelObject, IArchimateModelObject>
            ATOMIC_INCLUSION = (source, target) ->
                source instanceof IFolder folder && folder.getElements().contains(target);

        private static final BiPredicate<IArchimateModelObject, IArchimateModelObject>
            RELATION_VISIBLE = (source, target) -> {
                // Logique personnalisée de visibilité
                return false;
            };

        /** Inclusion transitive : récursion sur les sous-dossiers. */
        private static BiPredicate<IArchimateModelObject, IArchimateModelObject>
                transitivelyIncluded() {
            return (source, target) ->
                ATOMIC_INCLUSION.test(source, target) ||
                (source instanceof IFolder folder && folder.getFolders().stream()
                    .anyMatch(sub -> transitivelyIncluded().test(sub, target)));
        }
    }

    private final BiPredicate<IArchimateModelObject, IArchimateModelObject> predicate;

    RelationConstraintType(BiPredicate<IArchimateModelObject, IArchimateModelObject> predicate) {
        this.predicate = predicate;
    }



    /** Teste la contrainte : la valeur de vérité de la relation. */
    public final boolean test(IArchimateModelObject source, IArchimateModelObject target) {
        return predicate.test(source, target);
    }

    /** Le prédicat nu, pour composition externe (and/or/negate). */
    public final BiPredicate<IArchimateModelObject, IArchimateModelObject> asPredicate() {
        return predicate;
    }

    // ---- Fabriques (votre API statique conservée) ----

    /** Toutes les contraintes. EnumSet.allOf est déjà un Set performant : pas besoin de copier. */
    public static EnumSet<RelationConstraintType> all() {
        return EnumSet.allOf(RelationConstraintType.class);
    }

    public static EnumSet<RelationConstraintType> of(RelationConstraintType first, RelationConstraintType... rest) {
        return EnumSet.of(first, rest);
    }

    /** Prédicat composite : vrai si AU MOINS UNE des contraintes du set est satisfaite. */
    public static BiPredicate<IArchimateModelObject, IArchimateModelObject>
            anyOf(Iterable<RelationConstraintType> types) {
        BiPredicate<IArchimateModelObject, IArchimateModelObject> acc = (s, t) -> false;
        for (RelationConstraintType c : types) acc = acc.or(c.predicate);
        return acc;
    }

    /** Prédicat composite : vrai si TOUTES les contraintes du set sont satisfaites. */
    public static BiPredicate<IArchimateModelObject, IArchimateModelObject>
            allOf(Iterable<RelationConstraintType> types) {
        BiPredicate<IArchimateModelObject, IArchimateModelObject> acc = (s, t) -> true;
        for (RelationConstraintType c : types) acc = acc.and(c.predicate);
        return acc;
    }
}