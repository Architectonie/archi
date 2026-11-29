package org.artec.hexa.inliner;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;



public class InlinerDemoTest {

    public static void main(String[] args) {
        System.out.println("=== Démonstration des Inliners ===");

        // 1. ActivityInliner avec activity_label contenant des espaces
        System.out.println("\n--- ActivityInliner ---");
        String activityResult = new ActivityInliner()
            .withTodoStatus('x')
            .with("working", 60)
            .with("impact", 100)
            .with("activity_label", "  Activité sur la Fonctionnalité de clipboard  ")
            .format();
        System.out.println("Activity: [" + activityResult + "]"); // Affichage avec crochets pour voir les espaces

        // 2. ActivityInliner avec activity_label vide
        String emptyLabelResult = new ActivityInliner()
            .withTodoStatus('x')
            .with("working", 60)
            .with("impact", 100)
            .with("activity_label", "   ")
            .format();
        System.out.println("Empty label: [" + emptyLabelResult + "]");

        System.out.println("\n=== Fin de la démonstration ===");
    }

    // =============================================
    // Tests unitaires
    // =============================================

    @Nested
    @DisplayName("Tests pour ActivityInliner")
    class ActivityInlinerTests {
        @Test
        @DisplayName("Test formatage avec activity_label vide")
        void testActivityInlinerEmptyLabel() {
            String result = new ActivityInliner()
                .withTodoStatus('x')
                .with("working", 60)
                .with("impact", 100)
                .with("activity_label", "   ")
                .format();
            assertEquals(" - [x] [60.w.pts] [100.pts] - ", result);
        }

        @Test
        @DisplayName("Test formatage avec activity_label contenant des espaces")
        void testActivityInlinerWithSpaces() {
            String result = new ActivityInliner()
                .withTodoStatus('x')
                .with("working", 60)
                .with("impact", 100)
                .with("activity_label", "  Test  ")
                .format();
            // Le pattern n'a PAS d'espace après {activity_label}, donc le résultat est " - ... - Test"
            assertEquals(" - [x] [60.w.pts] [100.pts] - Test", result);
        }
    }

    @Nested
    @DisplayName("Tests pour les entrées structurées")
    class StructuredInputTests {
        @Test
        void testFormatFromJson() {
            String json = "{\"@Todo\":\"x\",\"working\":60,\"impact\":100,\"activity_label\":\"Test JSON\"}";
            String result = ActivityInliner.formatFromJson(json);
            assertEquals(" - [x] [60.w.pts] [100.pts] - Test JSON", result);
        }

        @Test
        void testFormatFromJsonWithMissingFields() {
            String json = "{\"@Todo\":\"x\",\"working\":60}";
            String result = ActivityInliner.formatFromJson(json);
            assertEquals(" - [x] [60.w.pts] [?.pts] - ?", result);
        }

        @Test
        void testFormatFromYaml() {
            String yaml = "@Todo: x\nworking: 60\nimpact: 100\nactivity_label: Test YAML";
            String result = ActivityInliner.formatFromYaml(yaml);
            assertEquals(" - [x] [60.w.pts] [100.pts] - Test YAML", result);
        }

        @Test
        void testFormatFromClipboard() {
            String clipboard = "@Todo=x;working=60;impact=100;activity_label=Test Clipboard";
            String result = ActivityInliner.formatFromClipboard(clipboard);
            assertEquals(" - [x] [60.w.pts] [100.pts] - Test Clipboard", result);
        }
    }
}
