package org.architectonie.archi.views.jshell.evolv;

import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * FEAT_30.1 — Thème coloré de la console « JShell (Evolv.) ».
 *
 * <p>Encapsule la palette de couleurs et l'ajout stylé (StyleRange) dans le StyledText :
 * prompt, écho de saisie, résultat, erreur, info, sortie standard des snippets.
 * Toutes les couleurs sont libérées via {@link #dispose()}.
 */
public final class EvolvConsoleTheme {

    /** Prompt de la console. */
    public static final String PROMPT = "jshell> ";

    /** Kinds de segments colorés. */
    public enum Kind {
        PROMPT, ECHO, RESULT, ERROR, INFO, STDOUT
    }

    private final Color promptColor;
    private final Color echoColor;
    private final Color resultColor;
    private final Color errorColor;
    private final Color infoColor;
    private final Color stdoutColor;

    public EvolvConsoleTheme(Display display) {
        promptColor = new Color(display, 0, 180, 180);   // cyan soutenu
        echoColor = new Color(display, 220, 220, 220);   // blanc cassé
        resultColor = new Color(display, 80, 200, 80);   // vert
        errorColor = new Color(display, 230, 70, 70);    // rouge
        infoColor = new Color(display, 230, 200, 80);    // jaune
        stdoutColor = new Color(display, 160, 160, 160); // gris clair
    }

    /** Ajoute du texte stylé à la fin du StyledText. */
    public void append(StyledText output, String text, Kind kind) {
        if (text == null || text.isEmpty()) {
            return;
        }
        int start = output.getCharCount();
        output.append(text);
        StyleRange range = new StyleRange();
        range.start = start;
        range.length = text.length();
        range.foreground = colorOf(kind);
        if (kind == Kind.PROMPT || kind == Kind.ERROR) {
            range.fontStyle = SWT.BOLD;
        }
        output.setStyleRange(range);
    }

    private Color colorOf(Kind kind) {
        switch (kind) {
            case PROMPT: return promptColor;
            case ECHO: return echoColor;
            case RESULT: return resultColor;
            case ERROR: return errorColor;
            case INFO: return infoColor;
            case STDOUT:
            default: return stdoutColor;
        }
    }

    /** Libère toutes les couleurs. */
    public void dispose() {
        promptColor.dispose();
        echoColor.dispose();
        resultColor.dispose();
        errorColor.dispose();
        infoColor.dispose();
        stdoutColor.dispose();
    }
}
