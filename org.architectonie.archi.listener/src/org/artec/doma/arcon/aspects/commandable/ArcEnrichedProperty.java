package org.artec.doma.arcon.aspects.commandable;

import java.util.Objects;

/**
 * Représente une propriété enrichie avec sa valeur originale et sa valeur résolue.
 */
public class ArcEnrichedProperty {
    private final String key;
    private final String originalValue;
    private String resolvedValue;

    public ArcEnrichedProperty(String key, String originalValue, String resolvedValue) {
        this.key = Objects.requireNonNull(key, "Key cannot be null");
        this.originalValue = originalValue; // Peut être null
        this.resolvedValue = resolvedValue; // Peut être null
    }

    // Getters
    public String getKey() {
        return key;
    }

    public String getOriginalValue() {
        return originalValue;
    }

    public String getResolvedValue() {
        return resolvedValue;
    }

    // Setter pour la valeur résolue (si besoin de mise à jour)
    public void setResolvedValue(String resolvedValue) {
        this.resolvedValue = resolvedValue;
    }

    @Override
    public String toString() {
        return String.format("ArcEnrichedProperty{key='%s', originalValue='%s', resolvedValue='%s'}", key, originalValue, resolvedValue);
    }
}