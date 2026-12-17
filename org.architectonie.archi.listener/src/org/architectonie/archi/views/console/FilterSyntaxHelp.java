package org.architectonie.archi.views.console;

/**
 * Concept « ArcConsole » — petit helper réutilisable décrivant la SYNTAXE du langage de filtre
 * (artec-archi L1, Projector/Projections). Le texte est construit depuis {@link FilterKeyword}
 * pour rester synchronisé avec les mots-clés réellement reconnus/highlightés.
 *
 * Réutilisable comme placeholder / tooltip / entrée de menu « Aide » dans toute barre de filtre.
 */
public final class FilterSyntaxHelp {

    private FilterSyntaxHelp() {
    }

    /** @return le texte d'aide de la syntaxe (placeholder how-to), construit depuis l'enum des mots-clés */
    public static String help() {
        StringBuilder ops = new StringBuilder();
        for (FilterKeyword k : FilterKeyword.values()) {
            if (ops.length() > 0) {
                ops.append("  ");
            }
            ops.append(k.text);
        }
        return "Recherche (min. 3 caractères) — termes = contient sur le nom — opérateurs : " + ops
                + " (jamais en début de ligne) — parenthèses ( ) — name=\"*mot*\" — Type.nom (Type connu = violet)"
                + " — @propriété=… (clé connue = jaune) — /regex/ — ${var} — // commentaire — lignes séparées par ; = OR";
    }

    /** Version courte pour tooltip. */
    public static String helpShort() {
        StringBuilder ops = new StringBuilder();
        for (FilterKeyword k : FilterKeyword.values()) {
            if (ops.length() > 0) {
                ops.append('/');
            }
            ops.append(k.text);
        }
        return "termes (contains sur le nom), opérateurs " + ops + ", ( ), name=\"*mot*\", @prop=…, /regex/, ${var}";
    }
}
