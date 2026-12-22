package org.artec.activators;

import java.util.Set;

/**
 * Lot C — harnais headless pour {@link ArcLogTag} (tag d'origine des logs + filtrage combiné
 * feature/texte). Prouve le parsing (avec/sans préfixe horaire) et la logique de filtrage.
 * Exécution : main simple, exit 1 si un check échoue.
 */
public class ArcLogTagHarness {

    static int passed = 0, failed = 0;

    static void check(String name, boolean cond) {
        if (cond) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println("FAIL " + name);
        }
    }

    public static void main(String[] args) {
        // format
        check("format taggé", "[FEAT_024] hello".equals(ArcLogTag.format("FEAT_024", "hello")));
        check("format tag null -> inchangé", "hello".equals(ArcLogTag.format(null, "hello")));
        check("format tag blank -> inchangé", "hello".equals(ArcLogTag.format("  ", "hello")));

        // parseTag
        check("parse simple", "FEAT_024".equals(ArcLogTag.parseTag("[FEAT_024] hello")));
        check("parse avec heure", "FEAT_024".equals(ArcLogTag.parseTag("10:30:46 [FEAT_024] hello")));
        check("parse non taggé -> null", ArcLogTag.parseTag("hello") == null);
        check("parse heure seule -> null", ArcLogTag.parseTag("10:30:46 hello") == null);
        check("parse null -> null", ArcLogTag.parseTag(null) == null);

        // passesFilter — toggle « Tous » actif : tout passe (si filtre texte vide)
        check("Tous actif laisse passer", ArcLogTag.passesFilter("10:30:46 [FEAT_024] hi", true, Set.of(), ""));
        check("Tous actif laisse passer non taggé", ArcLogTag.passesFilter("hello", true, Set.of(), ""));

        // passesFilter — filtre par tag actif
        check("filtre tag : match", ArcLogTag.passesFilter("[FEAT_024] hi", false, Set.of("FEAT_024"), ""));
        check("filtre tag : match avec heure", ArcLogTag.passesFilter("10:30:46 [FEAT_024] hi", false, Set.of("FEAT_024"), ""));
        check("filtre tag : autre tag exclu", !ArcLogTag.passesFilter("[FEAT_030] hi", false, Set.of("FEAT_024"), ""));
        check("filtre tag : non taggé exclu", !ArcLogTag.passesFilter("hello", false, Set.of("FEAT_024"), ""));
        check("filtre tag : plusieurs tags cochés", ArcLogTag.passesFilter("[FEAT_030] hi", false, Set.of("FEAT_024", "FEAT_030"), ""));

        // passesFilter — combinaison tag ET texte
        check("tag+texte : les deux matchent", ArcLogTag.passesFilter("[FEAT_024] hello world", false, Set.of("FEAT_024"), "hello"));
        check("tag+texte : texte exclut", !ArcLogTag.passesFilter("[FEAT_024] hello", false, Set.of("FEAT_024"), "zzz"));
        check("tag+texte : tag exclut malgré texte", !ArcLogTag.passesFilter("[FEAT_030] hello", false, Set.of("FEAT_024"), "hello"));

        // passesFilter — filtre dédié « Unfeatured » (lignes non taggées)
        check("Unfeatured : non taggée passe si coché", ArcLogTag.passesFilter("hello", false, Set.of(ArcLogTag.UNFEATURED), ""));
        check("Unfeatured : non taggée avec heure passe si coché", ArcLogTag.passesFilter("10:30:46 hello", false, Set.of(ArcLogTag.UNFEATURED), ""));
        check("Unfeatured : non taggée exclue si non coché", !ArcLogTag.passesFilter("hello", false, Set.of("FEAT_024"), ""));
        check("Unfeatured : ligne taggée ne passe pas avec UNFEATURED seul", !ArcLogTag.passesFilter("[FEAT_024] hi", false, Set.of(ArcLogTag.UNFEATURED), ""));
        check("Unfeatured : combiné avec une feature", ArcLogTag.passesFilter("hello", false, Set.of(ArcLogTag.UNFEATURED, "FEAT_024"), ""));

        System.out.println("RESULT passed=" + passed + " failed=" + failed);
        if (failed > 0) {
            System.exit(1);
        }
    }
}
