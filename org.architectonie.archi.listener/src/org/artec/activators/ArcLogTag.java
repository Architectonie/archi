package org.artec.activators;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lot C — tag d'<b>origine</b> des logs (« [FEAT_xxx] »), pour permettre le filtrage par
 * feature/view dans « Logger - Artec » (conception C-a : tag à la source).
 *
 * <p>Format : {@code [TAG] message}. Le tag est une clé de feature sans « # » (ex. {@code FEAT_024})
 * ou tout identifiant court. Les lignes pouvant être préfixées de l'heure {@code HH:mm:ss} par la
 * vue, le parsing tolère ce préfixe optionnel.</p>
 *
 * <p>Statique et pur : testable headless (harnais).</p>
 */
public final class ArcLogTag {

    private ArcLogTag() {
    }

    /**
     * Ligne taggée, avec préfixe horaire optionnel. Deux formats reconnus, tous deux restreints aux
     * clés de feature {@code FEAT_…} (réserve revue LOG-R1 : éviter les faux positifs type
     * {@code [INFO]} / {@code [main]} / messages métier commençant par un crochet) :
     * <ul>
     *   <li>{@code [FEAT_xxx] msg} — format structuré posé par {@link #format(String, String)} ;</li>
     *   <li>{@code #FEAT_xxx msg} — préfixe texte DÉJÀ utilisé par de nombreux émetteurs existants.</li>
     * </ul>
     * Le groupe 1 capture le format {@code [FEAT_xxx]}, le groupe 2 le format {@code #FEAT_xxx}.
     */
    private static final Pattern TAGGED = Pattern.compile(
            "^(?:\\d{2}:\\d{2}:\\d{2} )?(?:\\[(FEAT_[0-9A-Za-z_.]+)\\]|#(FEAT_[0-9A-Za-z_.]+))\\s?(.*)$",
            Pattern.DOTALL);

    /**
     * Lot C — tag virtuel représentant les lignes <b>non taggées</b> (sans feature d'origine).
     * Permet un filtre dédié « Unfeatured » : cocher ce tag dans {@code activeTags} laisse passer
     * les lignes sans tag (au lieu de les exclure).
     */
    public static final String UNFEATURED = "UNFEATURED";

    /** @return {@code [tag] msg} ; si tag null/blank, retourne msg inchangé (non taggé). */
    public static String format(String tag, String msg) {
        if (tag == null || tag.isBlank()) {
            return msg;
        }
        return "[" + tag + "] " + (msg == null ? "" : msg);
    }

    /** @return le tag en tête de ligne (après l'heure éventuelle), normalisé sans « # »/crochets,
     *         ou null si non taggée. Reconnaît {@code [TAG]} et {@code #FEAT_xxx}. */
    public static String parseTag(String line) {
        if (line == null) {
            return null;
        }
        Matcher m = TAGGED.matcher(line);
        if (!m.matches()) {
            return null;
        }
        // group(1) = format [TAG] ; group(2) = format #FEAT_xxx (déjà sans '#' dans le capture).
        return m.group(1) != null ? m.group(1) : m.group(2);
    }

    /**
     * Lot C — logique de filtrage combinée (pure, headless) : une ligne passe si
     * <ul>
     *   <li>le filtre par tag est satisfait : {@code allActive} vrai, OU le tag de la ligne est
     *       dans {@code activeTags} — les lignes <b>non taggées</b> sont traitées comme portant le
     *       tag virtuel {@link #UNFEATURED} (filtre dédié « Unfeatured ») ;</li>
     *   <li>ET le filtre texte est satisfait (délégué à {@code ArcConsoleFilter}).</li>
     * </ul>
     *
     * @param line        la ligne (éventuellement horodatée et taggée)
     * @param allActive   true si le toggle « Tous » est actif (pas de filtre par tag)
     * @param activeTags  les tags (clés de feature) cochés — ignoré si allActive
     * @param textFilter  le filtre texte courant (termes AND) — null/vide = pas de filtre texte
     * @return true si la ligne doit être affichée
     */
    public static boolean passesFilter(String line, boolean allActive, Set<String> activeTags,
            String textFilter) {
        if (line == null) {
            return false;
        }
        if (!allActive) {
            String tag = parseTag(line);
            // Les lignes non taggées portent le tag virtuel UNFEATURED (filtre dédié).
            String effective = (tag == null) ? UNFEATURED : tag;
            if (activeTags == null || !activeTags.contains(effective)) {
                return false;
            }
        }
        return org.artec.archi.console.ArcConsoleFilter.matches(line,
                textFilter == null ? "" : textFilter);
    }
}
