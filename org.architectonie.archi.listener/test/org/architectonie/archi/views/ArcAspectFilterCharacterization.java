package org.architectonie.archi.views;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProfile;

/**
 * Lot 4G.2 — Caractérisation headless de la logique pure du filtre d'aspect dans
 * {@link ArcPropertiesView} : mono-sélection ({@code nextAspectFilter}) et appartenance
 * ({@code matchesAspectFilter}). Sans SWT.
 *
 * <p>Lot M1 (2026-12-23) : variante {@code matchesAspectFilter} à 3 arguments, scopée par le
 * concept courant — une spécialisation scopée par profil (Journey) ne filtre ses properties
 * que sur les entités portant son profil.</p>
 */
public final class ArcAspectFilterCharacterization {

    private static int checks;
    private static int failures;

    private ArcAspectFilterCharacterization() {
    }

    public static void main(String[] args) {
        run("Mono-sélection (nextAspectFilter)", ArcAspectFilterCharacterization::monoSelection);
        run("Appartenance (matchesAspectFilter)", ArcAspectFilterCharacterization::matching);
        run("Lot M1 — scoping par profil (matchesAspectFilter 3 args)", ArcAspectFilterCharacterization::scopedMatching);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcAspectFilter : " + checks + " checks");
    }

    private static void monoSelection() {
        // Depuis "Tous", cliquer un aspect le sélectionne.
        check(ArcPropertiesView.nextAspectFilter(null, ArtecAspectDefinition.TASK) == ArtecAspectDefinition.TASK,
                "Tous + clic Task → Task");
        // Changer d'aspect.
        check(ArcPropertiesView.nextAspectFilter(ArtecAspectDefinition.TASK, ArtecAspectDefinition.RISK)
                == ArtecAspectDefinition.RISK, "Task + clic Risk → Risk");
        // Re-cliquer l aspekt actif ramène à "Tous".
        check(ArcPropertiesView.nextAspectFilter(ArtecAspectDefinition.TASK, ArtecAspectDefinition.TASK) == null,
                "Task + re-clic Task → Tous");
        // Cliquer "Tous" (null) ramène à "Tous".
        check(ArcPropertiesView.nextAspectFilter(ArtecAspectDefinition.TASK, null) == null,
                "Task + clic Tous → Tous");
        check(ArcPropertiesView.nextAspectFilter(null, null) == null, "Tous + clic Tous → Tous");
        // Chaque aspect est sélectionnable.
        for (ArtecAspectDefinition a : ArtecAspectDefinition.values()) {
            check(ArcPropertiesView.nextAspectFilter(null, a) == a, "Tous + clic " + a.getAspectKey());
        }
    }

    private static void matching() {
        // "Tous" (null) laisse tout passer.
        check(ArcPropertiesView.matchesAspectFilter("@task.Label", null), "Tous : @task.Label passe");
        check(ArcPropertiesView.matchesAspectFilter("@risk.X", null), "Tous : @risk.X passe");
        check(ArcPropertiesView.matchesAspectFilter(null, null), "Tous : clé null passe");

        // Filtre Task.
        check(ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.TASK),
                "Task : @task.Label passe");
        check(ArcPropertiesView.matchesAspectFilter("@task.Completion", ArtecAspectDefinition.TASK),
                "Task : @task.Completion passe");
        check(!ArcPropertiesView.matchesAspectFilter("@risk.X", ArtecAspectDefinition.TASK),
                "Task : @risk.X bloqué");
        check(!ArcPropertiesView.matchesAspectFilter("@adr.Title", ArtecAspectDefinition.TASK),
                "Task : @adr.Title bloqué");
        check(!ArcPropertiesView.matchesAspectFilter(null, ArtecAspectDefinition.TASK),
                "Task : clé null bloquée");

        // Filtre Risk.
        check(ArcPropertiesView.matchesAspectFilter("@risk.Level", ArtecAspectDefinition.RISK),
                "Risk : @risk.Level passe");
        check(ArcPropertiesView.matchesAspectFilter("@aspect.riskable", ArtecAspectDefinition.RISK),
                "Risk : marqueur passe");
        check(!ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.RISK),
                "Risk : @task.Label bloqué");

        // Filtre OBS / ADR.
        check(ArcPropertiesView.matchesAspectFilter("@obs.uri", ArtecAspectDefinition.OBS), "OBS : @obs.uri passe");
        // 4G.1 (revue) : forme canonique legacy "Obs.*" couverte.
        check(ArcPropertiesView.matchesAspectFilter("Obs.update", ArtecAspectDefinition.OBS), "OBS : Obs.update passe");
        check(ArcPropertiesView.matchesAspectFilter("Obs.status", ArtecAspectDefinition.OBS), "OBS : Obs.status passe");
        check(ArcPropertiesView.matchesAspectFilter("Obs.pressure.delay", ArtecAspectDefinition.OBS),
                "OBS : Obs.pressure.delay passe");
        // 4G.1 : "@obs" sans point ne doit plus matcher largement.
        check(!ArcPropertiesView.matchesAspectFilter("@observer", ArtecAspectDefinition.OBS),
                "OBS : @observer bloqué (faux positif latent retiré)");
        check(!ArcPropertiesView.matchesAspectFilter("@obs2", ArtecAspectDefinition.OBS),
                "OBS : @obs2 bloqué");
        check(ArcPropertiesView.matchesAspectFilter("@adr.Title", ArtecAspectDefinition.ADR), "ADR : @adr.Title passe");
        check(!ArcPropertiesView.matchesAspectFilter("@obs.uri", ArtecAspectDefinition.ADR),
                "ADR : @obs.uri bloqué");
    }

    /**
     * Lot M1 — filtrage scopé par le concept courant : l'entrée Journey (spécialisation scopée
     * par profil) ne laisse passer {@code @task.*} que sur les entités portant le profil
     * {@code arc.ArcJourney}.
     */
    private static void scopedMatching() {
        // Entité Journey : ImplementationEvent + profil arc.ArcJourney.
        IArchimateElement journey = IArchimateFactory.eINSTANCE.createImplementationEvent();
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName("arc.ArcJourney");
        journey.getProfiles().add(profile);

        // Entité Task simple : ImplementationEvent sans profil Journey.
        IArchimateElement task = IArchimateFactory.eINSTANCE.createImplementationEvent();

        check(ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.JOURNEY, journey),
                "M1 : Journey filtre @task.Label SUR une entité profilée arc.ArcJourney");
        check(!ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.JOURNEY, task),
                "M1 : Journey filtre @task.Label BLOQUÉ sur une Task sans profil Journey");
        check(!ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.JOURNEY, null),
                "M1 : Journey filtre bloqué sans concept (variante 2 args déléguée)");
        check(!ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.JOURNEY),
                "M1 : variante 2 args avec Journey → bloqué (concept null)");
        check(ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.TASK, task),
                "M1 : Task filtre @task.Label sur une Task (non scopée)");
        check(ArcPropertiesView.matchesAspectFilter("@task.Label", ArtecAspectDefinition.TASK, journey),
                "M1 : Task filtre @task.Label sur une Journey (couverture Taskable maintenue)");
        check(ArcPropertiesView.matchesAspectFilter("@adr.Title", ArtecAspectDefinition.ADR, task),
                "M1 : ADR (non scopée) filtre @adr.Title sur toute entité porteuse");
        check(ArcPropertiesView.matchesAspectFilter("@risk.X", null, journey),
                "M1 : « Tous » (null) laisse tout passer, même scopé");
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

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
