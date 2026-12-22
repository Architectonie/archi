package org.architectonie.archi.views.console;

import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Composite;

/**
 * Concept « ArcConsole » — palette de couleurs partagée par toutes les vues console
 * d'ArchiCoop (MCP - Artec, Logger - Artec, …) pour un look &amp; feel unifié :
 * fonds pastel (jaune pâle = filtre, vert pâle = saisie), encre foncée, liserés
 * visibles UNIQUEMENT au focus (jaune/vert soutenu), fond neutre par défaut.
 */
public class ArcConsolePalette {

    public final Color yellowBg;          // #FFF9C4 — zones filtre
    public final Color greenBg;           // #E0F7E5 — zones saisie/commande
    public final Color yellowBorderFocus; // #F57F17 — liseré jaune au focus
    public final Color greenBorderFocus;  // #2E7D32 — liseré vert au focus
    public final Color inkFg;             // #212121 — encre foncée (lisible sur fonds clairs)
    public final Color hintFg;            // #787878 — placeholder (how-to)
    public final Color neutralBg;         // fond du parent (liseré invisible par défaut) — NON supprimé ici
    public final Color orangeFg;          // registre OPERATOR_FG — opérateurs (AND/OR/NOT/XOR), orange
    public final Color blueFg;            // #1565C0 — interpolation ${var}, bleue
    public final Color parenBlueFg;       // #81D4FA — parenthèses paire profondeur paire, bleu clair
    public final Color parenAzurFg;       // #80DEEA — parenthèses paire profondeur impaire, azur

    public final Color propertyFg;        // registre PROPERTY_FG — @propriété en construction, orange plus léger, non gras
    public final Color propertyKnownFg;   // registre PROPERTY_KNOWN_FG — @propriété connue, jaune
    public final Color typeFg;            // registre TYPE_FG — Type connu (préfixe « Type.nom »), violet soutenu
    public final Color typeUnknownFg;     // registre TYPE_UNKNOWN_FG — Type non reconnu, violet clair, non gras
    public final Color completionOkFg;    // registre COMPLETION_OK_FG — lot 4F : @task.Completion reconnu comme %, vert

    public ArcConsolePalette(Composite parent) {
        // toutes les couleurs viennent du REGISTRE (ArcConsoleColorRegistry)
        yellowBg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.YELLOW_BG);
        greenBg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.GREEN_BG);
        yellowBorderFocus = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.YELLOW_BORDER_FOCUS);
        greenBorderFocus = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.GREEN_BORDER_FOCUS);
        inkFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.INK_FG);
        hintFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.HINT_FG);
        orangeFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.OPERATOR_FG);
        blueFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.INTERPOLATION_FG);
        parenBlueFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.PAREN_BLUE_FG);
        parenAzurFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.PAREN_AZUR_FG);
        propertyFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.PROPERTY_FG);
        propertyKnownFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.PROPERTY_KNOWN_FG);
        typeFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.TYPE_FG);
        typeUnknownFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.TYPE_UNKNOWN_FG);
        completionOkFg = ArcConsoleColorRegistry.create(parent.getDisplay(), ArcConsoleColorRegistry.COMPLETION_OK_FG);
        neutralBg = parent.getBackground(); // appartient au parent : jamais disposé ici
    }

    /** Libère les couleurs possédées (neutralBg excepté). */
    public void dispose() {
        for (Color c : new Color[] { yellowBg, greenBg, yellowBorderFocus, greenBorderFocus, inkFg, hintFg, orangeFg, blueFg, parenBlueFg, parenAzurFg, propertyFg, propertyKnownFg, typeFg, typeUnknownFg, completionOkFg }) {
            if (c != null && !c.isDisposed()) {
                c.dispose();
            }
        }
    }
}
