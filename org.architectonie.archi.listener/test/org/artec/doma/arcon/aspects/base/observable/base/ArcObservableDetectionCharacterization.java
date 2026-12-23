package org.artec.doma.arcon.aspects.base.observable.base;

import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;

/**
 * Lot R2 (2026-12-23) — caractérisation headless de la DÉTECTION et de la RÉSOLUTION
 * de l'URI observable, suite au diagnostic utilisateur « aspect Observable conféré
 * dynamiquement à un ArcTechnicalProcess → refresh sans effet visible, alors que le profil
 * dédié ArcSimplePeriObservedFileArtefact refresh bien ».
 *
 * <p>Cause racine : {@code init_or_reint_uri} (activation dynamique) pose l'état
 * {@code @obs.uri = "@uri"} (RÉFÉRENCE arobée) + {@code @uri = <chemin littéral>}.
 * {@code findTrueObservableURI_Marker} acceptait déjà les références comme marqueur, mais
 * {@code isSimpleObservable} testait la valeur BRUTE ("@uri".length()=4, pas &gt; 5) → false →
 * le fallback d'{@code applyDecoration} ({@code isAbleViaSubArcType}) ne routait jamais
 * l'entité vers l'observation. Le profil dédié marchait car sa branche profil appelle
 * {@code createArcon} → feedback directement, sans passer par {@code isSimpleObservable}.
 *
 * <ul>
 *   <li><b>Détection R2</b> — {@code isSimpleObservable} résout les références arobées
 *       comme l'exécution : l'état d'activation dynamique EST détecté observable ;</li>
 *   <li><b>Exécution R2</b> — {@code getTrueObservableURI} teste la référence sur la
 *       VALEUR (plus sur la clé, toujours vraie pour "@obs.uri") : un littéral rangé dans
 *       {@code @obs.uri} est retourné tel quel (avant : traité comme référence → exception) ;
 *       la recherche enrichie porte sur la clé de la référence et est protégée contre null ;</li>
 *   <li><b>Non-régression</b> — repli sur {@code uri} plain (état lot R1), référence cassée,
 *       absence de properties, et absence de faux positif sur un TechnologyProcess nu.</li>
 * </ul>
 */
public final class ArcObservableDetectionCharacterization {

    private static int checks;

