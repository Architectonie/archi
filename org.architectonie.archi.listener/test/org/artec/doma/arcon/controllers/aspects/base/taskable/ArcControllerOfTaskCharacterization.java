package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.impl.profile.ArcProfileDecoratorUtils;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Caractérisation headless du lot E6 — alignement d'{@link ArcTask} sur le pattern E4
 * (« constructeurs de réouverture sans effet de bord », déjà appliqué à ArcJourney et
 * ArcTaskEventControl) :
 *
 * <ul>
 *   <li><b>Bug corrigé</b> — avant E6, {@code new ArcTask(concept)} (constructeur qui
 *       invoquait {@code set_default_values()} → {@code change_or_update_form_from_arcType()})
 *       <b>écrasait le renommage</b> fait dans le panel Properties standard dès que le nom
 *       ne commençait pas par un marqueur de date. Ce wrap est invoqué par
 *       {@link ArcControllerOfTask#updateArconView} (lui-même appelé par la décoration au
 *       {@code partActivated} de l'éditeur de diagramme via
 *       {@link ArcProfileDecoratorUtils#applyDecoration}) et par
 *       {@link ArcGenericArchifieds#wrap} : le renommage utilisateur était « contredit » ;</li>
 *   <li><b>Préservé</b> — le nommage automatique reste appliqué à la CRÉATION, désormais
 *       action explicite dans {@link ArcControllerOfTask#createArcon} (label par défaut
 *       aligné sur le nom final, points historiques « 30 », présentation DMO).</li>
 * </ul>
 *
 * <p>Note de scope : pour le profil {@code arc.ArcTask}, le Refactor générique reste
 * ACTIVÉ ({@code ArcGenericArchifieds.REFACTOR_DISABLED_PROFILE_NAMES} ne le contient pas) :
 * la décoration peut donc encore initialiser identité naturelle / valeurs par défaut via
 * {@code wrap().edit().pack()}. Ce lot E6 ne vise que la préservation du NOM (et de la
 * documentation) ; l'arbitrage « refactor activé pour arc.ArcTask » est distinct.</p>
 */
public final class ArcControllerOfTaskCharacterization {

    private static int checks;

    private ArcControllerOfTaskCharacterization() {
    }

    public static void main(String[] args) {
        creationAppliesAutomaticNaming();
        creationWithInlineDatePrefixesAndKeepsOriginal();
        creationWithDateMarkerIsNotRenamed();
        reopenViaUpdateArconViewPreservesUserRename();
        reopenViaTaskableDispatchPreservesUserRename();
        reopenViaProfileDecorationPreservesUserRename();
        reopenViaGenericWrapPreservesUserRename();
        System.out.println("OK ArcControllerOfTask E6 : " + checks + " checks");
    }

    // _____ Création explicite : nommage automatique préservé (déplacé dans createArcon) _____

    private static void creationAppliesAutomaticNaming() {
        String today = LocalDate.now().toString();
        IArchimateElement element = newElement("My Task");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcTask task = ArcControllerOfTask.createArcon(element, dmo);

        check(!"My Task".equals(element.getName()), "Création — le nommage automatique est bien appliqué");
        check(element.getName().startsWith(today + "_"), "Création — nom daté du jour (« " + today + "_... »)");
        check(element.getName().endsWith(" Task"), "Création — gabarit Task (suffixe « Task »)");
        check(element.getDocumentation() != null && element.getDocumentation().contains(today),
                "Création — documentation datée posée");
        checkEquals(element.getName(), task.getArobasedProperty(ArcTask.PROPERTY_TASK_LABEL),
                "Création — label par défaut aligné sur le nom FINAL (rename avant label)");
        checkEquals("30", task.getArobasedProperty(ArcTask.PROPERTY_TASK_WORK_POINTS),
                "Création — work points historiques « 30 »");
        checkEquals("30", task.getArobasedProperty(ArcTask.PROPERTY_TASK_IMPACT_POINTS),
                "Création — impact points historiques « 30 »");
        checkTaskPresentation(dmo, "Création");
    }

    private static void creationWithInlineDatePrefixesAndKeepsOriginal() {
        IArchimateElement element = newElement("Atelier 2026-06-13 retrospective");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcControllerOfTask.createArcon(element, dmo);

        check(element.getName().startsWith("2026-06-13_"),
                "Création avec date inline — préfixe daté déduit (« 2026-06-13_... »)");
        check(element.getName().endsWith(" - Atelier 2026-06-13 retrospective"),
                "Création avec date inline — nom original conservé après « - »");
    }

    private static void creationWithDateMarkerIsNotRenamed() {
        String today = LocalDate.now().toString();
        IArchimateElement element = newElement("[" + today + "] Ma tâche");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcControllerOfTask.createArcon(element, dmo);

        checkEquals("[" + today + "] Ma tâche", element.getName(),
                "Création — un nom déjà marqué par une date n'est pas renommé");
    }

    // _____ Réouverture : le renommage utilisateur est PRÉSERVÉ (le bug E6) _____

    /** Tâche renommée dans le panel standard : nom sans date, label persisté = ancien nom. */
    private static IArchimateElement newRenamedTask() {
        IArchimateElement element = newElement("Ma tâche renommée");
        element.setDocumentation("Doc utilisateur.");
        addProperty(element, "@task.Label", "Ancien nom daté");
        addProperty(element, "@task.WorkPoints", "120");
        addProfile(element, "arc.ArcTask");
        return element;
    }

    private static void reopenViaUpdateArconViewPreservesUserRename() {
        IArchimateElement element = newRenamedTask();
        IDiagramModelArchimateObject dmo = newDmo(element);
        String before = snapshot(element);

        ArcControllerOfTask.updateArconView(element, dmo);

        checkEquals(before, snapshot(element),
                "Réouverture via updateArconView — concept inchangé (E6 : plus de renommage ni migration au wrap)");
        checkTaskPresentation(dmo, "Réouverture via updateArconView");
    }

    private static void reopenViaTaskableDispatchPreservesUserRename() {
        IArchimateElement element = newRenamedTask();
        IDiagramModelArchimateObject dmo = newDmo(element);
        String before = snapshot(element);

        boolean handled = ArcControllerOfTask.updateTaskableArconView(element, dmo);

        check(handled, "Dispatch Taskable — la Task est prise en charge");
        checkEquals(before, snapshot(element),
                "Réouverture via dispatch Taskable — renommage utilisateur préservé (E6)");
    }

    private static void reopenViaProfileDecorationPreservesUserRename() {
        IArchimateElement element = newRenamedTask();
        IDiagramModelArchimateObject dmo = newDmo(element);

        // Chemin réel du bug : décoration au partActivated de l'éditeur de diagramme.
        ArcProfileDecoratorUtils.applyDecoration(dmo, element);

        checkEquals("Ma tâche renommée", element.getName(),
                "Réouverture via décoration de profil — NOM préservé (E6, bug initial)");
        checkEquals("Doc utilisateur.", element.getDocumentation(),
                "Réouverture via décoration de profil — documentation préservée (E6)");
        // Note : pack() (refactor activé pour arc.ArcTask) peut encore initialiser
        // @natural.Id / défauts — arbitrage distinct, hors scope E6 (voir javadoc classe).
    }

    private static void reopenViaGenericWrapPreservesUserRename() {
        IArchimateElement element = newRenamedTask();

        ArcGenericArchifieds.wrap(element);

        checkEquals("Ma tâche renommée", element.getName(),
                "Réouverture via ArcGenericArchifieds.wrap — NOM préservé (E6)");
    }

    // _____ Helpers _____

    private static IArchimateElement newElement(String name) {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName(name);
        element.setId("id-" + Math.abs(name.hashCode()));
        return element;
    }

    private static IDiagramModelArchimateObject newDmo(IArchimateElement element) {
        IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmo.setArchimateElement(element);
        return dmo;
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

    private static void checkTaskPresentation(IDiagramModelArchimateObject dmo, String label) {
        checkEquals("#441A6E", dmo.getLineColor(), label + " — couleur de contour Task");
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
}
