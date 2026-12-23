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
        run("Aspects généralisés CMD/PATH/REPRES/PROJ (2026-12-22)", ArtecAspectDefinitionCharacterization::generalized);
        run("fromKey", ArtecAspectDefinitionCharacterization::fromKey);
        run("Lot M1 — catégories Aspects/Spécialisations & scoping Journey", ArtecAspectDefinitionCharacterization::m1CategoriesAndScoping);
        run("Lot M2 — propriétaire des properties (coloration Name)", ArtecAspectDefinitionCharacterization::ownerOf);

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
        checkEquals(10, ArtecAspectDefinition.values().length,
                "10 entrées déclarées (7 aspects + 3 spécialisations ADR/Journey/Technical Process — lots M1+M2)");
        // Lot « aspects généralisés » (2026-12-22) — symboles validés utilisateur : ⌘ ➔ ▣ ⧉.
        checkEquals("⌘ Commandable", ArtecAspectDefinition.CMD.toggleLabel(), "toggle Commandable");
        checkEquals("➔ Pathable", ArtecAspectDefinition.PATH.toggleLabel(), "toggle Pathable");
        checkEquals("▣ Representable", ArtecAspectDefinition.REPRES.toggleLabel(), "toggle Representable");
        checkEquals("⧉ Projectionable", ArtecAspectDefinition.PROJ.toggleLabel(), "toggle Projectionable");
        checkEquals("cmd", ArtecAspectDefinition.CMD.getAspectKey(), "clé cmd");
        checkEquals("path", ArtecAspectDefinition.PATH.getAspectKey(), "clé path");
        checkEquals("repres", ArtecAspectDefinition.REPRES.getAspectKey(), "clé repres");
        checkEquals("projection", ArtecAspectDefinition.PROJ.getAspectKey(), "clé projection");
        // Feature de référence PROPRE à chaque aspect (tooltip).
        checkEquals("#FEAT_0020", ArtecAspectDefinition.CMD.featureRef(), "featureRef Commandable");
        checkEquals("#FEAT_0023", ArtecAspectDefinition.PATH.featureRef(), "featureRef Pathable");
        checkEquals("#FEAT_0016", ArtecAspectDefinition.REPRES.featureRef(),
                "featureRef Representable (FEAT_0016 en attendant FEAT_039 — backlog)");
        checkEquals("#FEAT_0024_1_1", ArtecAspectDefinition.PROJ.featureRef(), "featureRef Projectionable");
        check(ArtecAspectDefinition.CMD.tooltipText().contains("#FEAT_0020"),
                "tooltip Commandable référence sa propre feature #FEAT_0020");
        check(ArtecAspectDefinition.PROJ.tooltipText().contains("#FEAT_0024_1_1"),
                "tooltip Projectionable référence #FEAT_0024_1_1");
        // Lot M1 — spécialisations : symbole, clé, feature propre, catégorie, tooltip dédié.
        checkEquals("↻ Journey", ArtecAspectDefinition.JOURNEY.toggleLabel(), "toggle Journey");
        checkEquals("journey", ArtecAspectDefinition.JOURNEY.getAspectKey(), "clé journey");
        checkEquals("#FEAT_0013", ArtecAspectDefinition.JOURNEY.featureRef(), "featureRef Journey");
        checkEquals("#FEAT_0028", ArtecAspectDefinition.ADR.featureRef(), "featureRef ADR (FEAT_028 propre)");
        checkEquals(ArtecAspectDefinition.AspectCategory.SPECIALISATION, ArtecAspectDefinition.ADR.category(),
                "ADR en catégorie SPECIALISATION (lot M1)");
        checkEquals(ArtecAspectDefinition.AspectCategory.SPECIALISATION, ArtecAspectDefinition.JOURNEY.category(),
                "Journey en catégorie SPECIALISATION (lot M1)");
        checkEquals(ArtecAspectDefinition.AspectCategory.ASPECT, ArtecAspectDefinition.TASK.category(),
                "Task reste en catégorie ASPECT");
        checkEquals(ArtecAspectDefinition.AspectCategory.ASPECT, ArtecAspectDefinition.RISK.category(),
                "Risk reste en catégorie ASPECT (arbitrage utilisateur)");
        check(ArtecAspectDefinition.JOURNEY.tooltipText().contains("Spécialisation"),
                "tooltip Journey dit « Spécialisation » (pas « Aspect »)");
        check(ArtecAspectDefinition.ADR.tooltipText().contains("Spécialisation"),
                "tooltip ADR dit « Spécialisation »");
        check(ArtecAspectDefinition.TASK.tooltipText().contains("Aspect"),
                "tooltip Task dit « Aspect »");
        check(ArtecAspectDefinition.JOURNEY.isProfileScoped(), "Journey scopée par profil");
        check(!ArtecAspectDefinition.ADR.isProfileScoped(), "ADR non scopée par profil");
        check(!ArtecAspectDefinition.TASK.isProfileScoped(), "Task non scopée par profil");
        // Lot M2 — spécialisation Technical Process (FEAT_041, entité transférée vers artec-archi).
        checkEquals("⚙ Technical Process", ArtecAspectDefinition.TECHNICAL_PROCESS.toggleLabel(), "toggle Technical Process");
        checkEquals("technicalprocess", ArtecAspectDefinition.TECHNICAL_PROCESS.getAspectKey(), "clé technicalprocess");
        checkEquals("#FEAT_041", ArtecAspectDefinition.TECHNICAL_PROCESS.featureRef(), "featureRef Technical Process");
        checkEquals(ArtecAspectDefinition.AspectCategory.SPECIALISATION, ArtecAspectDefinition.TECHNICAL_PROCESS.category(),
                "Technical Process en catégorie SPECIALISATION (lot M2)");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.tooltipText().contains("Spécialisation"),
                "tooltip Technical Process dit « Spécialisation »");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.tooltipText().contains("#FEAT_041"),
                "tooltip Technical Process référence #FEAT_041");
        check(!ArtecAspectDefinition.TECHNICAL_PROCESS.isProfileScoped(), "Technical Process non scopée par profil (comme ADR)");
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
        // Lot M2 — Technical Process : formes couvertes (arbitrage utilisateur 2026-12-23).
        // Forme RÉELLEMENT persistée = @technicalProcess.Statut (getOrEnforceArobaseName met
        // en minuscule la 1re lettre après @) — découverte par harnais ; variantes de casse
        // legacy couvertes aussi, sans migration.
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("@technicalProcess.Statut"),
                "@technicalProcess.Statut (forme persistée normalisée) → technicalprocess");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("@TechnicalProcess.Statut"),
                "@TechnicalProcess.Statut (variante de casse) → technicalprocess");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("TechnicalProcess.Statut"),
                "TechnicalProcess.Statut (legacy sans @) → technicalprocess");
        check(!ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("@task.Label"), "@task.Label ↛ technicalprocess");
        check(!ArtecAspectDefinition.TASK.ownsProperty("@technicalProcess.Statut"), "@technicalProcess.Statut ↛ task");
        // Revue « 3 états » (mineure) : les marqueurs SANS point final sont des matches EXACTS —
        // "@aspect.riskableX" ne doit plus être matché par "@aspect.riskable".
        check(!ArtecAspectDefinition.RISK.ownsProperty("@aspect.riskableX"),
                "@aspect.riskableX ↛ risk (marqueur exact)");
        check(!ArtecAspectDefinition.ADR.ownsProperty("@aspect.adrX"),
                "@aspect.adrX ↛ adr (marqueur exact)");
        check(ArtecAspectDefinition.RISK.ownsProperty("risk.Level"), "risk.Level (sans @) → risk");
        // Lot « aspects généralisés » (2026-12-22) — marqueurs extraits des interfaces métier.
        // CMD (IArcCommandAble : @cmd, @cmd.Main, @cmd.Main.Details)
        check(ArtecAspectDefinition.CMD.ownsProperty("@cmd.Main"), "@cmd.Main → cmd");
        check(ArtecAspectDefinition.CMD.ownsProperty("@cmd.Main.Details"), "@cmd.Main.Details → cmd");
        check(ArtecAspectDefinition.CMD.ownsProperty("@cmd"), "marqueur exact @cmd → cmd");
        check(!ArtecAspectDefinition.CMD.ownsProperty("@cmdX"), "@cmdX ↛ cmd (marqueur exact)");
        check(!ArtecAspectDefinition.CMD.ownsProperty("@task.Label"), "@task.Label ↛ cmd");
        // PATH (IArcPathAble : @path)
        check(ArtecAspectDefinition.PATH.ownsProperty("@path"), "marqueur exact @path → path");
        check(ArtecAspectDefinition.PATH.ownsProperty("@path.x"), "@path.x → path");
        check(!ArtecAspectDefinition.PATH.ownsProperty("@pathX"), "@pathX ↛ path");
        // REPRES (IArcRepresentAble : @repres, @repres.Repro)
        check(ArtecAspectDefinition.REPRES.ownsProperty("@repres.Repro"), "@repres.Repro → repres");
        check(ArtecAspectDefinition.REPRES.ownsProperty("@repres"), "marqueur exact @repres → repres");
        check(!ArtecAspectDefinition.REPRES.ownsProperty("@represX"), "@represX ↛ repres");
        // PROJ (IArcProjectionAble : @archi.create.view.*, @archi.grouping.ref)
        check(ArtecAspectDefinition.PROJ.ownsProperty("@archi.create.view.name"),
                "@archi.create.view.name → projection");
        check(ArtecAspectDefinition.PROJ.ownsProperty("@archi.create.view.1.name"),
                "@archi.create.view.1.name (vue indicée) → projection");
        check(ArtecAspectDefinition.PROJ.ownsProperty("@archi.create.view.2.filter"),
                "@archi.create.view.2.filter → projection");
        check(ArtecAspectDefinition.PROJ.ownsProperty("@archi.create.view.folder.path"),
                "@archi.create.view.folder.path → projection");
        check(ArtecAspectDefinition.PROJ.ownsProperty("@archi.grouping.ref"), "@archi.grouping.ref → projection");
        check(!ArtecAspectDefinition.PROJ.ownsProperty("@archi.create.viewX"),
                "@archi.create.viewX ↛ projection");
        check(!ArtecAspectDefinition.PROJ.ownsProperty("@archi.grouping.refX"),
                "@archi.grouping.refX ↛ projection (marqueur exact)");
        // Revue rev-aspects4 R1/R6 : marqueur de CONFÉRATION de l'aspect Projectionable.
        check(ArtecAspectDefinition.PROJ.ownsProperty("@aspect.projectionable"),
                "marqueur exact @aspect.projectionable → projection");
        check(!ArtecAspectDefinition.PROJ.ownsProperty("@aspect.projectionableX"),
                "@aspect.projectionableX ↛ projection (marqueur exact)");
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

    /**
     * Lot « aspects généralisés » (2026-12-22) — éligibilités arbitrées utilisateur :
     * Commandable = UNIQUEMENT les Process (Business/Application/Technology) · Projectionable =
     * UNIQUEMENT les Grouping · Pathable/Representable = tout concept · activation prime (R1).
     */
    private static void generalized() {
        // CMD — les 3 Process sont éligibles.
        IArchimateElement businessProcess = IArchimateFactory.eINSTANCE.createBusinessProcess();
        check(ArtecAspectDefinition.CMD.stateOn(businessProcess) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "BusinessProcess nu : CMD éligible-inactif");
        IArchimateElement applicationProcess = IArchimateFactory.eINSTANCE.createApplicationProcess();
        check(ArtecAspectDefinition.CMD.stateOn(applicationProcess) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ApplicationProcess nu : CMD éligible-inactif");
        IArchimateElement technologyProcess = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        check(ArtecAspectDefinition.CMD.stateOn(technologyProcess) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "TechnologyProcess (« Implementation ») nu : CMD éligible-inactif");

        // CMD — un non-process est INELIGIBLE…
        IArchimateElement event = IArchimateFactory.eINSTANCE.createImplementationEvent();
        check(ArtecAspectDefinition.CMD.stateOn(event) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "ImplementationEvent nu : CMD inéligible (hors Process)");
        // … MAIS l'activation prime (R1) : un non-process porteur de @cmd.* reste ACTIVE.
        IArchimateElement cmdEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProp(cmdEvent, "@cmd.Main", "echo ${name}");
        check(ArtecAspectDefinition.CMD.stateOn(cmdEvent) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 : ImplementationEvent portant @cmd.Main → CMD ACTIVE (activation prime)");
        check(ArtecAspectDefinition.CMD.isActiveOn(cmdEvent), "R1 : CMD détecté actif via @cmd.Main");

        // PATH / REPRES — potentiellement tout concept (éléments ET relations).
        check(ArtecAspectDefinition.PATH.stateOn(event) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ImplementationEvent nu : PATH éligible-inactif");
        check(ArtecAspectDefinition.REPRES.stateOn(event) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ImplementationEvent nu : REPRES éligible-inactif");
        IArchimateConcept bareRelation = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        check(ArtecAspectDefinition.PATH.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "relation nue : PATH éligible-inactif (tout concept)");
        check(ArtecAspectDefinition.REPRES.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "relation nue : REPRES éligible-inactif (tout concept)");
        check(ArtecAspectDefinition.CMD.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "relation nue : CMD inéligible (pas un Process)");
        check(ArtecAspectDefinition.PROJ.stateOn(bareRelation) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "relation nue : PROJ inéligible (pas un Grouping)");

        // PROJ — restreint aux Grouping…
        IArchimateElement grouping = IArchimateFactory.eINSTANCE.createGrouping();
        check(ArtecAspectDefinition.PROJ.stateOn(grouping) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "Grouping nu : PROJ éligible-inactif");
        check(ArtecAspectDefinition.PROJ.stateOn(event) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "ImplementationEvent nu : PROJ inéligible (hors Grouping)");
        // … MAIS l'activation prime (R1) : un non-Grouping porteur de @archi.create.view.* reste ACTIVE.
        IArchimateElement projEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProp(projEvent, "@archi.create.view.name", "Vue projetée");
        check(ArtecAspectDefinition.PROJ.stateOn(projEvent) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 : ImplementationEvent portant @archi.create.view.name → PROJ ACTIVE (activation prime)");

        // Process porteur de @cmd.* → ACTIVE (éligible ET activé).
        IArchimateElement cmdProcess = IArchimateFactory.eINSTANCE.createBusinessProcess();
        addProp(cmdProcess, "@cmd.Main", "run ${name}");
        check(ArtecAspectDefinition.CMD.stateOn(cmdProcess) == ArtecAspectDefinition.AspectState.ACTIVE,
                "BusinessProcess porteur de @cmd.Main → CMD ACTIVE");

        // fromKey des nouvelles clés stables.
        check(ArtecAspectDefinition.fromKey("cmd") == ArtecAspectDefinition.CMD, "fromKey cmd");
        check(ArtecAspectDefinition.fromKey("path") == ArtecAspectDefinition.PATH, "fromKey path");
        check(ArtecAspectDefinition.fromKey("repres") == ArtecAspectDefinition.REPRES, "fromKey repres");
        check(ArtecAspectDefinition.fromKey("projection") == ArtecAspectDefinition.PROJ, "fromKey projection");

        // Revue rev-aspects4 R1/R6 — PROJ via profil et marqueur de CONFÉRATION
        // (IArcProjectionAble : conferProjectionAspect pose profil + @aspect.projectionable).
        IArchimateElement groupedProfiled = IArchimateFactory.eINSTANCE.createGrouping();
        addProfile(groupedProfiled, "arc.ArcContainerProjector");
        check(ArtecAspectDefinition.PROJ.stateOn(groupedProfiled) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 revue : Grouping avec profil arc.ArcContainerProjector → PROJ ACTIVE (profil)");
        check(ArtecAspectDefinition.PROJ.isActiveOn(groupedProfiled),
                "R1 revue : PROJ détecté actif via le profil projector");

        IArchimateElement groupedMarked = IArchimateFactory.eINSTANCE.createGrouping();
        addProp(groupedMarked, "@aspect.projectionable", "true");
        check(ArtecAspectDefinition.PROJ.stateOn(groupedMarked) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 revue : Grouping avec marqueur @aspect.projectionable (sans profil) → PROJ ACTIVE");

        // R1 prime via profil : un NON-Grouping porteur du profil projector reste ACTIVE.
        IArchimateElement eventProfiled = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProfile(eventProfiled, "arc.ArcContainerProjector");
        check(ArtecAspectDefinition.PROJ.stateOn(eventProfiled) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R1 revue : non-Grouping avec profil projector → PROJ ACTIVE (activation prime)");

        // R6 — R1 PATH/REPRES ACTIFS sur une relation porteuse (pas seulement le cas nu).
        IArchimateConcept pathRelation = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        addProp(pathRelation, "@path", "${name}");
        check(ArtecAspectDefinition.PATH.stateOn(pathRelation) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R6 : relation portant @path → PATH ACTIVE");
        IArchimateConcept represRelation = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        addProp(represRelation, "@repres.Repro", "md,json");
        check(ArtecAspectDefinition.REPRES.stateOn(represRelation) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R6 : relation portant @repres.Repro → REPRES ACTIVE");

        // R6 — CMD R1 avec le marqueur EXACT @cmd (pas seulement @cmd.Main).
        IArchimateElement cmdExactEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        addProp(cmdExactEvent, "@cmd", "echo ${name}");
        check(ArtecAspectDefinition.CMD.stateOn(cmdExactEvent) == ArtecAspectDefinition.AspectState.ACTIVE,
                "R6 : non-process portant le marqueur exact @cmd → CMD ACTIVE (activation prime)");
    }

    /** Ajoute un profil nommé à un élément (helper de test). */
    private static void addProfile(IArchimateElement element, String profileName) {
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName(profileName);
        element.getProfiles().add(profile);
    }

    /**
     * Lot M1 (2026-12-23) — catégories Aspects/Spécialisations et scoping par profil de
     * l'entrée Journey (arbitrages utilisateur : « filtre scopé par profil », ADR et Journey
     * en section Spécialisations isolée du groupe des aspects).
     */
    private static void m1CategoriesAndScoping() {
        // isSpecialisationKey — utilisé par les contributeurs de menus pour exclure les
        // spécialisations des menus d'aspects « as @ X @ ».
        check(ArtecAspectDefinition.isSpecialisationKey("adr"), "isSpecialisationKey adr");
        check(ArtecAspectDefinition.isSpecialisationKey("journey"), "isSpecialisationKey journey");
        check(!ArtecAspectDefinition.isSpecialisationKey("task"), "isSpecialisationKey task → false");
        check(!ArtecAspectDefinition.isSpecialisationKey("risk"), "isSpecialisationKey risk → false");
        check(!ArtecAspectDefinition.isSpecialisationKey("inconnu"), "isSpecialisationKey inconnu → false");
        check(!ArtecAspectDefinition.isSpecialisationKey(null), "isSpecialisationKey null → false");

        // Entité Journey : ImplementationEvent portant le profil arc.ArcJourney.
        IArchimateElement journey = IArchimateFactory.eINSTANCE.createImplementationEvent();
        journey.setName("J");
        addProfile(journey, "arc.ArcJourney");
        addProp(journey, "@task.Label", "X");

        // Entité Task simple : ImplementationEvent avec @task.* mais SANS profil Journey.
        IArchimateElement task = IArchimateFactory.eINSTANCE.createImplementationEvent();
        task.setName("T");
        addProp(task, "@task.Label", "X");

        // _____ Scoping par profil (ownsPropertyOn) _____
        check(ArtecAspectDefinition.JOURNEY.ownsPropertyOn(journey, "@task.Label"),
                "Journey : @task.Label passe SUR une entité profilée arc.ArcJourney");
        check(!ArtecAspectDefinition.JOURNEY.ownsPropertyOn(task, "@task.Label"),
                "Journey : @task.Label BLOQUÉ sur une Task sans profil Journey (scoping)");
        check(!ArtecAspectDefinition.JOURNEY.ownsPropertyOn(null, "@task.Label"),
                "Journey : concept null → bloqué");
        check(ArtecAspectDefinition.TASK.ownsPropertyOn(task, "@task.Label"),
                "Task : @task.Label passe sur une Task (non scopée)");
        check(ArtecAspectDefinition.TASK.ownsPropertyOn(journey, "@task.Label"),
                "Task : @task.Label passe aussi sur une Journey (couverture Taskable maintenue)");
        // ADR non scopée : ses préfixes filtrent sur toute entité qui les porte.
        IArchimateElement bareEvent = IArchimateFactory.eINSTANCE.createImplementationEvent();
        check(ArtecAspectDefinition.ADR.ownsPropertyOn(bareEvent, "@adr.Title"),
                "ADR (non scopée) : @adr.Title passe sur toute entité porteuse");
        check(!ArtecAspectDefinition.JOURNEY.ownsPropertyOn(journey, "@risk.X"),
                "Journey : @risk.X bloqué (hors préfixes)");

        // _____ Détection d'activation (isActiveOn) _____
        check(ArtecAspectDefinition.JOURNEY.isActiveOn(journey),
                "Journey ACTIVE sur entité profilée arc.ArcJourney");
        check(!ArtecAspectDefinition.JOURNEY.isActiveOn(task),
                "Journey INACTIVE sur une Task portant @task.* sans profil (le scoping prime)");
        check(ArtecAspectDefinition.TASK.isActiveOn(journey),
                "Task ACTIVE sur une Journey (profil arc.ArcJourney listé + @task.*)");

        // _____ États 3 états _____
        check(ArtecAspectDefinition.JOURNEY.stateOn(journey) == ArtecAspectDefinition.AspectState.ACTIVE,
                "Journey profilée → ACTIVE");
        check(ArtecAspectDefinition.JOURNEY.stateOn(task) == ArtecAspectDefinition.AspectState.ELIGIBLE_INACTIVE,
                "ImplementationEvent sans profil Journey → ELIGIBLE_INACTIVE (grisé-bleuté)");
        IArchimateElement outcome = IArchimateFactory.eINSTANCE.createOutcome();
        check(ArtecAspectDefinition.JOURNEY.stateOn(outcome) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "Outcome → Journey INELIGIBLE (hors ImplementationEvent)");
        check(ArtecAspectDefinition.JOURNEY.stateOn(null) == ArtecAspectDefinition.AspectState.INELIGIBLE,
                "concept null → Journey INELIGIBLE");

        // _____ activeAspectsOn : une Journey cumule Task (aspect) + Journey (spécialisation) _____
        List<ArtecAspectDefinition> actives = ArtecAspectDefinition.activeAspectsOn(journey);
        check(actives.contains(ArtecAspectDefinition.TASK), "Journey : Task dans les actives");
        check(actives.contains(ArtecAspectDefinition.JOURNEY), "Journey : Journey dans les actives");
        check(!actives.contains(ArtecAspectDefinition.ADR), "Journey : pas ADR");

        // fromKey des nouvelles clés.
        check(ArtecAspectDefinition.fromKey("journey") == ArtecAspectDefinition.JOURNEY, "fromKey journey");

        // _____ Lot M1.1 (point utilisateur 2) : UNE SEULE spécialisation active par entité _____
        check(ArtecAspectDefinition.activeSpecialisationOn(journey) == ArtecAspectDefinition.JOURNEY,
                "M1.1 : entité Journey → spécialisation active unique = Journey");
        check(ArtecAspectDefinition.activeSpecialisationOn(task) == null,
                "M1.1 : Task sans profil de spécialisation → aucune spécialisation active");
        IArchimateElement adrOutcome = IArchimateFactory.eINSTANCE.createOutcome();
        addProfile(adrOutcome, "arc.ArcADR");
        check(ArtecAspectDefinition.activeSpecialisationOn(adrOutcome) == ArtecAspectDefinition.ADR,
                "M1.1 : Outcome profilé arc.ArcADR → spécialisation active unique = ADR");
        IArchimateElement bare = IArchimateFactory.eINSTANCE.createImplementationEvent();
        check(ArtecAspectDefinition.activeSpecialisationOn(bare) == null,
                "M1.1 : entité nue → aucune spécialisation active");
        check(ArtecAspectDefinition.activeSpecialisationOn(null) == null,
                "M1.1 : concept null → aucune spécialisation active");
        // La spécialisation est unique alors que les aspects se cumulent : sur la Journey,
        // TASK (aspect) ET JOURNEY (spécialisation) sont actives, mais une seule spécialisation.
        check(ArtecAspectDefinition.TASK.isActiveOn(journey) && ArtecAspectDefinition.JOURNEY.isActiveOn(journey),
                "M1.1 : aspects cumulables (Task + Journey actives sur la même entité)");
        long specialisationsActives = ArtecAspectDefinition.activeAspectsOn(journey).stream()
                .filter(d -> d.category() == ArtecAspectDefinition.AspectCategory.SPECIALISATION)
                .count();
        checkEquals(1L, specialisationsActives,
                "M1.1 : une seule spécialisation active sur la Journey (règle métier)");
    }

    /** Lot M2 — ownerOf : propriétaire d'une clé pour la coloration de la colonne Name. */
    private static void ownerOf() {
        IArchimateElement bare = IArchimateFactory.eINSTANCE.createImplementationEvent();
        IArchimateElement journey = IArchimateFactory.eINSTANCE.createImplementationEvent();
        IProfile pJourney = IArchimateFactory.eINSTANCE.createProfile();
        pJourney.setName("arc.ArcJourney");
        journey.getProfiles().add(pJourney);
        IArchimateElement tp = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        IProfile pTp = IArchimateFactory.eINSTANCE.createProfile();
        pTp.setName("arc.ArcTechnicalProcess");
        tp.getProfiles().add(pTp);

        checkEquals(ArtecAspectDefinition.TECHNICAL_PROCESS,
                ArtecAspectDefinition.ownerOf("@technicalProcess.Statut", tp),
                "ownerOf @technicalProcess.Statut → Technical Process (spécialisation)");
        checkEquals(ArtecAspectDefinition.TECHNICAL_PROCESS,
                ArtecAspectDefinition.ownerOf("TechnicalProcess.Statut", null),
                "ownerOf TechnicalProcess.Statut (legacy) → Technical Process");
        checkEquals(ArtecAspectDefinition.TASK,
                ArtecAspectDefinition.ownerOf("@task.Label", bare),
                "ownerOf @task.Label sur entité nue → Task (aspect)");
        checkEquals(ArtecAspectDefinition.JOURNEY,
                ArtecAspectDefinition.ownerOf("@task.Label", journey),
                "ownerOf @task.Label sur une Journey → Journey (spécialisation scopée prioritaire)");
        checkEquals(ArtecAspectDefinition.ADR,
                ArtecAspectDefinition.ownerOf("@adr.Title", null), "ownerOf @adr.Title → ADR");
        checkEquals(ArtecAspectDefinition.RISK,
                ArtecAspectDefinition.ownerOf("@risk.Level", null), "ownerOf @risk.Level → Risk");
        check(ArtecAspectDefinition.ownerOf("@natural.Id", null) == null,
                "ownerOf @natural.Id → null (hors registre)");
        check(ArtecAspectDefinition.ownerOf("ma cle libre", null) == null,
                "ownerOf clé libre → null (hors registre)");
        check(ArtecAspectDefinition.ownerOf(null, null) == null, "ownerOf null → null");
    }

    private static void fromKey() {
        check(ArtecAspectDefinition.fromKey("task") == ArtecAspectDefinition.TASK, "fromKey task");
        check(ArtecAspectDefinition.fromKey("risk") == ArtecAspectDefinition.RISK, "fromKey risk");
        check(ArtecAspectDefinition.fromKey("obs") == ArtecAspectDefinition.OBS, "fromKey obs");
        check(ArtecAspectDefinition.fromKey("adr") == ArtecAspectDefinition.ADR, "fromKey adr");
        check(ArtecAspectDefinition.fromKey("technicalprocess") == ArtecAspectDefinition.TECHNICAL_PROCESS,
                "fromKey technicalprocess (lot M2)");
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
