package org.architectonie.archi.views;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProperty;

/**
 * Lot U1 (2026-12-23) — caractérisation headless de deux arbitrages utilisateur :
 * <ul>
 *   <li><b>A+B — casse de la partie attribuée</b> : « @obs.status » et « @obs.Status »
 *       désignent la même property. Lecture/matching TOLÉRANTS
 *       ({@link ArcArchiProperties#keysEquivalent}, {@code findPropertyByKey}, étape 2ter de
 *       {@code getArobasedPropertyOrAsIsAndMigratePossibly}) ; création CANONIQUE
 *       ({@link ArcArchiProperties#canonicalizeForCreation} : Majuscule sur le 1er caractère
 *       de la partie attribuée, appliqué dans {@code createAndAddProperty} /
 *       {@code createOrReplaceProperty} — donc aussi via {@code setProperty}) ;</li>
 *   <li><b>C1 — « @uri » transverse dynamique</b> : une clé référée EN VALEUR (mécanisme
 *       existant {@code is_refering_uri} : « @obs.uri » = « @uri ») est présentée dans tous
 *       les aspects qui l'exploitent — {@link ArtecAspectDefinition#aspectsExploitingInValue},
 *       {@link ArcPropertiesView#matchesAspectFilter} étendu, {@link ArtecAspectDefinition#ownerOf}
 *       étape 3 (coloration).</li>
 * </ul>
 */
public final class ArcUriCaseCharacterization {

    private static int checks;

    private ArcUriCaseCharacterization() {
    }

    public static void main(String[] args) {
        keysEquivalentCases();
        canonicalizeForCreationCases();
        lenientReadFindsCaseVariants();
        creationIsCanonicalAndDeduplicated();
        uriReferencedInValueExploitedByAspects();
        uriFilterAndOwner();
        System.out.println("OK ArcUriCase U1 : " + checks + " checks");
    }

    // _____ A — keysEquivalent _____

    private static void keysEquivalentCases() {
        check(ArcArchiProperties.keysEquivalent("@obs.status", "@obs.Status"),
                "keysEquivalent — @obs.status ≡ @obs.Status (partie attribuée)");
        check(ArcArchiProperties.keysEquivalent("Obs.status", "@obs.Status"),
                "keysEquivalent — forme legacy Obs.* ≡ @obs.* (scheme normalisé)");
        check(!ArcArchiProperties.keysEquivalent("@obs.status", "@risk.status"),
                "keysEquivalent — schemes différents ↛ équivalents");
        check(ArcArchiProperties.keysEquivalent("@uri", "@uri"), "keysEquivalent — @uri ≡ @uri");
        check(ArcArchiProperties.keysEquivalent("@uri", "uri"), "keysEquivalent — @uri ≡ uri (legacy)");
        check(!ArcArchiProperties.keysEquivalent("@uri", "@obs.uri"), "keysEquivalent — @uri ↛ @obs.uri");
        check(ArcArchiProperties.keysEquivalent(null, null), "keysEquivalent — null ≡ null");
        check(!ArcArchiProperties.keysEquivalent("@obs.status", null), "keysEquivalent — clé ↛ null");
        checkEquals("@obs", ArcArchiProperties.schemeOf("@obs.status"), "schemeOf");
        checkEquals("status", ArcArchiProperties.attributedPartOf("@obs.status"), "attributedPartOf");
        checkEquals("", ArcArchiProperties.attributedPartOf("@uri"), "attributedPartOf sans point = \"\"");
    }

    // _____ B — canonicalizeForCreation _____

    private static void canonicalizeForCreationCases() {
        checkEquals("@obs.Status", ArcArchiProperties.canonicalizeForCreation("@obs.status"),
                "canonicalize — minuscule → Majuscule");
        checkEquals("@obs.Status", ArcArchiProperties.canonicalizeForCreation("@obs.Status"),
                "canonicalize — déjà canonique inchangé");
        checkEquals("@uri", ArcArchiProperties.canonicalizeForCreation("@uri"),
                "canonicalize — clé sans point (@uri) inchangée");
        checkEquals("@obs.", ArcArchiProperties.canonicalizeForCreation("@obs."),
                "canonicalize — point final inchangé");
        checkEquals(null, ArcArchiProperties.canonicalizeForCreation(null), "canonicalize — null");
    }

    // _____ A — lecture tolérante _____

