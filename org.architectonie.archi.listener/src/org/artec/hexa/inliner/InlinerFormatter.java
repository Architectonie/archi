package org.artec.hexa.inliner;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * FEAT_009 - Support du +Nouveau Concept de [Inliner Builder]
 * 
 * Pattern Builder
 * Placeholders ({Todo}, {working}, {impact})
 * Markdown Task Checkboxes and List
 * 
 * Classe générique pour formater des templates avec des placeholders.
 * Les valeurs sont trimées, mais le résultat final conserve les espaces du pattern.
 */
public abstract class InlinerFormatter {
    protected final String pattern;
    protected final Map<String, String> variables;

    protected static final String DEFAULT_PATTERN = "";
    protected static final Pattern PLACEHOLDER_PATTERN = Pattern.compile("\\[\\{(@?[^}]+)\\}\\]|\\{([^}]+)\\}");

    protected InlinerFormatter(String pattern) {
        this.pattern = pattern;
        this.variables = new HashMap<>();
    }

    protected InlinerFormatter() {
        this(DEFAULT_PATTERN);
    }

    public InlinerFormatter with(String key, Object value) {
        // Trim uniquement la valeur, pas le résultat final
        this.variables.put(key, String.valueOf(value).trim());
        return this;
    }

    public InlinerFormatter withAll(Map<String, ?> variables) {
        variables.forEach((key, value) -> this.variables.put(key, String.valueOf(value).trim()));
        return this;
    }

    public String format() {
        StringBuffer result = new StringBuffer();
        Matcher matcher = PLACEHOLDER_PATTERN.matcher(pattern);

        while (matcher.find()) {
            String placeholderWithBrackets = matcher.group(1);
            String simplePlaceholder = matcher.group(2);

            if (placeholderWithBrackets != null) {
                String value = variables.getOrDefault(placeholderWithBrackets, "?").trim();
                matcher.appendReplacement(result, Matcher.quoteReplacement("[" + value + "]"));
            } else if (simplePlaceholder != null) {
                String value = variables.getOrDefault(simplePlaceholder, "?").trim();
                matcher.appendReplacement(result, Matcher.quoteReplacement(value));
            }
        }
        matcher.appendTail(result);

        // Pas de Trim 
        return result.toString();
    }

    public static String format(String template, Map<String, ?> variables) {
        return new SimpleInlinerFormatter(template).withAll(variables).format();
    }

    public static String formatFromInteger(String template, int value) {
        return new SimpleInlinerFormatter(template)
            .with("value", value)
            .format();
    }

    private static class SimpleInlinerFormatter extends InlinerFormatter {
        public SimpleInlinerFormatter(String pattern) {
            super(pattern);
        }
    }
}