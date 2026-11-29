package org.artec.hexa.inliner;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.io.Console;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

/**
 * FEAT_009_1 - Publier un CLI d'Activité
 *
 * FEAT_009_1.1 - Mettre à dispo le CLI d'Activité au travers de la Console de Archi-Coop
 *
 * FEAT_009_1.1.1 - Le CLI de Saisie d'Activité permet une saisie en série continue des activités
 *
 * CLI pour ActivityInliner.
 * Sans paramètre, tente d'utiliser le clipboard. Sinon, demande une validation.
 * Si rejeté ou clipboard vide, passe en mode interactif (en commençant par activity_label).
 *
 * En mode interactif:
 *   - La valeur par défaut de 'impact' hérite de la valeur de 'working'.
 *   - Toutes les saisies utilisateur (y compris la réponse à la validation) sont affichées en bleu.
 *   - La validation fonctionne avec O, n, ou Entrée.
 *   - Par défaut le résultat n'est pas validé : (o/N)
 *   - Chaque résultat intermédiaire est affiché après une mise à la ligne après "Résultat:",
 *     et copié dans le clipboard sans attendre la validation.
 *   - Les résultats intermédiaires et finaux sont colorés en jaune (background)
 *     pour indiquer qu'ils sont dans le clipboard.
 */
public class ActivityInlinerCLI {

    // Codes ANSI pour la coloration
    private static final String ANSI_YELLOW_BACKGROUND = "\u001B[43m";
    private static final String ANSI_BLUE = "\u001B[34m";
    private static final String ANSI_RESET = "\u001B[0m";

    // Console pour la coloration des entrées utilisateur
    private static final Console console = System.console();

    public static void main(String[] args) {
        try {
            // 1. Si aucun argument, essayer le clipboard
            if (args.length == 0) {
                Map<String, String> clipboardVars = getClipboardContent();
                if (!clipboardVars.isEmpty()) {
                    String result = new ActivityInliner().withAll(clipboardVars).format();
                    printColoredResult(result); // Résultat en jaune
                    ClipboardUtil.copyToClipboard(result); // Copier dans le clipboard immédiatement
                    if (promptForValidation()) {
                        return;
                    }
                }
                // Si clipboard vide ou rejeté, passer en mode interactif
                runInteractiveMode();
                return;
            }

            // 2. Si des arguments sont fournis, les parser
            if (hasHelpFlag(args)) {
                printUsage();
                return;
            }

            Map<String, String> variables = parseArguments(args);
            if (variables.isEmpty()) {
                printUsage();
                return;
            }

            String result = new ActivityInliner().withAll(variables).format();
            printColoredResult(result); // Résultat final en jaune
            ClipboardUtil.copyToClipboard(result);

        } catch (Exception e) {
            System.err.println("Erreur: " + e.getMessage());
            printUsage();
        }
    }

    /**
     * Affiche le résultat avec un fond jaune pour indiquer qu'il est dans le clipboard.
     */
    private static void printColoredResult(String result) {
        System.out.println("\n" + ANSI_YELLOW_BACKGROUND + result + ANSI_RESET);
    }

    /**
     * Exécute le mode interactif, en commençant par activity_label.
     * En mode interactif, 'impact' hérite de 'working' si non saisi.
     * Toutes les saisies utilisateur sont affichées en bleu.
     */
    private static void runInteractiveMode() {
        Scanner scanner = new Scanner(System.in);
        Map<String, String> variables = new HashMap<>();

        System.out.println("\n=== Mode interactif ===");
        System.out.println("Appuyez sur Entrée pour les valeurs par défaut.");

        // 1. activity_label
        System.out.print("Label de l'activité: ");
        String label = readBlueInput(scanner);
        if (!label.isEmpty()) {
            variables.put("activity_label", label);
        } else {
            variables.put("activity_label", "Nouvelle activité");
        }

        // 2. @Todo
        System.out.print("Statut (@Todo: x, /, ou espace) [ ]: ");
        String todo = readBlueInput(scanner);
        if (!todo.isEmpty()) {
            variables.put("@Todo", todo);
        } else {
            variables.put("@Todo", " ");
        }

        // 3. working
        System.out.print("Valeur 'working' [1]: ");
        String working = readBlueInput(scanner);
        if (!working.isEmpty()) {
            variables.put("working", working);
        } else {
            variables.put("working", "1");
        }

        // 4. impact (hérite de working si non saisi)
        System.out.print("Valeur 'impact' [" + variables.get("working") + "]: ");
        String impact = readBlueInput(scanner);
        if (!impact.isEmpty()) {
            variables.put("impact", impact);
        } else {
            // Héritage de la valeur de 'working'
            variables.put("impact", variables.get("working"));
        }

        String result = new ActivityInliner().withAll(variables).format();
        System.out.println("\nRésultat: " + result);

        // Copier dans le clipboard et afficher en jaune IMMEDIATEMENT
        printColoredResult(result);
        ClipboardUtil.copyToClipboard(result);

        if (promptForValidation()) {
            return;
        } else {
            // Recommencer si rejeté
            runInteractiveMode();
        }

        scanner.close();
    }

