package org.artec.archanet.abs.predicates;

import java.util.function.BiPredicate;

import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IFolder;

/**
 * Prédicats atomiques (premiers) sur les relations Archi.
 * Composables via les méthodes de {@link BiPredicate} : and, or, negate.
 */
public final class ArchiRelationPredicates {

    /** Le source est un dossier contenant directement le target. */
    public static final BiPredicate<IArchimateModelObject, IArchimateModelObject>
        ATOMIC_INCLUSION = (source, target) ->
            source instanceof IFolder folder && folder.getElements().contains(target);

    /** Le target est visible depuis le source. */
    public static final BiPredicate<IArchimateModelObject, IArchimateModelObject>
        RELATION_VISIBLE = (source, target) -> {
            // Logique personnalisée de visibilité
            return false;
        };

    /** Le target est inclus transitivement dans le source (récursion sur les sous-dossiers). */
    public static BiPredicate<IArchimateModelObject, IArchimateModelObject>
            transitivelyIncluded() {
        return (source, target) ->
            ATOMIC_INCLUSION.test(source, target) ||
            (source instanceof IFolder folder && folder.getFolders().stream()
                .anyMatch(sub -> transitivelyIncluded().test(sub, target)));
    }

    private ArchiRelationPredicates() {
        // Classe utilitaire : pas d'instanciation
    }
}