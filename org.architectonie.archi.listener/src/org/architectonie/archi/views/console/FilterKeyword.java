package org.architectonie.archi.views.console;

import java.util.regex.Pattern;

/**
 * Concept « ArcConsole » — enum des mots-clés reconnus dans la saisie d'un filtre :
 * source unique des constantes (évite les chaînes en dur dispersées).
 *
 * <ul>
 *   <li>Opérateurs logiques du langage de filtre artec-archi (L1) : AND, OR, NOT, XOR —
 *       reconnus et highlightés en orange dans la barre, JAMAIS en première position
 *       (un mot-clé en tout début de ligne reste un terme littéral).</li>
 * </ul>
 */
public enum FilterKeyword {

    AND("AND"),
    OR("OR"),
    NOT("NOT"),
    XOR("XOR");

    /** Regex des interpolations {@code ${nom}} (grammaire L1) — highlightées à part (bleu). */
    public static final String INTERPOLATION_REGEX = "\\$\\{[^}]*\\}";

    /** Regex des sélecteurs de propriété {@code @clé} (ex. @adr.status, @cmd.x.y) — highlightés en orange léger. */
    public static final String PROPERTY_REGEX = "@[\\w.$*/+-]+";

    /**
     * Regex du préfixe Type d'un terme {@code Type.nom} (grammaire L1 : {@code term := pattern '.' pattern}) :
     * capture le mot qui précède le premier {@code '.'}, hors {@code @attr.path} (lookahead/lookbehind).
     */
    public static final String TYPE_PREFIX_REGEX = "(?<![\\w@$.])([A-Za-z][\\w]*)(?=\\.)";

    /** Texte du mot-clé (casse d'origine ; la comparaison est insensible à la casse). */
    public final String text;

    FilterKeyword(String text) {
        this.text = text;
    }

    /** @return true si le token est ce mot-clé (isolé, insensible à la casse) */
    public boolean matches(String token) {
        return token != null && text.equalsIgnoreCase(token.trim());
    }

    /**
     * @return true si le token est un mot-clé opérateur reconnu — sauf si c'est le premier
     *         token de la ligne (début de saisie : jamais interprété comme opérateur).
     */
    public static boolean isOperator(String token, boolean firstToken) {
        if (firstToken || token == null) {
            return false;
        }
        for (FilterKeyword k : values()) {
            if (k.matches(token)) {
                return true;
            }
        }
        return false;
    }

    /** @return le regex des interpolations ${...} (à highlighter à part) */
    public static String interpolationRegex() {
        return INTERPOLATION_REGEX;
    }

    /** @return le regex des sélecteurs @propriété (à highlighter en plus léger que les opérateurs) */
    public static String propertyRegex() {
        return PROPERTY_REGEX;
    }

    /** @return le regex du préfixe Type des termes « Type.nom » (groupe 1 = le nom du type) */
    public static String typePrefixRegex() {
        return TYPE_PREFIX_REGEX;
    }

    /** @return true si le token est l'un des mots-clés (AND/OR/NOT/XOR), insensible à la casse */
    public static boolean isAnyKeyword(String token) {
        for (FilterKeyword k : values()) {
            if (k.matches(token)) {
                return true;
            }
        }
        return false;
    }

    /**
     * @return une alternance regex pour le highlight : {@code (?i)(?<![\w])(AND|OR|NOT|XOR)(?![\w])}
     *         (bornes de mot ; la position 0 est exclue au moment du parcours des matches).
     */
    public static String highlightRegex() {
        StringBuilder sb = new StringBuilder("(?i)(?<![\\w])(");
        for (int i = 0; i < values().length; i++) {
            if (i > 0) {
                sb.append('|');
            }
            sb.append(Pattern.quote(values()[i].text));
        }
        return sb.append(")(?![\\w])").toString();
    }
}
