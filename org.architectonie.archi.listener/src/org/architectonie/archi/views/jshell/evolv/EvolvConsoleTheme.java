package org.architectonie.archi.views.jshell.evolv;

import org.architectonie.archi.views.console.ArcConsoleColorRegistry;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Display;

/**
 * FEAT_030.1 — Thème coloré de la console « JShell (Evolv.) ».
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
        // Lot D — couleurs centralisées dans le registre ArcConsoleColorRegistry (jamais en dur).
        promptColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_PROMPT_FG);
        echoColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_ECHO_FG);
        resultColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_RESULT_FG);
        errorColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_ERROR_FG);
        infoColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_INFO_FG);
        stdoutColor = ArcConsoleColorRegistry.create(display, ArcConsoleColorRegistry.JSHELL_STDOUT_FG);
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
