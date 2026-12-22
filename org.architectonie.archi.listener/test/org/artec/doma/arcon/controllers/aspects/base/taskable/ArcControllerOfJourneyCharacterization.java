package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.impl.profile.ArcProfileDecoratorUtils;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Caractérisation headless des chemins Journey du listener après le lot L1
 * (réserves R1/R2 de revue E4/E5) :
 *
 * <ul>
 *   <li><b>R1</b> — {@link ArcControllerOfJourney#updateArconView} ne délègue plus à
 *       {@code ArcControllerOfTask.updateArconView} (dont le {@code new ArcTask(concept)}
 *       renommat la Journey avec le gabarit Task « {date}_VBO Task » et migrait les clés) :
 *       réouverture legacy = AUCUNE mutation du concept ;</li>
 *   <li>création explicite = nommage Journey délibéré via
 *       {@code change_or_update_form_from_arcType()} (gabarit Journey, pas Task) ;</li>
 *   <li><b>R2</b> — {@link ArcControllerOfJourney#findExistingJourneyOfDay} reconnaît une
 *       Journey du jour legacy non normalisée (profil arc.ArcJourney + date du jour) pour
 *       éviter les doublons de Journey quotidienne.</li>
 * </ul>
 */
public final class ArcControllerOfJourneyCharacterization {

    private static int checks;

    private ArcControllerOfJourneyCharacterization() {
    }

    public static void main(String[] args) {
        creationUsesJourneyTemplate();
        creationWithInlineDateKeepsOriginalName();
        creationWithDateMarkerIsNotRenamed();
        reopenLegacyViaUpdateArconViewIsMutationFree();
        reopenLegacyViaTaskableDispatchIsMutationFree();
        reopenLegacyViaProfileDecorationIsMutationFree();
        dedupFindsLegacyJourneysOfDay();
        dedupIgnoresOtherDaysAndTasks();
        dedupPrefersExactNormalizedName();
        dedupRejectsAmbiguity();
        dedupRejectsNonImplementationEventNamedJourney();
        System.out.println("OK ArcControllerOfJourney : " + checks + " checks");
    }

    // _____ R1 — création explicite : gabarit Journey (pas Task) _____

    private static void creationUsesJourneyTemplate() {
        String today = LocalDate.now().toString();
        IArchimateElement element = newElement("ImplementationEvent");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcJourney journey = ArcControllerOfJourney.createArcon(element, dmo);

        checkEquals(ArcJourney.give_ActualNameOfJourney(), element.getName(),
                "Création — nom au gabarit Journey (« " + today + "_VBO Journey »)");
        check(element.getName().endsWith(" Journey"), "Création — suffixe « Journey »");
        check(!element.getName().endsWith(" Task"), "Création — JAMAIS le suffixe « Task » (R1)");
        check(element.getDocumentation() != null && element.getDocumentation().contains(today),
                "Création — documentation Journey datée posée");
        checkEquals(element.getName(), journey.getArobasedProperty(ArcJourney.PROPERTY_TASK_LABEL),
                "Création — label persisté aligné sur le nom final");
        checkEquals("480", journey.getArobasedProperty(ArcJourney.PROPERTY_TASK_WORK_POINTS),
                "Création — work points historiques « 480 »");
        checkJourneyPresentation(dmo, "Création");
    }

    private static void creationWithInlineDateKeepsOriginalName() {
        String today = LocalDate.now().toString();
        IArchimateElement element = newElement("Atelier " + today);
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcControllerOfJourney.createArcon(element, dmo);

        checkEquals(ArcJourney.give_ActualNameOfJourney() + " - Atelier " + today, element.getName(),
                "Création avec date inline — nom normalisé préfixé, nom original conservé");
        check(!element.getName().endsWith(" Task"), "Création avec date inline — pas de suffixe « Task »");
    }

    private static void creationWithDateMarkerIsNotRenamed() {
        String today = LocalDate.now().toString();
        IArchimateElement element = newElement("[" + today + "] Mon atelier");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcControllerOfJourney.createArcon(element, dmo);

        checkEquals("[" + today + "] Mon atelier", element.getName(),
                "Création — un nom déjà marqué par une date n'est pas renommé");
    }

    // _____ R1 — réouverture legacy : AUCUNE mutation _____

    private static void reopenLegacyViaUpdateArconViewIsMutationFree() {
        IArchimateElement element = newLegacyJourney("Mon suivi quotidien");
        IDiagramModelArchimateObject dmo = newDmo(element);
        String before = snapshot(element);

        ArcControllerOfJourney.updateArconView(element, dmo);

        checkEquals(before, snapshot(element),
                "Réouverture via updateArconView — concept legacy inchangé (ni renommage Task, ni migration de clés)");
        checkJourneyPresentation(dmo, "Réouverture via updateArconView");
    }

    private static void reopenLegacyViaTaskableDispatchIsMutationFree() {
        IArchimateElement element = newLegacyJourney("Mon suivi quotidien");
        IDiagramModelArchimateObject dmo = newDmo(element);
        String before = snapshot(element);

        // Chemin de décoration/complétion : dispatch commun Task/TaskEvent/Journey.
        // Avant L1, ce dispatch aboutissait à new ArcTask(concept) → renommage « ..._VBO Task ».
        boolean handled = ArcControllerOfTask.updateTaskableArconView(element, dmo);

        check(handled, "Dispatch Taskable — la Journey est prise en charge");
        checkEquals(before, snapshot(element),
                "Réouverture via dispatch Taskable — concept legacy inchangé (R1)");
        checkJourneyPresentation(dmo, "Réouverture via dispatch Taskable");
    }

    private static void reopenLegacyViaProfileDecorationIsMutationFree() {
        IArchimateElement element = newLegacyJourney("Mon suivi quotidien");
        IDiagramModelArchimateObject dmo = newDmo(element);
        String before = snapshot(element);

        // Chemin de décoration à l'ouverture d'un diagramme (profil arc.ArcJourney).
        ArcProfileDecoratorUtils.applyDecoration(dmo, element);

        checkEquals(before, snapshot(element),
                "Réouverture via décoration de profil — concept legacy inchangé (R1 + garde pack() L1)");
        checkJourneyPresentation(dmo, "Réouverture via décoration de profil");
    }

    // _____ R2 — dédup robuste de la Journey du jour _____

    private static void dedupFindsLegacyJourneysOfDay() {
        String today = LocalDate.now().toString();

        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(ArchiModelUtils.INSTANCE.createNewModel()),
                "Dédup — modèle vide : aucune Journey trouvée");
        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(null), "Dédup — modèle null : null");

        // Legacy non normalisé, daté du jour par le nom + profil arc.ArcJourney.
        IArchimateModel model1 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy1 = attach(model1, newLegacyJourney("Revue " + today));
        checkSame(legacy1, ArcControllerOfJourney.findExistingJourneyOfDay(model1),
                "Dédup — legacy daté du jour (date inline dans le nom) reconnu");

        // Legacy non normalisé, daté du jour par la propriété @task.Date + profil.
        IArchimateModel model2 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy2 = newLegacyJourney("Mon suivi");
        addProperty(legacy2, "@task.Date", today);
        attach(model2, legacy2);
        checkSame(legacy2, ArcControllerOfJourney.findExistingJourneyOfDay(model2),
                "Dédup — legacy daté du jour (propriété @task.Date) reconnu");

        // Legacy daté par la clé non arobée task.Date, avec heure (troncature à la date).
        IArchimateModel model3 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy3 = newLegacyJourney("Mon suivi");
        addProperty(legacy3, "task.Date", today + "T09:30:00");
        attach(model3, legacy3);
        checkSame(legacy3, ArcControllerOfJourney.findExistingJourneyOfDay(model3),
                "Dédup — legacy daté du jour (clé legacy task.Date + heure) reconnu");

        // Legacy non daté mais profilé arc.ArcJourney (avant E4, renommé à la date du jour).
        IArchimateModel model4 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy4 = attach(model4, newLegacyJourney("Mon suivi quotidien"));
        checkSame(legacy4, ArcControllerOfJourney.findExistingJourneyOfDay(model4),
                "Dédup — legacy non daté profilé arc.ArcJourney reconnu");

        // Legacy sans profil mais nommé « Journey » et daté du jour.
        IArchimateModel model5 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement legacy5 = attach(model5, newElement("Journey " + today));
        checkSame(legacy5, ArcControllerOfJourney.findExistingJourneyOfDay(model5),
                "Dédup — legacy sans profil nommé « Journey » daté du jour reconnu");
    }

    private static void dedupIgnoresOtherDaysAndTasks() {
        String today = LocalDate.now().toString();
        String yesterday = LocalDate.now().minusDays(1).toString();

        // Journey d'hier : pas la Journey du jour (unicité quotidienne).
        IArchimateModel model1 = ArchiModelUtils.INSTANCE.createNewModel();
        attach(model1, newLegacyJourney("Revue " + yesterday));
        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(model1),
                "Dédup — une Journey d'hier n'est pas la Journey du jour");

        // Task du jour (gabarit Task) : ce n'est pas une Journey.
        IArchimateModel model2 = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement task = newElement(today + "_VBO Task");
        addProfile(task, "arc.ArcTask");
        attach(model2, task);
        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(model2),
                "Dédup — une Task du jour n'est pas confondue avec une Journey");

        // Élément sans rapport, daté du jour.
        IArchimateModel model3 = ArchiModelUtils.INSTANCE.createNewModel();
        attach(model3, newElement("Réunion " + today));
        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(model3),
                "Dédup — un élément sans marqueur Journey est ignoré");
    }

    private static void dedupPrefersExactNormalizedName() {
        String today = LocalDate.now().toString();
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement exact = attach(model, newElement(ArcJourney.give_ActualNameOfJourney()));
        attach(model, newLegacyJourney("Revue " + today));

        checkSame(exact, ArcControllerOfJourney.findExistingJourneyOfDay(model),
                "Dédup — le nom normalisé exact est prioritaire sur un legacy daté");
    }

    private static void dedupRejectsAmbiguity() {
        String today = LocalDate.now().toString();
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        attach(model, newLegacyJourney("Revue " + today));
        attach(model, newLegacyJourney("Atelier " + today));

        boolean thrown = false;
        try {
            ArcControllerOfJourney.findExistingJourneyOfDay(model);
        } catch (IllegalStateException expected) {
            thrown = true;
        }
        check(thrown, "Dédup — deux Journeys datées du jour : ambiguïté signalée, pas de choix silencieux");
    }

    // _____ Revue L1 R-d — faux positif : candidature par nom restreinte à ImplementationEvent _____

    private static void dedupRejectsNonImplementationEventNamedJourney() {
        String today = LocalDate.now().toString();
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        // Un élément d'un AUTRE type que ImplementationEvent, nommé « ... Journey ... » et
        // daté du jour, ne doit PAS être adopté comme Journey du jour (revue L1 R-d : sans
        // contrôle de type, une note « Atelier Journey 2026-11-14 » serait réutilisée et le
        // DMO palette re-pointé dessus).
        IArchimateElement other = IArchimateFactory.eINSTANCE.createApplicationService();
        other.setName("Atelier Journey " + today);
        other.setId("id-other-journey");
        attach(model, other);
        checkNull(ArcControllerOfJourney.findExistingJourneyOfDay(model),
                "R-d — un ApplicationService nommé « Journey » daté du jour n'est PAS adopté");
    }

    // _____ Helpers _____

    private static IArchimateElement newElement(String name) {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName(name);
        element.setId("id-" + Math.abs(name.hashCode()));
        return element;
    }

    /** Journey legacy non normalisée : nom sans date, doc, clés legacy, profil arc.ArcJourney. */
    private static IArchimateElement newLegacyJourney(String name) {
        IArchimateElement element = newElement(name);
        element.setDocumentation("Doc legacy.");
        addProperty(element, "task.Label", "Legacy label");
        addProperty(element, "@task.WorkPoints", "120");
        addProfile(element, "arc.ArcJourney");
        return element;
    }

    private static IDiagramModelArchimateObject newDmo(IArchimateElement element) {
        IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmo.setArchimateElement(element);
        return dmo;
    }

    private static IArchimateElement attach(IArchimateModel model, IArchimateElement element) {
        model.getFolder(FolderType.IMPLEMENTATION_MIGRATION).getElements().add(element);
        return element;
    }

    private static void addProperty(IArchimateElement element, String key, String value) {
        IProperty property = IArchimateFactory.eINSTANCE.createProperty();
        property.setKey(key);
        property.setValue(value);
        element.getProperties().add(property);
    }

    private static void addProfile(IArchimateElement element, String profileName) {
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName(profileName);
        profile.setConceptType("ImplementationEvent");
        profile.setId("id-" + profileName);
        element.getProfiles().add(profile);
    }

    private static void checkJourneyPresentation(IDiagramModelArchimateObject dmo, String label) {
        checkEquals("#ffb7b7", dmo.getFillColor(), label + " — couleur de remplissage Journey");
        checkEquals("#ad7c7c", dmo.getLineColor(), label + " — couleur de contour Journey");
        check(dmo.getLineStyle() == IDiagramModelObject.LINE_STYLE_SOLID, label + " — style de ligne");
        check(dmo.getLineWidth() == 3, label + " — épaisseur de ligne");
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

    private static void checkNull(Object actual, String message) {
        checkEquals(null, actual, message);
    }

    private static void checkSame(Object expected, Object actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " — instances différentes");
        }
    }
}
