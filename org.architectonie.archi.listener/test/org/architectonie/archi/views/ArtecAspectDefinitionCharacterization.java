package org.architectonie.archi.views;

import java.util.List;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Lot 4G.1 — Caractérisation headless de {@link ArtecAspectDefinition} :
 * symbolisation, détection d'aspect actif (vue) et appartenance des properties
 * (cœur du filtrage par aspect). Sans SWT.
 */
public final class ArtecAspectDefinitionCharacterization {

    private static int checks;
    private static int failures;

    private ArtecAspectDefinitionCharacterization() {
    }

    public static void main(String[] args) {
        run("Symbolisation et labels", ArtecAspectDefinitionCharacterization::symbols);
        run("Appartenance des properties (filtrage)", ArtecAspectDefinitionCharacterization::ownsProperty);
        run("Détection d'aspect actif", ArtecAspectDefinitionCharacterization::detection);
        run("Éligibilité et état 3 états (revue R1)", ArtecAspectDefinitionCharacterization::states);
        run("fromKey", ArtecAspectDefinitionCharacterization::fromKey);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArtecAspectDefinition : " + checks + " checks");
    }

    private static void symbols() {
        checkEquals("✓ Task", ArtecAspectDefinition.TASK.toggleLabel(), "toggle Task");
        checkEquals("⚠ Risk", ArtecAspectDefinition.RISK.toggleLabel(), "toggle Risk");
        checkEquals("◉ Observable", ArtecAspectDefinition.OBS.toggleLabel(), "toggle Observable");
        checkEquals("⇄ ADR", ArtecAspectDefinition.ADR.toggleLabel(), "toggle ADR");
        checkEquals("task", ArtecAspectDefinition.TASK.getAspectKey(), "clé task");
        checkEquals("risk", ArtecAspectDefinition.RISK.getAspectKey(), "clé risk");
        checkEquals(4, ArtecAspectDefinition.values().length, "4 aspects déclarés");
    }

    private static void ownsProperty() {
        // TASK
        check(ArtecAspectDefinition.TASK.ownsProperty("@task.Label"), "@task.Label → task");
        check(ArtecAspectDefinition.TASK.ownsProperty("@task.Completion"), "@task.Completion → task");
        check(ArtecAspectDefinition.TASK.ownsProperty("task.Label"), "task.Label (sans @) → task");
        check(!ArtecAspectDefinition.TASK.ownsProperty("@risk.X"), "@risk.X ↛ task");
        check(!ArtecAspectDefinition.TASK.ownsProperty("@natural.Id"), "@natural.Id ↛ task");
        // RISK
        check(ArtecAspectDefinition.RISK.ownsProperty("@risk.Level"), "@risk.Level → risk");
        check(ArtecAspectDefinition.RISK.ownsProperty("@aspect.riskable"), "marqueur @aspect.riskable → risk");
        check(!ArtecAspectDefinition.RISK.ownsProperty("@task.Label"), "@task.Label ↛ risk");
        // OBS
        check(ArtecAspectDefinition.OBS.ownsProperty("@obs.uri"), "@obs.uri → obs");
        // 4G.1 (revue) : forme canonique legacy "Obs.*" (constantes IArcResourceSimplObservable).
        check(ArtecAspectDefinition.OBS.ownsProperty("Obs.update"), "Obs.update → obs");
        check(ArtecAspectDefinition.OBS.ownsProperty("Obs.status"), "Obs.status → obs");
        check(ArtecAspectDefinition.OBS.ownsProperty("Obs.pressure.delay"), "Obs.pressure.delay → obs");
        // 4G.1 : "@obs" sans point ne matche plus largement.
        check(!ArtecAspectDefinition.OBS.ownsProperty("@observer"), "@observer ↛ obs");
        check(!ArtecAspectDefinition.OBS.ownsProperty("@obs2"), "@obs2 ↛ obs");
        check(!ArtecAspectDefinition.OBS.ownsProperty("@task.Label"), "@task.Label ↛ obs");
        // ADR
        check(ArtecAspectDefinition.ADR.ownsProperty("@adr.Title"), "@adr.Title → adr");
        check(ArtecAspectDefinition.ADR.ownsProperty("@aspect.adr"), "marqueur @aspect.adr → adr");
        // Revue « 3 états » (mineure) : les marqueurs SANS point final sont des matches EXACTS —
        // "@aspect.riskableX" ne doit plus être matché par "@aspect.riskable".
        check(!ArtecAspectDefinition.RISK.ownsProperty("@aspect.riskableX"),
                "@aspect.riskableX ↛ risk (marqueur exact)");
        check(!ArtecAspectDefinition.ADR.ownsProperty("@aspect.adrX"),
                "@aspect.adrX ↛ adr (marqueur exact)");
        check(ArtecAspectDefinition.RISK.ownsProperty("risk.Level"), "risk.Level (sans @) → risk");
        // commun
        check(!ArtecAspectDefinition.TASK.ownsProperty(null), "clé null → false");
        check(!ArtecAspectDefinition.TASK.ownsProperty(""), "clé vide → false");
    }

