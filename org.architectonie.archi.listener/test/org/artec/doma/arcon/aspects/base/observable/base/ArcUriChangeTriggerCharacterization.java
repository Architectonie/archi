package org.artec.doma.arcon.aspects.base.observable.base;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProperty;

/**
 * Lot R4 (2026-12-23) — caractérisation headless du déclencheur de ré-observation au
 * changement de {@code @uri} ({@code UriChangeTriggerAdapter}), corrigeant le constat
 * utilisateur « un update de @uri n'update pas Obs.update » :
 *
 * <ul>
 *   <li><b>R4.1 clé tolérante</b> — {@code isUriKey} accepte « uri » (legacy) ET
 *       « @uri » (canonique U1) ; avant, {@code "uri".equals(key)} ne matchait jamais
 *       les properties canonisées → le déclencheur ne se tirait jamais ;</li>
 *   <li><b>Déclenchement réel</b> — un SET EMF sur la property canonique « @uri»
 *       déclenche une observation forcée qui écrit Obs.update + Obs.status ;</li>
 *   <li><b>R4.3 force</b> — avec un stub récent et un délai de pression de 60 s, le
 *       déclencheur bypass le throttle (le chemin stub n'aurait rien écrit) ;</li>
 *   <li><b>R4.2 dédup</b> — 3 constructions sur le même élément → 1 seul adapter ;</li>
 *   <li><b>Guard init</b> — les écritures internes de @uri pendant
 *       {@code init_or_reint_uri} (nettoyage d'auto-référence) ne déclenchent PAS
 *       d'observation réentrante.</li>
 * </ul>
 */
public final class ArcUriChangeTriggerCharacterization {

    private static int checks;

    private ArcUriChangeTriggerCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        Path fileA = Files.createTempFile("arc-r4-a", ".txt");
        Path fileB = Files.createTempFile("arc-r4-b", ".txt");
        Files.writeString(fileA, "A");
        Files.writeString(fileB, "B");
        try {
            cleToléranteR41();
            setCanoniqueDeclencheObservationForcee(fileA, fileB);
            forceBypassLeThrottle(fileA, fileB);
            dedupUnSeulAdapterParElement(fileA);
            guardInitPasDeReentrance();
        } finally {
            Files.deleteIfExists(fileA);
            Files.deleteIfExists(fileB);
        }
        System.out.println("OK ArcUriChangeTrigger R4 : " + checks + " checks");
    }

    // _____ R4.1 : tolérance de clé _____

    private static void cleToléranteR41() {
        check(ArcSimplObservedFileArtefact.isUriKey("uri"), "R4.1 — « uri » legacy match");
        check(ArcSimplObservedFileArtefact.isUriKey("@uri"), "R4.1 — « @uri » canonique match (le cas U1 qui ne matchait plus)");
        check(ArcSimplObservedFileArtefact.isUriKey("@Uri"), "R4.1 — tolérance de casse");
        check(!ArcSimplObservedFileArtefact.isUriKey("@obs.uri"), "R4.1 — « @obs.uri » ne match PAS");
        check(!ArcSimplObservedFileArtefact.isUriKey("Obs.update"), "R4.1 — « Obs.update » ne match PAS");
        check(!ArcSimplObservedFileArtefact.isUriKey("@obs.Update"), "R4.1 — « @obs.Update » ne match PAS");
        check(!ArcSimplObservedFileArtefact.isUriKey(null), "R4.1 — null ne match pas");
        check(!ArcSimplObservedFileArtefact.isUriKey("xuri"), "R4.1 — « xuri » ne match pas");
    }

    // _____ Un SET sur la property canonique « @uri » déclenche une observation forcée _____

    private static void setCanoniqueDeclencheObservationForcee(Path fileA, Path fileB) {
        IArchimateElement el = newElement("trigger");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file://" + fileA.toAbsolutePath());
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el); // attache le déclencheur

        check(ArcLightArcOnArchiElement.getProperty(el, "Obs.status") == null,
                "construction seule — AUCUNE observation spontanée");

        IProperty uriProp = findProperty(el, "@uri");
        check(uriProp != null, "setup — la property persistée est bien la forme canonique « @uri »");

        uriProp.setValue("file://" + fileB.toAbsolutePath()); // SET EMF → déclencheur

        checkEquals("alive", ArcLightArcOnArchiElement.getProperty(el, "Obs.status"),
                "trigger — le SET de « @uri » canonique a déclenché une observation (Obs.status écrit)");
        check(ArcLightArcOnArchiElement.getProperty(el, "Obs.update") != null,
                "trigger — Obs.update a été mis à jour (le constat utilisateur est corrigé)");
    }

    // _____ R4.3 : le déclencheur FORCE — bypass du throttle _____

    private static void forceBypassLeThrottle(Path fileA, Path fileB) {
        IArchimateElement el = newElement("force");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file://" + fileA.toAbsolutePath());
        Instant stub = Instant.now();
        ArcLightArcOnArchiElement.setProperty(el, "Obs.update", stub.toString());
        ArcLightArcOnArchiElement.setProperty(el, "Obs.pressure.delay", "60000"); // throttle actif 60 s
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el); // recharge le stub
        String dateAvant = ArcLightArcOnArchiElement.getProperty(el, "Obs.update");

        findProperty(el, "@uri").setValue("file://" + fileB.toAbsolutePath());

        // Sans force, le throttle (stub récent, délai 60 s) aurait retourné le stub SANS rien écrire.
        checkEquals("alive", ArcLightArcOnArchiElement.getProperty(el, "Obs.status"),
                "force — Obs.status écrit malgré le throttle actif (le chemin stub n'écrit rien)");
        check(!ArcLightArcOnArchiElement.getProperty(el, "Obs.update").equals(dateAvant),
                "force — Obs.update mis à jour malgré le throttle actif");
    }

    // _____ R4.2 : dédup — un seul déclencheur par élément _____

    private static void dedupUnSeulAdapterParElement(Path fileA) {
        IArchimateElement el = newElement("dedup");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file://" + fileA.toAbsolutePath());
        new ArcSimplObservedFileArtefact(el);
        new ArcSimplObservedFileArtefact(el);
        new ArcSimplObservedFileArtefact(el);
        checkEquals(1, countUriTriggerAdapters(el),
                "dédup — 3 constructions → 1 seul UriChangeTriggerAdapter (fuite R3 corrigée)");
    }

    // _____ Guard : les écritures internes de init_or_reint_uri ne déclenchent rien _____

    private static void guardInitPasDeReentrance() {
        IArchimateElement el = newElement("guard-init");
        // Auto-référence : init_or_reint_uri la nettoie en écrivant @uri="" puis la valeur
        // par défaut — deux SET internes sur la property « @uri » existante.
        ArcLightArcOnArchiElement.setProperty(el, "uri", "@uri");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);

        ArcSimplObservedFileArtefact.init_or_reint_uri(arcon);

        check(ArcLightArcOnArchiElement.getProperty(el, "uri") != null,
                "guard — init a bien régularisé @uri (travail fait)");
        check(ArcLightArcOnArchiElement.getProperty(el, "Obs.status") == null,
                "guard — les SET internes de @uri pendant init n'ont PAS déclenché d'observation réentrante");
    }

    // _____ Helpers _____

    private static IArchimateElement newElement(String name) {
        IArchimateElement el = IArchimateFactory.eINSTANCE.createArtifact();
        el.setName(name + "-" + Math.abs(System.nanoTime() % 100000));
        return el;
    }

    /** Trouve la IProperty par clé EXACTE (pinnne la forme canonique persistée). */
    private static IProperty findProperty(IArchimateElement el, String key) {
        for (IProperty p : el.getProperties()) {
            if (key.equals(p.getKey())) {
                return p;
            }
        }
        return null;
    }

    private static int countUriTriggerAdapters(IArchimateElement el) {
        int count = 0;
        for (org.eclipse.emf.common.notify.Adapter a : el.eAdapters()) {
            if (a.getClass().getSimpleName().equals("UriChangeTriggerAdapter")) {
                count++;
            }
        }
        return count;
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
