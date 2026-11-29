package org.artec.doma.arcon.aspects.commandable;

import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.logging.ConsoleHandler;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.eclipse.emf.common.util.EList;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;

/**
 * Résout les variables selon les règles strictes :
 * 1. ${property:var} → cherche la clé var (priorité 1)
 * 2. $$var$$ → cherche la clé $$var$$
 * 3. ${var} → cherche la clé $var$
 * 4. $var$ → cherche la clé $var$ (priorité la plus basse vant l'ajout de la suivante)
 * 5. @TO_ADD - cherche la clé '@var' ou '@var '  (le système de 'Arobase' @cmd est ajouté , @ dans les valeurs est concidéré comme une référence à la @cmd ; priorité la plus basse)
 */
public class ArcPropertyResolverForArchi {

    // --- Définition des patterns ---
    private static final class VariablePattern {
        final Pattern pattern;
        final String keyPrefix;
        final String keySuffix;

        VariablePattern(String regex, String keyPrefix, String keySuffix) {
            this.pattern = Pattern.compile(regex);
            this.keyPrefix = keyPrefix;
            this.keySuffix = keySuffix;
        }
    }

    // ${property:var} → var (priorité 1)
    // $$var$$ → $$var$$ (priorité 2)
    // ${var} → $var$ (priorité 3)
    // $var$ → $var$ (priorité 4)
    private static final List<VariablePattern> VARIABLE_PATTERNS = Arrays.asList(
    	    new VariablePattern("\\$\\{property:([\\w\\$\\.\\-<>°§%]+)\\}", "", ""),  // ${property:var} → var
    	    new VariablePattern("\\$\\$([\\w\\$\\.\\-<>°§%]+)\\$\\$", "$$", "$$"),  // $$var$$ → $$var$$
    	    new VariablePattern("\\$\\{([\\w\\$\\.\\-<>°§%]+)\\}", "$", "$"),      // ${var} → $var$
    	    new VariablePattern("\\$([\\w\\$\\.\\-<>°§%]+)\\$", "$", "$"),        // $var$ → $var$
    	    		new VariablePattern("@(\\w+)", "@", "")                         // @var ou @var  → @var (priorité 5)
    	);

    private static final int MAX_ITERATIONS = 10;
    private static final Logger LOGGER = Logger.getLogger(ArcPropertyResolverForArchi.class.getName());

    static {
        LOGGER.setLevel(Level.ALL);
        Handler consoleHandler = new ConsoleHandler();
        consoleHandler.setLevel(Level.ALL);
        consoleHandler.setFormatter(new java.util.logging.SimpleFormatter());
        LOGGER.addHandler(consoleHandler);
        LOGGER.setUseParentHandlers(false);
    }

    // --- Méthode pour vérifier si une valeur contient des variables non résolues ---
    public static boolean hasUnresolvedVariables(String value) {
        if (value == null) return false;
        for (VariablePattern vp : VARIABLE_PATTERNS) {
            if (vp.pattern.matcher(value).find()) {
                return true;
            }
        }
        return false;
    }

    // --- Méthode utilitaire pour logger les propriétés résolues ---
    private static void logResolvedProperties(Map<String, String> resolvedProperties, boolean isFullyResolved) {
        StringBuilder tableBuilder = new StringBuilder();
        tableBuilder.append("\n=== PROPERTIES RÉSOLUES (FINAL) ===\n");
        tableBuilder.append(String.format("%-30s | %-50s\n", "Clé", "Valeur"));
        tableBuilder.append(String.format("%-30s | %-50s\n", "------------------------------", "--------------------------------------------------"));

        for (Map.Entry<String, String> entry : resolvedProperties.entrySet()) {
            tableBuilder.append(String.format(
                "%-30s | %-50s\n",
                entry.getKey(),
                entry.getValue() != null ? entry.getValue() : "null"
            ));
        }

        tableBuilder.append("========================================\n");
        tableBuilder.append("Toutes les propriétés sont résolues : ").append(isFullyResolved ? "OUI" : "NON").append("\n");
        LOGGER.info(tableBuilder.toString());
    }