    private static void detection() {
        // Entité sans rien : aucun aspect actif.
        IArchimateElement bare = IArchimateFactory.eINSTANCE.createImplementationEvent();
        bare.setName("Bare");
        check(ArtecAspectDefinition.activeAspectsOn(bare).isEmpty(), "entité nue : aucun aspect");

        // Entité avec une property @task.* : task actif.
        IArchimateElement withTask = IArchimateFactory.eINSTANCE.createImplementationEvent();
        withTask.setName("T");
        addProp(withTask, "@task.Label", "X");
        List<ArtecAspectDefinition> actives = ArtecAspectDefinition.activeAspectsOn(withTask);
        check(actives.contains(ArtecAspectDefinition.TASK), "property @task.* → task actif");
        check(!actives.contains(ArtecAspectDefinition.RISK), "pas risk");
        checkEquals(1, actives.size(), "un seul aspect actif");

        // Entité avec le profil arc.ArcRisk : risk actif (même sans property).
        IArchimateElement withRiskProfile = IArchimateFactory.eINSTANCE.createImplementationEvent();
        withRiskProfile.setName("R");
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName("arc.ArcRisk");
        withRiskProfile.getProfiles().add(profile);
        check(ArtecAspectDefinition.RISK.isActiveOn(withRiskProfile), "profil arc.ArcRisk → risk actif");
        check(!ArtecAspectDefinition.TASK.isActiveOn(withRiskProfile), "pas task");

        // Entité avec profil arc.ArcTaskEvent : task actif via profil.
        IArchimateElement withTe = IArchimateFactory.eINSTANCE.createImplementationEvent();
        withTe.setName("TE");
        IProfile teProfile = IArchimateFactory.eINSTANCE.createProfile();
        teProfile.setName("arc.ArcTaskEvent");
        withTe.getProfiles().add(teProfile);
        check(ArtecAspectDefinition.TASK.isActiveOn(withTe), "profil arc.ArcTaskEvent → task actif");

        // Multi-aspects : task + adr.
        IArchimateElement multi = IArchimateFactory.eINSTANCE.createImplementationEvent();
        multi.setName("M");
        addProp(multi, "@task.Label", "X");
        addProp(multi, "@adr.Title", "Y");
        List<ArtecAspectDefinition> multiActives = ArtecAspectDefinition.activeAspectsOn(multi);
        check(multiActives.contains(ArtecAspectDefinition.TASK), "multi : task");
        check(multiActives.contains(ArtecAspectDefinition.ADR), "multi : adr");
        checkEquals(2, multiActives.size(), "multi : 2 aspects");

        // null concept.
        check(!ArtecAspectDefinition.TASK.isActiveOn(null), "concept null → false");
        check(ArtecAspectDefinition.activeAspectsOn(null).isEmpty(), "activeAspectsOn(null) vide");

        // 4G.1 (revue) : une property legacy "Obs.*" (sans @) rend OBS actif.
        IArchimateElement withObsLegacy = IArchimateFactory.eINSTANCE.createImplementationEvent();
        withObsLegacy.setName("OL");
        addProp(withObsLegacy, "Obs.status", "OK");
        check(ArtecAspectDefinition.OBS.isActiveOn(withObsLegacy), "property Obs.status → OBS actif");
        check(ArtecAspectDefinition.activeAspectsOn(withObsLegacy).contains(ArtecAspectDefinition.OBS),
                "activeAspectsOn détecte OBS via Obs.*");
    }

