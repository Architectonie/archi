package org.artec.doma;

import java.util.*;
import com.archimatetool.model.*;

/**
 * Comparateur global pour les éléments Archimate qui établit un ordre basé sur :
 * 1. Les relations hiérarchiques (spécialisation, agrégation, composition)
 * 2. Optionnellement, l'ordre lexicographique des noms (désactivable en contexte visuel)
 */
public class ArcArchimateElementSetComparator implements Comparator<IArchimateElement> {
    private final Map<IArchimateElement, Set<IArchimateElement>> globalHierarchyMap;
    private final Comparator<IArchimateElement> localComparator;

    /**
     * Constructeur par défaut (contexte non visuel)
     */
    public ArcArchimateElementSetComparator(Collection<IArchimateElement> elements,
                                            Collection<IArchimateRelationship> relationships) {
        this(elements, relationships, false);
    }

    /**
     * Constructeur complet
     * @param inVisualContext Indique si le comparateur est utilisé dans un contexte visuel
     */
    public ArcArchimateElementSetComparator(Collection<IArchimateElement> elements,
                                            Collection<IArchimateRelationship> relationships,
                                            boolean inVisualContext) {
        this.globalHierarchyMap = buildGlobalHierarchyMap(elements, relationships);
        this.localComparator = new ArcArchimateElementComparator(new ArrayList<>(elements), new ArrayList<>(relationships), inVisualContext);
    }

    private Map<IArchimateElement, Set<IArchimateElement>> buildGlobalHierarchyMap(Collection<IArchimateElement> elements, Collection<IArchimateRelationship> relationships) {
        Map<IArchimateElement, Set<IArchimateElement>> map = new HashMap<>();

        // Initialiser la map avec tous les éléments
        for (IArchimateElement element : elements) {
            map.put(element, new HashSet<>());
        }

        // Construire les relations de hiérarchie globale
        for (IArchimateRelationship relationship : relationships) {
            if (relationship == null) continue;

            String relType = relationship.eClass().getName();
            IArchimateElement source = (IArchimateElement) relationship.getSource();
            IArchimateElement target = (IArchimateElement) relationship.getTarget();

            if (source == null || target == null) continue;

            // Pour les relations d'agrégation et de composition, target < source
            if (relType.equals("AggregationRelationship") || relType.equals("CompositionRelationship")) {
                map.computeIfAbsent(source, k -> new HashSet<>()).add(target);
            }
            // Pour les relations de spécialisation, source < target (inverse)
            else if (relType.equals("SpecializationRelationship")) {
                map.computeIfAbsent(target, k -> new HashSet<>()).add(source);
            }
        }

        // Fermeture transitive pour établir une hiérarchie globale
        return computeTransitiveClosure(map);
    }

    private Map<IArchimateElement, Set<IArchimateElement>> computeTransitiveClosure(Map<IArchimateElement, Set<IArchimateElement>> map) {
        Map<IArchimateElement, Set<IArchimateElement>> closure = new HashMap<>(map);

        // Calculer la fermeture transitive
        boolean changed;
        do {
            changed = false;
            for (IArchimateElement a : new ArrayList<>(closure.keySet())) {
                Set<IArchimateElement> aChildren = closure.get(a);
                for (IArchimateElement b : new ArrayList<>(aChildren)) {
                    Set<IArchimateElement> bChildren = closure.get(b);
                    if (bChildren != null) {
                        for (IArchimateElement c : bChildren) {
                            if (!aChildren.contains(c)) {
                                aChildren.add(c);
                                changed = true;
                            }
                        }
                    }
                }
            }
        } while (changed);

        return closure;
    }

    @Override
    public int compare(IArchimateElement a, IArchimateElement b) {
        if (a == null || b == null) return 0;

        // Vérifier la relation directe dans la hiérarchie globale
        if (globalHierarchyMap.getOrDefault(a, Collections.emptySet()).contains(b)) {
            return -1; // a > b
        }
        if (globalHierarchyMap.getOrDefault(b, Collections.emptySet()).contains(a)) {
            return 1;  // b > a
        }

        // Si pas de relation directe, utiliser le comparateur local
        return localComparator.compare(a, b);
    }
}