    private ArcObservableDetectionCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        etatActivationDynamiqueDetecteEtResolue();
        litteralDansObsUriRetourneTelQuel();
        fallbackUriPlainNonRegressionR1();
        referenceCasseeNonObservable();
        aucunePropertyNonObservable();
        routageFallbackSansFauxPositif();
        System.out.println("OK ArcObservableDetection R2 : " + checks + " checks");
    }

    // _____ Cas utilisateur : TechnologyProcess + aspect Observable conféré DYNAMIQUEMENT _____

    private static void etatActivationDynamiqueDetecteEtResolue() {
        // État exact produit par init_or_reint_uri quand aucune URI valide n'était renseignée :
        // @uri = chemin par défaut (littéral), @obs.uri = "@uri" (référence arobée).
        IArchimateElement tp = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        tp.setName("tp-aspect-dynamique");
        ArcLightArcOnArchiElement.setProperty(tp, "uri", "file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso/");
        ArcLightArcOnArchiElement.setProperty(tp, "@obs.uri", "@uri");

        checkEquals("@obs.uri", ArcSimplObservedFileArtefact.findTrueObservableURI_Marker(tp),
                "marqueur — @obs.uri retenu bien que sa valeur soit une référence");
        check(ArcSimplObservedFileArtefact.isSimpleObservable(tp),
                "détection R2 — l'état d'activation dynamique EST observable (avant R2 : false → refresh sans effet)");
        checkEquals("file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso/",
                ArcSimplObservedFileArtefact.getTrueObservableURI(tp),
                "résolution — la référence \"@uri\" est résolue vers le littéral de @uri");
        checkEquals(ArcSimplObservedFileArtefact.class, IArcResourceSimplObservable.isAbleViaSubArcType(tp),
                "routage — le fallback d'applyDecoration route désormais l'entité vers l'observation");
    }

    // _____ Exécution R2 : un LITTÉRAL dans @obs.uri n'est plus traité comme une référence _____

    private static void litteralDansObsUriRetourneTelQuel() {
        IArchimateElement el = newArtifact("litteral-obs-uri");
        ArcLightArcOnArchiElement.setProperty(el, "@obs.uri", "file:///tmp/artec-r2-litteral.txt");

        check(ArcSimplObservedFileArtefact.isSimpleObservable(el),
                "détection — un littéral dans @obs.uri est observable");
        checkEquals("file:///tmp/artec-r2-litteral.txt",
                ArcSimplObservedFileArtefact.getTrueObservableURI(el),
                "exécution R2 — le littéral de @obs.uri est retourné TEL QUEL (avant R2 : traité comme référence → exception)");
    }

    // _____ Non-régression R1 : repli sur la property "uri" plain _____

    private static void fallbackUriPlainNonRegressionR1() {
        IArchimateElement el = newArtifact("uri-plain");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file:///tmp/artec-r2-plain.txt");

        checkEquals("uri", ArcSimplObservedFileArtefact.findTrueObservableURI_Marker(el),
                "marqueur — repli sur \"uri\" plain quand @obs.uri absent");
        check(ArcSimplObservedFileArtefact.isSimpleObservable(el),
                "détection — l'état lot R1 (uri plain) reste observable");
        checkEquals("file:///tmp/artec-r2-plain.txt",
                ArcSimplObservedFileArtefact.getTrueObservableURI(el),
                "résolution — uri plain littéral retourné tel quel");
    }

    // _____ Référence cassée : marqueur présent mais cible absente ou trop courte _____

    private static void referenceCasseeNonObservable() {
        IArchimateElement sansCible = newArtifact("ref-sans-cible");
        ArcLightArcOnArchiElement.setProperty(sansCible, "@obs.uri", "@uri");

        checkEquals("@obs.uri", ArcSimplObservedFileArtefact.findTrueObservableURI_Marker(sansCible),
                "marqueur — la référence seule suffit comme marqueur");
        check(!ArcSimplObservedFileArtefact.isSimpleObservable(sansCible),
                "détection — référence cassée (cible absente) → NON observable");
        try {
            ArcSimplObservedFileArtefact.getTrueObservableURI(sansCible);
            check(false, "exécution — référence cassée doit lever IllegalStateException");
        } catch (IllegalStateException attendu) {
            check(true, "exécution — référence cassée → IllegalStateException (feedback erreur en IHM), pas de NPE");
        }

        IArchimateElement cibleCourte = newArtifact("ref-cible-courte");
        ArcLightArcOnArchiElement.setProperty(cibleCourte, "uri", "abc");
        ArcLightArcOnArchiElement.setProperty(cibleCourte, "@obs.uri", "@uri");
        check(!ArcSimplObservedFileArtefact.isSimpleObservable(cibleCourte),
                "détection — référence résolue vers une valeur trop courte (≤ 5) → NON observable");
    }

    // _____ Aucune property : rien à détecter, rien à router _____

    private static void aucunePropertyNonObservable() {
        IArchimateElement el = newArtifact("nu");
        check(ArcSimplObservedFileArtefact.findTrueObservableURI_Marker(el) == null,
                "marqueur — aucune property → pas de marqueur");
        check(!ArcSimplObservedFileArtefact.isSimpleObservable(el),
                "détection — aucune property → NON observable");
        check(ArcSimplObservedFileArtefact.getTrueObservableURI(el) == null,
                "résolution — aucune property → null (pas d'exception)");
    }

    // _____ Routage du fallback : pas de faux positif sur une entité nue _____

    private static void routageFallbackSansFauxPositif() {
        IArchimateElement tpNu = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        tpNu.setName("tp-nu");
        check(IArcResourceSimplObservable.isAbleViaSubArcType(tpNu) == null,
                "routage — un TechnologyProcess SANS @obs.* n'est PAS routé observable (pas de faux positif)");

        IArchimateElement dmoSource = newArtifact("pour-dmo");
        ArcLightArcOnArchiElement.setProperty(dmoSource, "@obs.uri", "@uri");
        ArcLightArcOnArchiElement.setProperty(dmoSource, "uri", "file:///tmp/artec-r2-dmo.txt");
        com.archimatetool.model.IDiagramModelArchimateObject dmo =
                IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmo.setArchimateConcept(dmoSource);
        checkEquals(ArcSimplObservedFileArtefact.class, IArcResourceSimplObservable.isAbleViaSubArcType(dmo),
                "routage — la variante DMO du fallback résout aussi la référence");
    }

    // _____ Helpers _____

    private static IArchimateElement newArtifact(String name) {
        IArchimateElement el = IArchimateFactory.eINSTANCE.createArtifact();
        el.setName(name + "-" + Math.abs(System.nanoTime() % 100000));
        return el;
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
