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
    public final Color orangeFg;          // #E65100 — mots-clés opérateurs (AND/OR/NOT/XOR), orange
    public final Color blueFg;            // #1565C0 — interpolation ${var}, bleue

    public ArcConsolePalette(Composite parent) {
        yellowBg = new Color(parent.getDisplay(), 255, 249, 196);
        greenBg = new Color(parent.getDisplay(), 224, 247, 229);
        yellowBorderFocus = new Color(parent.getDisplay(), 245, 127, 23);
        greenBorderFocus = new Color(parent.getDisplay(), 46, 125, 50);
        inkFg = new Color(parent.getDisplay(), 33, 33, 33);
        hintFg = new Color(parent.getDisplay(), 120, 120, 120);
        orangeFg = new Color(parent.getDisplay(), 230, 81, 0);
        blueFg = new Color(parent.getDisplay(), 21, 101, 192);
        neutralBg = parent.getBackground(); // appartient au parent : jamais disposé ici
    }

    /** Libère les couleurs possédées (neutralBg excepté). */
    public void dispose() {
        for (Color c : new Color[] { yellowBg, greenBg, yellowBorderFocus, greenBorderFocus, inkFg, hintFg, orangeFg, blueFg }) {
            if (c != null && !c.isDisposed()) {
                c.dispose();
            }
        }
    }
}