    private static void lenientReadFindsCaseVariants() {
        IArchimateElement el = newElement();
        addProperty(el, "@obs.status", "OK");
        // Choix chirurgical lot U1 : findPropertyByKey reste STRICT (mécaniques internes :
        // migration T3, suppression, merge) — la tolérance de casse vit dans le chemin de
        // LECTURE (étape 2ter de getArobasedPropertyOrAsIsAndMigratePossibly) et le matching.
        check(ArcArchiProperties.findPropertyByKey(el, "@obs.Status") == null,
                "findPropertyByKey — strict conservé (mécaniques internes préservées)");
        checkEquals("OK", ArcLightArcOnArchiElement.getProperty(el, "@obs.Status"),
                "getProperty (chemin principal, étape 2ter) — « @obs.Status » lit « @obs.status »");
        checkEquals("OK", ArcLightArcOnArchiElement.getProperty(el, "@obs.status"),
                "getProperty — forme stockée lue directement");
        // Forme legacy non arobasée.
        IArchimateElement el2 = newElement();
        addProperty(el2, "Obs.status", "LEGACY");
        checkEquals("LEGACY", ArcLightArcOnArchiElement.getProperty(el2, "@obs.Status"),
                "getProperty — forme legacy « Obs.status » lue via « @obs.Status » (2ter, sans migration)");
    }

    // _____ B — création canonique et dédupliquée _____

    private static void creationIsCanonicalAndDeduplicated() {
        IArchimateElement el = newElement();
        IProperty created = ArcArchiProperties.createAndAddProperty(el, "@obs.status", "x");
        checkEquals("@obs.Status", created.getKey(),
                "createAndAddProperty — clé persistée canonicalisée « @obs.Status »");

        // via setProperty (chemin setArobasedProperty) : même canonicalisation.
        IArchimateElement el2 = newElement();
        ArcLightArcOnArchiElement.setProperty(el2, "@obs.uri", "file:///tmp/a");
        checkEquals("file:///tmp/a", findValue(el2, "@obs.Uri"),
                "setProperty — « @obs.uri » persisté canonicalisé « @obs.Uri »");

        // Écriture même forme : pas de doublon (comportement strict pré-U1 préservé).
        IArchimateElement el3 = newElement();
        addProperty(el3, "@obs.status", "ancienne");
        ArcLightArcOnArchiElement.setProperty(el3, "@obs.status", "nouvelle");
        checkEquals(1, el3.getProperties().size(), "setProperty — même forme : pas de doublon");
        checkEquals("nouvelle", findValue(el3, "@obs.status"),
                "setProperty — la property existante est mise à jour");

        // Clé sans point : inchangée.
        IArchimateElement el4 = newElement();
        ArcArchiProperties.createAndAddProperty(el4, "uri", "file:///tmp/b");
        checkEquals("file:///tmp/b", findValue(el4, "@uri"), "createAndAddProperty — « uri » → « @uri » inchangé");

        // Lot U1/R1 — écriture d'une VARIANTE de casse arobée : mise à jour sur place (pas de doublon).
        IArchimateElement el5 = newElement();
        addProperty(el5, "@obs.Status", "ancienne");
        ArcLightArcOnArchiElement.setProperty(el5, "@obs.status", "nouvelle");
        checkEquals(1, el5.getProperties().size(),
                "setProperty — variante de casse arobée : pas de doublon (findPropertyByKeyForWrite)");
        checkEquals("nouvelle", findValue(el5, "@obs.Status"),
                "setProperty — la property existante est mise à jour (forme de clé préservée)");

        // Lot U1/R1 — une clé legacy RAW n'est JAMAIS matchée à l'écriture (migration T3 préservée).
        IArchimateElement el6 = newElement();
        addProperty(el6, "task.WorkPoints", "480");
        ArcLightArcOnArchiElement.setProperty(el6, "@task.WorkPoints", "960");
        check(findValue(el6, "task.WorkPoints") != null && findValue(el6, "@task.WorkPoints") != null,
                "setProperty — clé legacy raw non matchée à l'écriture : la forme arobée est créée (T3 préservé)");
    }

    // _____ C1 — « @uri » référé en valeur, exploité par les aspects _____

