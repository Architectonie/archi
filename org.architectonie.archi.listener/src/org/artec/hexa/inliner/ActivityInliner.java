package org.artec.hexa.inliner;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Inliner spécialisé pour les activités.
 * Les valeurs sont trimées, mais le pattern est conservé tel quel.
 */
public class ActivityInliner extends InlinerFormatter {
    private static final String DEFAULT_PATTERN = " - [{@Todo}] [{working}.w.pts] [{impact}.pts] - {activity_label}";

    public ActivityInliner(String pattern) {
        super(pattern);
    }

    public ActivityInliner() {
        super(DEFAULT_PATTERN);
    }

    @Override
    public ActivityInliner with(String key, Object value) {
        this.variables.put(key, String.valueOf(value).trim());
        return this;
    }

    @Override
    public ActivityInliner withAll(Map<String, ?> variables) {
        variables.forEach((key, value) -> this.variables.put(key, String.valueOf(value).trim()));
        return this;
    }

    public ActivityInliner withTodoStatus(char status) {
        this.variables.put("@Todo", String.valueOf(status).trim());
        return this;
    }

    public static String formatDefault(Map<String, ?> variables) {
        return new ActivityInliner().withAll(variables).format();
    }

    public static String formatFromInteger(int working, int impact, String activityLabel) {
        return new ActivityInliner()
            .withTodoStatus(' ')
            .with("working", working)
            .with("impact", impact)
            .with("activity_label", activityLabel)
            .format();
    }

    public static String formatFromJson(String json) {
        Map<String, String> vars = extractJsonValues(json);
        return formatDefault(vars);
    }

    public static String formatFromYaml(String yaml) {
        Map<String, String> vars = extractYamlValues(yaml);
        return formatDefault(vars);
    }

    public static String formatFromClipboard(String clipboardContent) {
        Map<String, String> vars = extractClipboardValues(clipboardContent);
        return formatDefault(vars);
    }

    public static ActivityInliner builder() {
        return new ActivityInliner();
    }

    public static ActivityInliner builder(String pattern) {
        return new ActivityInliner(pattern);
    }

    // ===== Méthodes utilitaires =====
    public static Map<String, String> extractJsonValues(String json) {
        Map<String, String> vars = new HashMap<>();
        // Pour @Todo (peut être une chaîne ou un caractère)
        vars.put("@Todo", extractJsonValue(json, "@Todo"));
        // Pour les autres (peuvent être des nombres ou des chaînes)
        vars.put("working", extractJsonValue(json, "working"));
        vars.put("impact", extractJsonValue(json, "impact"));
        vars.put("activity_label", extractJsonValue(json, "activity_label"));
        return vars;
    }

    private static String extractJsonValue(String json, String key) {
        Pattern pattern = Pattern.compile("\"" + key + "\":\\s*\"?([^\",}]+)\"?");
        Matcher matcher = pattern.matcher(json);
        return matcher.find() ? matcher.group(1).trim() : "?";
    }

    public static Map<String, String> extractYamlValues(String yaml) {
        Map<String, String> vars = new HashMap<>();
        vars.put("@Todo", extractYamlValue(yaml, "@Todo"));
        vars.put("working", extractYamlValue(yaml, "working"));
        vars.put("impact", extractYamlValue(yaml, "impact"));
        vars.put("activity_label", extractYamlValue(yaml, "activity_label"));
        return vars;
    }

    private static String extractYamlValue(String yaml, String key) {
        Pattern pattern = Pattern.compile(key + ":\\s*([^\\n]+)");
        Matcher matcher = pattern.matcher(yaml);
        return matcher.find() ? matcher.group(1).trim() : "?";
    }

    public static Map<String, String> extractClipboardValues(String clipboard) {
        Map<String, String> vars = new HashMap<>();
        for (String pair : clipboard.split(";")) {
            String[] keyValue = pair.split("=", 2);
            if (keyValue.length == 2) {
                vars.put(keyValue[0].trim(), keyValue[1].trim());
            }
        }
        return vars;
    }

    private static String extractValue(String input, String key) {
        Pattern pattern = Pattern.compile(key + ":\\s*\"?([^\",\\n}]+)\"?");
        Matcher matcher = pattern.matcher(input);
        return matcher.find() ? matcher.group(1).trim() : "?";
    }
}