    // --- Méthode interne de résolution ---
    private static Map<String, String> resolveVariablesInternal(Map<String, String> inputProperties) {
        Map<String, String> resolvedProperties = new HashMap<>(inputProperties);
        boolean changed;
        int iterations = 0;

        do {
            changed = false;
            iterations++;
            LOGGER.info("---------------------------------------------------  x_sequence " + iterations);

            Map<String, String> newResolvedProperties = new HashMap<>(resolvedProperties);

            for (Map.Entry<String, String> entry : resolvedProperties.entrySet()) {
                String key = entry.getKey();
                String value = entry.getValue();

                if (value == null) {
                    newResolvedProperties.put(key, null);
                    continue;
                }

                String currentValue = value;
                for (VariablePattern vp : VARIABLE_PATTERNS) {
                    Matcher matcher = vp.pattern.matcher(currentValue);
                    StringBuffer newValueBuffer = new StringBuffer();

                    while (matcher.find()) {
                        if (matcher.groupCount() >= 1) {
                            String variableName = matcher.group(1);
                            String variableKey = vp.keyPrefix + variableName + vp.keySuffix;

                            if (resolvedProperties.containsKey(variableKey)) {
                                String variableValue = resolvedProperties.get(variableKey);
                                if (!hasUnresolvedVariables(variableValue)) {
                                    LOGGER.info("Substituting '" + matcher.group() + "' with resolved value: " + variableValue);
                                    matcher.appendReplacement(newValueBuffer, Matcher.quoteReplacement(variableValue));
                                    changed = true;
                                } else {
                                    LOGGER.info("Variable '" + variableKey + "' is not resolved yet, keeping as is.");
                                    matcher.appendReplacement(newValueBuffer, Matcher.quoteReplacement(matcher.group()));
                                }
                            } else {
                                LOGGER.info("Variable '" + variableKey + "' not found in properties, keeping as is.");
                                matcher.appendReplacement(newValueBuffer, Matcher.quoteReplacement(matcher.group()));
                            }
                        } else {
                            matcher.appendReplacement(newValueBuffer, Matcher.quoteReplacement(matcher.group()));
                        }
                    }
                    matcher.appendTail(newValueBuffer);
                    currentValue = newValueBuffer.toString();
                }
                newResolvedProperties.put(key, currentValue);
            }

            resolvedProperties = newResolvedProperties;
        } while (changed && iterations < MAX_ITERATIONS);

        return resolvedProperties;
    }

    // --- Méthode interne factorisée pour ArcEnrichedPropertiesMap ---
    private static ArcEnrichedPropertiesMap resolveVariablesToEnrichedMapInternal(
        Map<String, String> inputProperties,
        Map<String, String> contextualProperties
    ) {
        // Fusionner les propriétés initiales et contextuelles
        Map<String, String> mergedProperties = new HashMap<>(inputProperties);
        if (contextualProperties != null) {
            mergedProperties.putAll(contextualProperties);
        }

        Map<String, String> resolved = resolveVariablesInternal(mergedProperties);

        // Vérifier si des variables non résolues restent
        boolean isFullyResolved = true;
        for (String value : resolved.values()) {
            if (hasUnresolvedVariables(value)) {
                isFullyResolved = false;
                break;
            }
        }

        // Log centralisé
        logResolvedProperties(resolved, isFullyResolved);

        return ArcEnrichedPropertiesMap.fromOriginalAndResolvedMaps(mergedProperties, resolved, !isFullyResolved);
    }

    // --- Méthode originale ---
    public static Map<String, String> resolveVariables(IProperties properties) {
        Map<String, String> inputProperties = new HashMap<>();
        EList<IProperty> propertyList = properties.getProperties();
        if (propertyList != null) {
            for (IProperty prop : propertyList) {
                inputProperties.put(prop.getKey(), prop.getValue());
            }
        }

        Map<String, String> resolved = resolveVariablesInternal(inputProperties);

        // Vérifier si des variables non résolues restent
        boolean isFullyResolved = true;
        for (String value : resolved.values()) {
            if (hasUnresolvedVariables(value)) {
                isFullyResolved = false;
                break;
            }
        }

        // Log centralisé
        logResolvedProperties(resolved, isFullyResolved);

        return resolved;
    }

    // --- Méthodes publiques avec ArcEnrichedPropertiesMap ---
    public static ArcEnrichedPropertiesMap resolveVariablesToEnrichedMap(IProperties properties) {
        Map<String, String> inputProperties = new HashMap<>();
        EList<IProperty> propertyList = properties.getProperties();
        if (propertyList != null) {
            for (IProperty prop : propertyList) {
                inputProperties.put(prop.getKey(), prop.getValue());
            }
        }
        return resolveVariablesToEnrichedMapInternal(inputProperties, null);
    }

    public static ArcEnrichedPropertiesMap resolveVariablesToEnrichedMap(
        IProperties properties,
        Map<String, String> contextualProperties
    ) {
        Map<String, String> inputProperties = new HashMap<>();
        EList<IProperty> propertyList = properties.getProperties();
        if (propertyList != null) {
            for (IProperty prop : propertyList) {
                inputProperties.put(prop.getKey(), prop.getValue());
            }
        }
        return resolveVariablesToEnrichedMapInternal(inputProperties, contextualProperties);
    }

    public static ArcEnrichedPropertiesMap resolveVariablesToEnrichedMap(Set<IProperty> properties) {
        Map<String, String> inputProperties = new HashMap<>();
        for (IProperty prop : properties) {
            inputProperties.put(prop.getKey(), prop.getValue());
        }
        return resolveVariablesToEnrichedMapInternal(inputProperties, null);
    }

    public static ArcEnrichedPropertiesMap resolveVariablesToEnrichedMap(
        Set<IProperty> properties,
        Map<String, String> contextualProperties
    ) {
        Map<String, String> inputProperties = new HashMap<>();
        for (IProperty prop : properties) {
            inputProperties.put(prop.getKey(), prop.getValue());
        }
        return resolveVariablesToEnrichedMapInternal(inputProperties, contextualProperties);
    }
}