package org.artec.doma.arcon.aspects.commandable;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Map enrichie pour stocker des ArcEnrichedProperty avec un statut de résolution.
 */
public class ArcEnrichedPropertiesMap extends HashMap<String, ArcEnrichedProperty> {
    private boolean isFullyResolved;

    public ArcEnrichedPropertiesMap() {
        super();
        this.isFullyResolved = true; // Par défaut, on suppose que tout est résolu
    }

    public ArcEnrichedPropertiesMap(int initialCapacity) {
        super(initialCapacity);
        this.isFullyResolved = true;
    }

    public ArcEnrichedPropertiesMap(Map<String, ArcEnrichedProperty> map) {
        super(map);
        this.isFullyResolved = true;
    }

    public boolean isFullyResolved() {
        return isFullyResolved;
    }

    public void setFullyResolved(boolean fullyResolved) {
        isFullyResolved = fullyResolved;
    }

    /**
     * Crée une ArcEnrichedPropertiesMap à partir d'une Map<String, String> originale et résolue,
     * et définit le flag isFullyResolved en vérifiant si des variables non résolues restent.
     */
    public static ArcEnrichedPropertiesMap fromOriginalAndResolvedMaps(
        Map<String, String> originalMap,
        Map<String, String> resolvedMap,
        boolean hasUnresolvedVariables
    ) {
        ArcEnrichedPropertiesMap enrichedMap = new ArcEnrichedPropertiesMap();
        enrichedMap.isFullyResolved = !hasUnresolvedVariables; // Inverse la logique : false si des variables non résolues existent

        for (Map.Entry<String, String> entry : originalMap.entrySet()) {
            String key = entry.getKey();
            String originalValue = entry.getValue();
            String resolvedValue = resolvedMap.getOrDefault(key, originalValue);
            enrichedMap.put(
                key,
                new ArcEnrichedProperty(key, originalValue, resolvedValue)
            );
        }
        return enrichedMap;
    }

    /**
     * Retourne une Map<String, String> des valeurs résolues.
     */
    public Map<String, String> toResolvedMap() {
        return this.entrySet().stream()
            .collect(Collectors.toMap(
                Map.Entry::getKey,
                entry -> entry.getValue().getResolvedValue()
            ));
    }
}