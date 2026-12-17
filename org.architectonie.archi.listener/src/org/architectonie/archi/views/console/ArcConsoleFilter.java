package org.architectonie.archi.views.console;

/**
 * Concept « ArcConsole » — logique de filtrage de base partagée par les vues console.
 *
 * Un filtre est une combinaison de termes séparés par des espaces : une ligne passe
 * si elle contient **tous** les termes (AND), insensible à la casse.
 * Un filtre vide = tout passe. Les mots-clés ('externe', 'interne', …) sont de simples
 * termes comme les autres.
 */
public final class ArcConsoleFilter {

    // Mots-clés : source unique dans l'enum FilterKeyword (constantes conservées par délégation)
    public static final String AND_KEYWORD = FilterKeyword.AND.text;
    public static final String OR_KEYWORD = FilterKeyword.OR.text;
    public static final String NOT_KEYWORD = FilterKeyword.NOT.text;
    public static final String XOR_KEYWORD = FilterKeyword.XOR.text;

    private ArcConsoleFilter() {
    }

    /** @return true si le token est le mot-clé AND (isolé, insensible à la casse) */
    public static boolean isAndKeyword(String token) {
        return FilterKeyword.AND.matches(token);
    }

    /** @return true si le token est le mot-clé OR (isolé, insensible à la casse) */
    public static boolean isOrKeyword(String token) {
        return FilterKeyword.OR.matches(token);
    }

    /**
     * @return true si le token est un mot-clé opérateur (AND/OR/NOT/XOR) — mais un mot-clé placé
     *         EN PREMIER dans la ligne de recherche n'est PAS interprété comme opérateur.
     */
    public static boolean isOperatorKeyword(String token, boolean firstToken) {
        return FilterKeyword.isOperator(token, firstToken);
    }

    /**
     * Évalue une requête avec opérateurs AND / OR sur une ligne :
     * termes combinés par défaut en AND ; un mot-clé AND/OR explicite (jamais en première
     * position) force l'opérateur avec le terme suivant. Chaque terme = « contient », casse ignorée.
     * Ex. {@code "cap AND achicoop"} = les deux ; {@code "cap OR achicoop"} = l'un ou l'autre.
     */
    public static boolean matchesExpression(String line, String query) {
        if (query == null || query.isBlank()) {
            return true;
        }
        String lower = line.toLowerCase();
        String[] tokens = query.trim().split("\\s+");
        Boolean result = null;
        boolean nextOr = false;
        for (int i = 0; i < tokens.length; i++) {
            String t = tokens[i];
            if (t.isEmpty()) {
                continue;
            }
            if (isOperatorKeyword(t, i == 0)) {
                nextOr = isOrKeyword(t); // AND explicite = défaut, OR explicite = OU
                continue;
            }
            boolean m = lower.contains(t.toLowerCase());
            if (result == null) {
                result = m;
            } else {
                result = nextOr ? (result || m) : (result && m);
            }
            nextOr = false; // après un terme, l'opérateur par défaut redevient AND
        }
        return result == null || result;
    }

    /** @return true si la ligne passe le filtre (tous les termes présents, casse ignorée) */
    public static boolean matches(String line, String filter) {
        if (filter == null || filter.isBlank()) {
            return true;
        }
        String lower = line.toLowerCase();
        String[] terms = filter.toLowerCase().trim().split("\\s+");
        for (int i = 0; i < terms.length; i++) {
            String term = terms[i];
            if (term.isEmpty()) {
                continue;
            }
            if (isOperatorKeyword(term, i == 0)) {
                continue; // opérateur AND/OR (jamais en première position) : ignoré comme terme
            }
            if (!lower.contains(term)) {
                return false;
            }
        }
        return true;
    }
}