    /**
     * Revue « 3 états » R1 — l'activation réelle PRIME sur l'éligibilité de type, et OBS est
     * éligible sur tout concept (relations incluses).
     */
    private static void states() {
        // Élément éligible non activé → ELIGIBLE_INACTIVE.
        IArchimateElement event = IArchimateFactory.eINSTANCE.createImplementationEvent();
        check(ArtecAspectDefinition.TASK.stateOn(event) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ImplementationEvent nu : TASK éligible-inactif");
        check(ArtecAspectDefinition.RISK.stateOn(event) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "ImplementationEvent nu : RISK inéligible");
        check(ArtecAspectDefinition.ADR.stateOn(event) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "ImplementationEvent nu : ADR inéligible");
        check(ArtecAspectDefinition.OBS.stateOn(event) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ImplementationEvent nu : OBS éligible-inactif (observable → tout)");

        // Constraint nue → RISK éligible-inactif.
        IArchimateElement constraint = IArchimateFactory.eINSTANCE.createConstraint();
        check(ArtecAspectDefinition.RISK.stateOn(constraint) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "Constraint nue : RISK éligible-inactif");

        // Outcome nu → ADR éligible-inactif, TASK inéligible.
        IArchimateElement outcome = IArchimateFactory.eINSTANCE.createOutcome();
        check(ArtecAspectDefinition.ADR.stateOn(outcome) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "Outcome nu : ADR éligible-inactif");
        check(ArtecAspectDefinition.TASK.stateOn(outcome) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "Outcome nu : TASK inéligible");

        // R1 : élément NON éligible mais portant une property de l'aspect → ACTIVE (prime).
        IArchimateElement riskedEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProp(riskedEvent, "@risk.Level", "high");
        check(ArtecAspectDefinition.RISK.stateOn(riskedEvent) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 : ImplementationEvent portant @risk.* → RISK ACTIVE (prime sur inéligibilité)");

        // R1 : relation portant Obs.status → OBS ACTIVE (les relations ne sont pas des éléments).
        IArchimateConcept relation = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        addProp(relation, "Obs.status", "OK");
        check(ArtecAspectDefinition.OBS.stateOn(relation) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 : relation portant Obs.status → OBS ACTIVE");
        check(ArtecAspectDefinition.OBS.isActiveOn(relation), "R1 : OBS détecté actif sur relation");

        // R1 : relation NUE → OBS ELIGIBLE_INACTIVE (observable → tout concept), autres INELIGIBLE.
        IArchimateConcept bareRelation = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        check(ArtecAspectDefinition.OBS.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "R1 : relation nue → OBS éligible-inactif (observable → tout)");
        check(ArtecAspectDefinition.TASK.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "R1 : relation nue → TASK inéligible");
        check(ArtecAspectDefinition.RISK.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "R1 : relation nue → RISK inéligible");

        // Élément éligible ET activé → ACTIVE.
        IArchimateElement taskEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProp(taskEvent, "@task.Label", "X");
        check(ArtecAspectDefinition.TASK.stateOn(taskEvent) == ArtecAspectDefinition.AspectState.ACTIVE,
                "ImplementationEvent portant @task.* → TASK ACTIVE");

        // null → INELIGIBLE.
        check(ArtecAspectDefinition.TASK.stateOn(null) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "concept null → INELIGIBLE");
        check(!ArtecAspectDefinition.OBS.isEligibleOn(null), "isEligibleOn(null) → false");
    }

    private static void fromKey() {
        check(ArtecAspectDefinition.fromKey("task") == ArtecAspectDefinition.TASK, "fromKey task");
        check(ArtecAspectDefinition.fromKey("risk") == ArtecAspectDefinition.RISK, "fromKey risk");
        check(ArtecAspectDefinition.fromKey("obs") == ArtecAspectDefinition.OBS, "fromKey obs");
        check(ArtecAspectDefinition.fromKey("adr") == ArtecAspectDefinition.ADR, "fromKey adr");
        check(ArtecAspectDefinition.fromKey("inconnu") == null, "fromKey inconnu → null");
        check(ArtecAspectDefinition.fromKey(null) == null, "fromKey null → null");
    }

    private static void addProp(IArchimateConcept concept, String key, String value) {
        IProperty p = IArchimateFactory.eINSTANCE.createProperty();
        p.setKey(key);
        p.setValue(value);
        concept.getProperties().add(p);
    }

    private static void run(String name, Runnable test) {
        try {
            test.run();
            System.out.println("OK — " + name);
        } catch (Throwable failure) {
            failures++;
            System.out.println("FAIL — " + name + " : " + failure.getMessage());
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        check(expected == null ? actual == null : expected.equals(actual),
                message + " : expected=<" + expected + "> but was=<" + actual + ">");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
