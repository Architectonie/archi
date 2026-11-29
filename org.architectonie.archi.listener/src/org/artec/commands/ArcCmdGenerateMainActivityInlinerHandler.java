package org.artec.commands;

import org.apache.commons.logging.Log;
import org.architectonie.archi.proprio.commander.MyCustomUserPropertiesSection;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.artec.editor.commands.ArcAbstractHandler;
import org.artec.hexa.inliner.ActivityInliner;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;

import java.util.HashMap;
import java.util.Map;

/**
 * FEAT_008 - Shortcut Command to generate an Activity Inliner (Shift+Control+a)
 * Récupère les données du clipboard (JSON, YAML, ou format pseudo-structuré) pour remplir le template.
 */
public class ArcCmdGenerateMainActivityInlinerHandler extends ArcAbstractHandler {

    static Log LOGGER = ArcPluginLogger.getLogger(ArcCmdGenerateMainActivityInlinerHandler.class);

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindowChecked(event);
        LOGGER.info("Shortcut: Raccourci Ctrl+Shift+A exécuté !");

        // 1. Récupérer le contenu du clipboard
        String clipboardContent = getClipboardContent();

        // 2. Essayer de parser le clipboard (JSON, YAML, ou pseudo-structuré)
        Map<String, String> variables = parseClipboardContent(clipboardContent);

        // 3. Si le clipboard est vide ou invalide, utiliser des valeurs par défaut
        if (variables.isEmpty()) {
            variables = getDefaultActivityValues();
        }

        // 4. Formater avec ActivityInliner
        String inliner = new ActivityInliner()
            .withTodoStatus(' ') // Par défaut non coché
            .withAll(variables)
            .format();

        // 5. Envoyer au terminal
        MyCustomUserPropertiesSection.sendTextToTerminal(inliner);

        LOGGER.info("Activity Inliner généré: " + inliner);
        return inliner;
    }

    /**
     * Récupère le contenu du clipboard.
     * @return Le contenu du clipboard, ou une chaîne vide si vide.
     */
    private String getClipboardContent() {
        try {
            Display display = Display.getCurrent();
            if (display != null) {
                Clipboard clipboard = new Clipboard(display);
                TextTransfer textTransfer = TextTransfer.getInstance();
                String content = (String) clipboard.getContents(textTransfer);
                clipboard.dispose();
                return content != null ? content.trim() : "";
            }
        } catch (Exception e) {
            LOGGER.error("Erreur lors de la récupération du clipboard: " + e.getMessage(), e);
        }
        return "";
    }

    /**
     * Parse le contenu du clipboard pour extraire les variables.
     * @param clipboardContent Contenu du clipboard.
     * @return Map des variables extraites, ou vide si le parsing échoue.
     */
    private Map<String, String> parseClipboardContent(String clipboardContent) {
        if (clipboardContent == null || clipboardContent.isEmpty()) {
            return new HashMap<>();
        }

        // 1. Essayer de parser comme JSON
        if (clipboardContent.startsWith("{") && clipboardContent.endsWith("}")) {
            try {
                return ActivityInliner.extractJsonValues(clipboardContent);
            } catch (Exception e) {
                LOGGER.warn("Échec du parsing JSON: " + e.getMessage());
            }
        }

        // 2. Essayer de parser comme YAML (simplifié)
        if (clipboardContent.contains(":\n") || clipboardContent.contains(":\r\n")) {
            try {
                return ActivityInliner.extractYamlValues(clipboardContent);
            } catch (Exception e) {
                LOGGER.warn("Échec du parsing YAML: " + e.getMessage());
            }
        }

        // 3. Essayer de parser comme format pseudo-structuré (ex: "key1=value1;key2=value2")
        if (clipboardContent.contains("=") && clipboardContent.contains(";")) {
            try {
                return ActivityInliner.extractClipboardValues(clipboardContent);
            } catch (Exception e) {
                LOGGER.warn("Échec du parsing pseudo-structuré: " + e.getMessage());
            }
        }

        // 4. Si rien ne marche, essayer de déduire une valeur entière (working = impact)
        try {
            int value = Integer.parseInt(clipboardContent.trim());
            Map<String, String> vars = new HashMap<>();
            vars.put("working", String.valueOf(value));
            vars.put("impact", String.valueOf(value));
            vars.put("activity_label", "Activité depuis clipboard (" + value + ")");
            return vars;
        } catch (NumberFormatException e) {
            // Ignorer
        }

        // 5. Retourner vide si rien n'a fonctionné
        return new HashMap<>();
    }

    /**
     * Retourne des valeurs par défaut pour l'activité.
     */
    private Map<String, String> getDefaultActivityValues() {
        Map<String, String> vars = new HashMap<>();
        vars.put("@Todo", " "); // Non coché par défaut
        vars.put("working", "1"); // Valeur par défaut
        vars.put("impact", "1");  // Valeur par défaut
        vars.put("activity_label", "Nouvelle activité"); // Label par défaut
        return vars;
    }
}