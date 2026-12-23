package org.artec.doma.arcon.aspects.base.observable.base;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.artec.doma.arcon.ObservationEvent;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProperty;

/**
 * Lot R3 (2026-12-23) — caractérisation headless de la séparation <b>I/O pure (pool)</b> /
 * <b>écritures EMF (thread UI)</b> introduite pour corriger le « Invalid thread access »
 * (SWTException) de l'observation forcée : les écritures Obs.* faites depuis le pool
 * Iridium déclenchaient des notifications EMF synchrones qui réveillaient les listeners
 * Archi/GEF sur le mauvais thread.
 *
 * <ul>
 *   <li><b>Invariant central</b> — {@code executeOneObservationIO(true)} ne produit
 *       AUCUNE écriture EMF : snapshot des properties + documentation strictement
 *       inchangé, alors que l'I/O a bien eu lieu (event « alive ») ;</li>
 *   <li><b>Phase persist</b> — {@code persistIOResult} écrit Obs.update + Obs.status
 *       (« alive ») — l'état final équivalent à l'ancien chemin monolithique ;</li>
 *   <li><b>Équivalence</b> — chemin composé {@code execute_one_observation(true)}
 *       (inchangé pour les appelants UI) vs chemin split IO+persist : même état final ;</li>
 *   <li><b>Throttle</b> — via le chemin split, le stub est retourné sans aucune
 *       écriture recorded (persist ne touche à rien) ;</li>
 *   <li><b>Échec</b> — URI absente : la phase IO lève IllegalStateException SANS écrire ;
 *       le chemin composé écrit Obs.status="fail" (STATUS_FAILURE) puis relance ;</li>
 *   <li><b>Non-régression R2</b> — l'état d'activation dynamique (@obs.uri="@uri")
 *       est résolu par la phase IO, toujours sans écriture EMF.</li>
 * </ul>
 */
public final class ArcObservationIOPhaseCharacterization {

    private static int checks;

    private ArcObservationIOPhaseCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        Path tempFile = Files.createTempFile("arc-r3-io", ".txt");
        Files.writeString(tempFile, "contenu observable R3");
        try {
            phaseIOZeroEcritureEMF(tempFile);
            phasePersistEcritLesStatuses(tempFile);
            equivalenceCheminComposeVsSplit(tempFile);
            throttleViaCheminSplit(tempFile);
            echecSansEcriturePuisFailureCompose(tempFile);
            nonRegressionR2ViaPhaseIO(tempFile);
        } finally {
            Files.deleteIfExists(tempFile);
        }
        System.out.println("OK ArcObservationIOPhase R3 : " + checks + " checks");
    }

    // _____ Invariant central : la phase I/O n'écrit RIEN dans le modèle EMF _____

    private static void phaseIOZeroEcritureEMF(Path tempFile) throws Exception {
        IArchimateElement el = newObservableElement(tempFile, Instant.now(), "60000");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);
        Map<String, String> avant = snapshot(el);

        ArcSimplObservedFileArtefact.ObservationIOResult io = arcon.executeOneObservationIO(true);

        check(io.event != null, "IO — un event est produit");
        checkEquals("alive", (String) io.event.getAttributes().get("status"),
                "IO — le fichier existant est observé vivant");
        checkEquals(avant, snapshot(el),
                "IO — INVARIANT R3 : AUCUNE écriture EMF (properties + documentation strictement inchangées)");
        check(io.dateToWrite != null && io.statusToWrite != null,
                "IO — les écritures sont bien DIFFÉRÉES dans le résultat (date + statut)");
    }

    // _____ Phase persist : appliquer les écritures différées _____

    private static void phasePersistEcritLesStatuses(Path tempFile) throws Exception {
        IArchimateElement el = newObservableElement(tempFile, Instant.now(), "60000");
        String dateAvant = ArcLightArcOnArchiElement.getProperty(el, "Obs.update");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);

        ArcSimplObservedFileArtefact.ObservationIOResult io = arcon.executeOneObservationIO(true);
        arcon.persistIOResult(io);

        checkEquals("alive", ArcLightArcOnArchiElement.getProperty(el, "Obs.status"),
                "persist — Obs.status persisté « alive »");
        String dateApres = ArcLightArcOnArchiElement.getProperty(el, "Obs.update");
        check(dateApres != null && !dateApres.equals(dateAvant),
                "persist — Obs.update a été MISE À JOUR");
        checkEquals(io.event.getTimestamp().toString(), dateApres,
                "persist — Obs.update correspond au timestamp de l'event");
    }

    // _____ Équivalence : chemin composé (appelants UI historiques) vs chemin split _____

    private static void equivalenceCheminComposeVsSplit(Path tempFile) throws Exception {
        Instant stub = Instant.now().minusSeconds(3600);
        IArchimateElement elA = newObservableElement(tempFile, stub, "60000");
        IArchimateElement elB = newObservableElement(tempFile, stub, "60000");

        ArcSimplObservedFileArtefact arconA = new ArcSimplObservedFileArtefact(elA);
        ObservationEvent eventA = arconA.execute_one_observation(true); // chemin composé

        ArcSimplObservedFileArtefact arconB = new ArcSimplObservedFileArtefact(elB);
        ArcSimplObservedFileArtefact.ObservationIOResult ioB = arconB.executeOneObservationIO(true);
        arconB.persistIOResult(ioB);                                    // chemin split

        checkEquals("alive", (String) eventA.getAttributes().get("status"),
                "equivalence — chemin composé : event « alive »");
        checkEquals(ArcLightArcOnArchiElement.getProperty(elA, "Obs.status"),
                ArcLightArcOnArchiElement.getProperty(elB, "Obs.status"),
                "equivalence — même Obs.status final (composé vs split)");
        check(!ArcLightArcOnArchiElement.getProperty(elA, "Obs.update").equals(stub.toString())
                && !ArcLightArcOnArchiElement.getProperty(elB, "Obs.update").equals(stub.toString()),
                "equivalence — Obs.update mis à jour dans les DEUX chemins");
    }

    // _____ Throttle via le chemin split : stub retourné, zéro écriture _____

    private static void throttleViaCheminSplit(Path tempFile) throws Exception {
        Instant stub = Instant.now();
        IArchimateElement el = newObservableElement(tempFile, stub, "60000");
        String dateAvant = ArcLightArcOnArchiElement.getProperty(el, "Obs.update");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);

        ArcSimplObservedFileArtefact.ObservationIOResult io = arcon.executeOneObservationIO(false); // non forcé

        check(io.event != null && io.event.getTimestamp().equals(stub),
                "throttle — le STUB rechargé depuis Obs.update est retourné");
        check(io.dateToWrite == null && io.statusToWrite == null,
                "throttle — aucune écriture différée enregistrée");
        arcon.persistIOResult(io);
        checkEquals(dateAvant, ArcLightArcOnArchiElement.getProperty(el, "Obs.update"),
                "throttle — persist ne touche à RIEN (Obs.update inchangée)");
    }

    // _____ Échec : phase IO sans écriture, chemin composé écrit FAILURE _____

    private static void echecSansEcriturePuisFailureCompose(Path tempFile) throws Exception {
        IArchimateElement el = newElement("sans-uri");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);
        Map<String, String> avant = snapshot(el);

        try {
            arcon.executeOneObservationIO(true);
            check(false, "echec — la phase IO doit lever IllegalStateException (URI absente)");
        } catch (IllegalStateException attendu) {
            check(true, "echec — phase IO lève IllegalStateException");
        }
        checkEquals(avant, snapshot(el),
                "echec — INVARIANT R3 : la phase IO en échec n'a PAS écrit (pas de Obs.status « fail » depuis le pool)");

        // Chemin composé (thread UI) : écrit STATUS_FAILURE puis relance — comportement R1 préservé.
        IArchimateElement el2 = newElement("sans-uri-2");
        ArcSimplObservedFileArtefact arcon2 = new ArcSimplObservedFileArtefact(el2);
        try {
            arcon2.execute_one_observation(true);
            check(false, "echec — le chemin composé doit relancer l'exception");
        } catch (IllegalStateException attendu) {
            check(true, "echec — chemin composé relance IllegalStateException");
        }
        checkEquals("fail", ArcLightArcOnArchiElement.getProperty(el2, "Obs.status"),
                "echec — chemin composé : Obs.status persisté « fail » (STATUS_FAILURE)");
    }

    // _____ Non-régression R2 : état d'activation dynamique résolu par la phase IO _____

    private static void nonRegressionR2ViaPhaseIO(Path tempFile) throws Exception {
        IArchimateElement el = newElement("dynamique-r2");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file://" + tempFile.toAbsolutePath());
        ArcLightArcOnArchiElement.setProperty(el, "@obs.uri", "@uri");
        ArcSimplObservedFileArtefact arcon = new ArcSimplObservedFileArtefact(el);
        Map<String, String> avant = snapshot(el);

        ArcSimplObservedFileArtefact.ObservationIOResult io = arcon.executeOneObservationIO(true);

        check(io.event != null && "alive".equals(io.event.getAttributes().get("status")),
                "R2 — la référence @obs.uri=\"@uri\" est résolue par la phase IO (event « alive »)");
        checkEquals(avant, snapshot(el),
                "R2 — INVARIANT R3 : toujours zéro écriture EMF en phase IO");
    }

    // _____ Helpers _____

    /** Élément observable : URI fichier + date d'observation + délai de pression. */
    private static IArchimateElement newObservableElement(Path tempFile, Instant lastObservation, String pressureDelayMs) {
        IArchimateElement el = newElement("observable-r3");
        ArcLightArcOnArchiElement.setProperty(el, "uri", "file://" + tempFile.toAbsolutePath());
        ArcLightArcOnArchiElement.setProperty(el, "Obs.update", lastObservation.toString());
        ArcLightArcOnArchiElement.setProperty(el, "Obs.pressure.delay", pressureDelayMs);
        return el;
    }

    private static IArchimateElement newElement(String name) {
        IArchimateElement el = IArchimateFactory.eINSTANCE.createArtifact();
        el.setName(name + "-" + Math.abs(System.nanoTime() % 100000));
        return el;
    }

    /** Snapshot complet de l'état EMF observable : properties (clé→valeur) + documentation. */
    private static Map<String, String> snapshot(IArchimateElement el) {
        Map<String, String> snap = new LinkedHashMap<>();
        for (IProperty p : el.getProperties()) {
            snap.put(p.getKey(), p.getValue());
        }
        snap.put("$documentation$", el.getDocumentation());
        return snap;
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
