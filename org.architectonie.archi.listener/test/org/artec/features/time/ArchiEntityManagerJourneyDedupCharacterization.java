package org.artec.features.time;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Caractérisation headless de la réserve R2 : {@link ArchiEntityManager#find_or_create_Unique_Journey}
 * ne doit PLUS créer de doublon de Journey quotidienne lorsqu'une Journey legacy non
 * normalisée existe déjà (depuis E4, {@code new ArcJourney(el)} ne la renomme plus
 * automatiquement, donc la recherche par nom exact ne la trouvait plus).
 *
 * <p>Seul le chemin « trouvé » est exercé headless : il retourne tôt, sans toucher au
 * CommandStack ni au modèle actif (la création effective reste couverte par les tests
 * d'intégration workbench).</p>
 */
public final class ArchiEntityManagerJourneyDedupCharacterization {

    private static int checks;

    private ArchiEntityManagerJourneyDedupCharacterization() {
    }

    public static void main(String[] args) throws Throwable {
        findsLegacyDatedJourneyWithoutCreatingDuplicate();
        findsLegacyUndatedProfiledJourneyWithoutCreatingDuplicate();
        findsExactNormalizedNameWithoutCreatingDuplicate();
        System.out.println("OK ArchiEntityManager Journey dedup : " + checks + " checks");
    }

    private static void findsLegacyDatedJourneyWithoutCreatingDuplicate() throws Throwable {
        String today = LocalDate.now().toString();
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy = newLegacyJourney("Revue " + today);
        addProperty(legacy, "@task.Date", today);
        attach(model, legacy);
        String before = snapshot(legacy);
        int elementCountBefore = ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size();

        ArcJourney journey = ArchiEntityManager.INSTANCE.find_or_create_Unique_Journey(model);

        check(journey != null, "Dédup R2 — une Journey est retournée");
        checkSame(legacy, journey.getArchimateConcept(),
                "Dédup R2 — la Journey legacy non normalisée est RÉUTILISÉE (pas de doublon)");
        checkEquals(elementCountBefore, ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size(),
                "Dédup R2 — aucun nouvel élément créé dans le modèle");
        checkEquals(before, snapshot(legacy),
                "Dédup R2 — le legacy n'est pas muté (ni renommé, ni migré)");
    }

    private static void findsLegacyUndatedProfiledJourneyWithoutCreatingDuplicate() throws Throwable {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy = newLegacyJourney("Mon suivi quotidien");
        attach(model, legacy);
        String before = snapshot(legacy);
        int elementCountBefore = ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size();

        ArcJourney journey = ArchiEntityManager.INSTANCE.find_or_create_Unique_Journey(model);

        checkSame(legacy, journey.getArchimateConcept(),
                "Dédup R2 — une Journey legacy non datée profilée arc.ArcJourney est réutilisée");
        checkEquals(elementCountBefore, ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size(),
                "Dédup R2 (non daté) — aucun nouvel élément créé");
        checkEquals(before, snapshot(legacy), "Dédup R2 (non daté) — le legacy n'est pas muté");
    }

    private static void findsExactNormalizedNameWithoutCreatingDuplicate() throws Throwable {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        // Journey créée par l'ancien chemin search-or-create : ImplementationEvent simple,
        // sans profil, portant le nom normalisé du jour.
        IArchimateElement normalized = IArchimateFactory.eINSTANCE.createImplementationEvent();
        normalized.setName(ArcJourney.give_ActualNameOfJourney());
        normalized.setId("id-normalized-journey");
        attach(model, normalized);
        int elementCountBefore = ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size();

        ArcJourney journey = ArchiEntityManager.INSTANCE.find_or_create_Unique_Journey(model);

        checkSame(normalized, journey.getArchimateConcept(),
                "Dédup R2 — le nom normalisé exact est retrouvé (compatibilité ancien chemin)");
        checkEquals(elementCountBefore, ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().size(),
                "Dédup R2 (nom normalisé) — aucun nouvel élément créé");
    }

    // _____ Helpers _____

    private static IArchimateElement newLegacyJourney(String name) {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName(name);
        element.setId("id-" + Math.abs(name.hashCode()));
        element.setDocumentation("Doc legacy.");
        IProperty label = IArchimateFactory.eINSTANCE.createProperty();
        label.setKey("task.Label");
        label.setValue("Legacy label");
        element.getProperties().add(label);
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName("arc.ArcJourney");
        profile.setConceptType("ImplementationEvent");
        profile.setId("id-arc.ArcJourney");
        element.getProfiles().add(profile);
        return element;
    }

    private static void addProperty(IArchimateElement element, String key, String value) {
        IProperty property = IArchimateFactory.eINSTANCE.createProperty();
        property.setKey(key);
        property.setValue(value);
        element.getProperties().add(property);
    }

    private static void attach(IArchimateModel model, IArchimateElement element) {
        model.getFolder(FolderType.IMPLEMENTATION_MIGRATION).getElements().add(element);
    }

    private static String snapshot(IArchimateElement element) {
        List<String> properties = new ArrayList<>();
        for (IProperty property : element.getProperties()) {
            properties.add(property.getKey() + "=" + property.getValue());
        }
        Collections.sort(properties);
        List<String> profiles = new ArrayList<>();
        for (IProfile profile : element.getProfiles()) {
            profiles.add(profile.getName() + "@" + profile.getId());
        }
        Collections.sort(profiles);
        return "id=" + element.getId() + "|name=" + element.getName() + "|doc=" + element.getDocumentation()
                + "|properties=" + properties + "|profiles=" + profiles;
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

    private static void checkSame(Object expected, Object actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " — instances différentes");
        }
    }
}
