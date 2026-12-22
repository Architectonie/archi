package org.architectonie.archi.views.console;

import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * Concept « ArcConsole » — REGISTRE DE COULEURS : source unique de toutes les décisions
 * de coloration des vues console (fonds, liserés, encre, placeholder) et de HIGHLIGHT
 * syntaxique dans les barres de filtre.
 *
 * Toute nouvelle couleur de highlight doit être déclarée ici (jamais en dur ailleurs).
 */
public final class ArcConsoleColorRegistry {

    private ArcConsoleColorRegistry() {
    }

    // --- fonds / liserés / encre ---
    public static final int YELLOW_BG = 0xFFF9C4;        // zones filtre
    public static final int GREEN_BG = 0xE0F7E5;         // zones saisie/commande
    public static final int YELLOW_BORDER_FOCUS = 0xF57F17;
    public static final int GREEN_BORDER_FOCUS = 0x2E7D32;
    public static final int INK_FG = 0x212121;
    public static final int HINT_FG = 0x787878;

    // --- highlight syntaxique (barres de filtre) ---
    public static final int OPERATOR_FG = 0xE65100;     // opérateurs AND/OR/NOT/XOR : orange soutenu
    public static final int INTERPOLATION_FG = 0x1565C0; // ${var} : bleu
    public static final int PAREN_BLUE_FG = 0x448AFF;    // parenthèses profondeur paire : bleu indigo soutenu
    public static final int PAREN_AZUR_FG = 0x00BCD4;    // parenthèses profondeur impaire : cyan soutenu (contraste net avec PAREN_BLUE_FG)
    public static final int PROPERTY_FG = 0xFFCC80;     // @propriété en construction : orange PLUS LÉGER, non gras
    public static final int PROPERTY_KNOWN_FG = 0xFDD835; // @propriété dont la clé est connue : JAUNE
    public static final int TYPE_FG = 0x7C4DFF;           // Type connu (préfixe de « Type.nom ») : violet soutenu, gras
    public static final int TYPE_UNKNOWN_FG = 0xB39DDB;  // Type non reconnu (en construction) : violet clair, non gras
    public static final int UNMATCHED_FG = OPERATOR_FG; // parenthèse non appariée : orange (erreur)

    // --- lot 4F-A3 : confirmation de saisie @task.Completion reconnue comme pourcentage ---
    public static final int COMPLETION_OK_FG = 0x2E7D32; // vert soutenu (même vert que GREEN_BORDER_FOCUS)

    // --- lot D : console « JShell Evolv. » (dark theme) — centralisées ici (jamais en dur ailleurs).
    // Teintes reprises à l'identique de l'ancien codage en dur d'EvolvConsoleTheme (non-régression visuelle).
    public static final int JSHELL_PROMPT_FG = 0x00B4B4; // prompt : cyan soutenu
    public static final int JSHELL_ECHO_FG   = 0xDCDCDC; // écho de saisie : blanc cassé
    public static final int JSHELL_RESULT_FG = 0x50C850; // résultat : vert
    public static final int JSHELL_ERROR_FG  = 0xE64646; // erreur : rouge
    public static final int JSHELL_INFO_FG   = 0xE6C850; // info : jaune
    public static final int JSHELL_STDOUT_FG = 0xA0A0A0; // sortie standard : gris clair

    // --- lot « filtre Properties 3 états » : fond bleuté des aspects ÉLIGIBLES mais non activés ---
    public static final int ASPECT_ELIGIBLE_INACTIVE_BG = 0xDCE6F2; // bleu pâle (grisé-bleuté)

    /** Crée une Color SWT depuis une constante hex du registre. */
    public static Color create(Display display, int hex) {
        return new Color(display, (hex >> 16) & 0xFF, (hex >> 8) & 0xFF, hex & 0xFF);
    }
}