    private static void uriReferencedInValueExploitedByAspects() {
        IArchimateElement el = newElement();
        addProperty(el, "@obs.uri", "@uri");           // la valeur RÉFÈRE la property @uri
        addProperty(el, "@uri", "file:///tmp/x");       // la property @uri elle-même

        java.util.List<ArtecAspectDefinition> exploitants =
                ArtecAspectDefinition.aspectsExploitingInValue(el, "@uri");
        check(exploitants.contains(ArtecAspectDefinition.OBS),
                "C1 — Observable exploite @uri (via la valeur de @obs.uri)");
        check(!exploitants.contains(ArtecAspectDefinition.TASK),
                "C1 — Task n'exploite pas @uri ici");

        // Autre aspect référent : @cmd.Main valorisé « @uri ».
        IArchimateElement el2 = newElement();
        addProperty(el2, "@cmd.Main", "@uri");
        addProperty(el2, "@uri", "file:///tmp/y");
        check(ArtecAspectDefinition.aspectsExploitingInValue(el2, "@uri").contains(ArtecAspectDefinition.CMD),
                "C1 — Commandable exploite @uri (via la valeur de @cmd.Main)");

        // Multi-références : les deux aspects exploitent, ownerOf prend le 1er (ordre enum).
        IArchimateElement el3 = newElement();
        addProperty(el3, "@obs.uri", "@uri");
        addProperty(el3, "@cmd.Main", "@uri");
        addProperty(el3, "@uri", "file:///tmp/z");
        java.util.List<ArtecAspectDefinition> multi = ArtecAspectDefinition.aspectsExploitingInValue(el3, "@uri");
        check(multi.contains(ArtecAspectDefinition.OBS) && multi.contains(ArtecAspectDefinition.CMD),
                "C1 — multi-références : OBS et CMD exploittent tous deux @uri");
        checkEquals(ArtecAspectDefinition.OBS, ArtecAspectDefinition.ownerOf("@uri", el3),
                "C1 — ownerOf @uri multi-référencé → 1er aspect (OBS, ordre enum)");
    }

    // _____ C1 — filtre et coloration _____

    private static void uriFilterAndOwner() {
        IArchimateElement el = newElement();
        addProperty(el, "@obs.uri", "@uri");
        addProperty(el, "@uri", "file:///tmp/x");
        addProperty(el, "@task.Label", "une tâche");

        check(ArcPropertiesView.matchesAspectFilter("@uri", ArtecAspectDefinition.OBS, el),
                "filtre — @uri passe le filtre Observable (référé en valeur)");
        check(!ArcPropertiesView.matchesAspectFilter("@uri", ArtecAspectDefinition.TASK, el),
                "filtre — @uri ne passe PAS le filtre Task");
        check(ArcPropertiesView.matchesAspectFilter("@obs.uri", ArtecAspectDefinition.OBS, el),
                "filtre — @obs.uri passe le filtre Observable (préfixe, inchangé)");
        check(ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.TASK, el),
                "filtre — @task.Label passe le filtre Task (inchangé)");
        check(ArcPropertiesView.matchesAspectFilter("@uri", null, el), "filtre — null = Tous");

        checkEquals(ArtecAspectDefinition.OBS, ArtecAspectDefinition.ownerOf("@uri", el),
                "ownerOf — @uri coloré comme Observable (plus gris hors registre)");
        checkEquals(ArtecAspectDefinition.OBS, ArtecAspectDefinition.ownerOf("@obs.uri", el),
                "ownerOf — @obs.uri → Observable (préfixe)");

        // Sans référence en valeur : @uri reste hors registre.
        IArchimateElement vide = newElement();
        addProperty(vide, "@uri", "file:///tmp/seul");
        check(ArtecAspectDefinition.ownerOf("@uri", vide) == null,
                "ownerOf — @uri sans référent en valeur → null (hors registre)");
        check(!ArcPropertiesView.matchesAspectFilter("@uri", ArtecAspectDefinition.OBS, vide),
                "filtre — @uri sans référent ne passe pas le filtre Observable");
    }

    // _____ Helpers _____

    private static IArchimateElement newElement() {
        IArchimateElement el = IArchimateFactory.eINSTANCE.createImplementationEvent();
        el.setName("el-" + Math.abs(System.nanoTime() % 100000));
        return el;
    }

    private static void addProperty(IArchimateElement el, String key, String value) {
        IProperty p = IArchimateFactory.eINSTANCE.createProperty();
        p.setKey(key);
        p.setValue(value);
        el.getProperties().add(p);
    }

    private static String findValue(IArchimateElement el, String key) {
        for (IProperty p : el.getProperties()) {
            if (key.equals(p.getKey())) {
                return p.getValue();
            }
        }
        return null;
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " — attendu=<" + expected + "> reçu=<" + actual + ">");
        }
    }
}