    /**
     * Lit une entrée utilisateur et l'affiche en bleu.
     */
    private static String readBlueInput(Scanner scanner) {
        String input = scanner.nextLine().trim();
        if (!input.isEmpty()) {
            System.out.println(ANSI_BLUE + input + ANSI_RESET);
        }
        return input;
    }



    /**
     * Demande à l'utilisateur de valider le résultat.
     * Accepte O, n, ou Entrée.
     */
    private static boolean promptForValidation() {
        Scanner scanner = new Scanner(System.in);
        System.out.print("\nValider ce résultat ? (o/N): ");
        String input = scanner.nextLine().trim().toLowerCase();

        // Accepte O, n, ou Entrée (chaîne vide)
        if (input.isEmpty() || input.equals("o") || input.equals("n")) {
            if (!input.isEmpty()) {
                System.out.println(" " + ANSI_BLUE + input + ANSI_RESET); // Affiche la réponse en bleu
            }
            return input.equals("o");
        }
        return false;
    }

    /**
     * Récupère le contenu du clipboard.
     */
    private static Map<String, String> getClipboardContent() {
        try {
            Toolkit toolkit = Toolkit.getDefaultToolkit();
            Clipboard clipboard = toolkit.getSystemClipboard();
            String content = (String) clipboard.getData(java.awt.datatransfer.DataFlavor.stringFlavor);
            if (content != null) {
                content = content.trim();
                if (!content.isEmpty()) {
                    if (content.startsWith("{") && content.endsWith("}")) {
                        return ActivityInliner.extractJsonValues(content);
                    } else if (content.contains(":\n") || content.contains(":\r\n")) {
                        return ActivityInliner.extractYamlValues(content);
                    } else if (content.contains("=") && content.contains(";")) {
                        return ActivityInliner.extractClipboardValues(content);
                    } else {
                        try {
                            int value = Integer.parseInt(content);
                            Map<String, String> vars = new HashMap<>();
                            vars.put("working", String.valueOf(value));
                            vars.put("impact", String.valueOf(value));
                            vars.put("activity_label", "Activité depuis clipboard (" + value + ")");
                            return vars;
                        } catch (NumberFormatException e) {
                            Map<String, String> vars = new HashMap<>();
                            vars.put("activity_label", content);
                            return vars;
                        }
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Impossible de lire le clipboard: " + e.getMessage());
        }
        return new HashMap<>();
    }

    /**
     * Parse les arguments de la ligne de commande.
     */
    private static Map<String, String> parseArguments(String[] args) {
        Map<String, String> variables = new HashMap<>();

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--todo":
                    if (i + 1 < args.length) variables.put("@Todo", args[++i].trim());
                    break;
                case "--working":
                    if (i + 1 < args.length) variables.put("working", args[++i].trim());
                    break;
                case "--impact":
                    if (i + 1 < args.length) variables.put("impact", args[++i].trim());
                    break;
                case "--label":
                    if (i + 1 < args.length) variables.put("activity_label", args[++i].trim());
                    break;
                case "--json":
                    if (i + 1 < args.length) variables.putAll(ActivityInliner.extractJsonValues(args[++i]));
                    break;
                case "--yaml":
                    if (i + 1 < args.length) variables.putAll(ActivityInliner.extractYamlValues(args[++i]));
                    break;
                case "--clipboard":
                    variables.putAll(getClipboardContent());
                    break;
            }
        }

        if (!variables.containsKey("impact") && variables.containsKey("working")) {
            variables.put("impact", variables.get("working"));
        }

        return variables;
    }

    private static boolean hasHelpFlag(String[] args) {
        for (String arg : args) {
            if (arg.equals("--help") || arg.equals("-h")) {
                return true;
            }
        }
        return false;
    }

    private static void printUsage() {
        System.out.println();
        System.out.println("Usage: java org.artec.hexa.inliner.ActivityInlinerCLI [options]");
        System.out.println();
        System.out.println("Sans argument: utilise le clipboard (avec validation) ou mode interactif.");
        System.out.println();
        System.out.println("Options:");
        System.out.println("  --todo <status>       Statut de la checkbox (@Todo: x, /, ou espace). Ex: --todo x");
        System.out.println("  --working <value>    Valeur pour 'working'. Ex: --working 60");
        System.out.println("  --impact <value>     Valeur pour 'impact'. Ex: --impact 100");
        System.out.println("  --label <text>       Label de l'activité. Ex: --label \"Analyse technique\"");
        System.out.println("  --json <json>        JSON contenant les données. Ex: --json '{\"@Todo\":\"x\",\"working\":60}'");
        System.out.println("  --yaml <yaml>        YAML contenant les données. Ex: --yaml \"@Todo: x\\nworking: 60\"");
        System.out.println("  --clipboard          Force l'utilisation du clipboard");
        System.out.println("  --help, -h           Affiche cette aide");
        System.out.println();
        System.out.println("Exemples:");
        System.out.println("  java ActivityInlinerCLI");
        System.out.println("  java ActivityInlinerCLI --todo x --working 60 --label \"Analyse\"");
        System.out.println("  java ActivityInlinerCLI --json '{\"@Todo\":\"x\",\"working\":60}'");
        System.out.println();
    }
}