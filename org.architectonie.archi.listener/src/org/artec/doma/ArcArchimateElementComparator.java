package org.artec.doma;

import java.util.*;
import com.archimatetool.model.*;

/**
 * Comparateur local pour les éléments Archimate qui établit un ordre basé sur :
 * 1. Les relations hiérarchiques (spécialisation, agrégation, composition)
 * 2. Optionnellement, l'ordre lexicographique des noms (désactivable en contexte visuel)
 */
public final class ArcArchimateElementComparator implements Comparator<IArchimateElement> {
    private final Map<IArchimateElement, Set<IArchimateElement>> hierarchyMap;
    private final boolean inVisualContext;

    /**
     * Constructeur par défaut (contexte non visuel)
     */
    public ArcArchimateElementComparator(List<IArchimateElement> elements, List<IArchimateRelationship> relationships) {
        this(elements, relationships, false);
    }

    /**
     * Constructeur complet
     * @param inVisualContext Indique si le comparateur est utilisé dans un contexte visuel
     */
    public ArcArchimateElementComparator(List<IArchimateElement> elements,
                                          List<IArchimateRelationship> relationships,
                                          boolean inVisualContext) {
        this.hierarchyMap = buildHierarchyMap(elements, relationships);
        this.inVisualContext = inVisualContext;
    }

    private Map<IArchimateElement, Set<IArchimateElement>> buildHierarchyMap(List<IArchimateElement> elements, List<IArchimateRelationship> relationships) {
        Map<IArchimateElement, Set<IArchimateElement>> map = new HashMap<>();

        // Initialiser la map avec tous les éléments
        for (IArchimateElement element : elements) {
            map.put(element, new HashSet<>());
        }

        // Construire les relations de hiérarchie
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

        return map;
    }

    @Override
    public int compare(IArchimateElement a, IArchimateElement b) {
        if (a == null || b == null) return 0;

        // Vérifier la relation directe dans la hiérarchie
        if (hierarchyMap.getOrDefault(a, Collections.emptySet()).contains(b)) {
            return -1; // a > b
        }
        if (hierarchyMap.getOrDefault(b, Collections.emptySet()).contains(a)) {
            return 1;  // b > a
        }

        // Si pas de relation directe et que nous ne sommes pas en contexte visuel,
        // utiliser l'ordre lexicographique
        if (!inVisualContext) {
            return a.getName().compareTo(b.getName());
        }

        // En contexte visuel, si pas de relation hiérarchique, retourner 0
        // pour laisser le comparateur parent gérer l'ordre
        return 0;
    }
}