package org.artec.activators;

import java.util.List;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.aspects.base.taskable.ArcTaskEventControl;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.soe.basic.abs.IIdentifiable;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/** Harnais headless du menu générique Clean/Complete multi-aspects. */
public final class ArcGenericAspectMenuCharacterization {

    private static int checks;
    private static int failures;

    private ArcGenericAspectMenuCharacterization() {
    }

    public static void main(String[] args) {
        run("Complete parent multi-aspects sans identité", ArcGenericAspectMenuCharacterization::parentCompleteSupportsActiveAspectsWithoutIdentity);
        run("Aspect sans defaults sans menu", ArcGenericAspectMenuCharacterization::aspectWithoutDefaultsHasNoMenu);
        run("Legacy Risk sans profil", ArcGenericAspectMenuCharacterization::propertyOnlyRiskRemainsEditable);
        run("Legacy Task sans profil", ArcGenericAspectMenuCharacterization::propertyOnlyTaskRemainsEditable);
        run("Remplissage idempotent", ArcGenericAspectMenuCharacterization::fillIsIdempotent);
        run("Complete scopé Risk uniquement", ArcGenericAspectMenuCharacterization::scopedCompleteTouchesOnlyRisk);
        run("Clean parent préserve spécialisations et ancres", ArcGenericAspectMenuCharacterization::parentCleanPreservesSpecializedValuesAndAnchors);
        run("Clean profil seul sans écriture", ArcGenericAspectMenuCharacterization::cleanProfileOnlyDoesNotWrite);
        run("Gate du contributeur legacy", ArcGenericAspectMenuCharacterization::legacyContributorHidesUnsupportedDefaults);
        run("Complete Task sans renommage", ArcGenericAspectMenuCharacterization::taskCompleteDoesNotRenameElement);
        run("Priorité TaskEvent et préservation legacy", ArcGenericAspectMenuCharacterization::taskEventPriorityAndLegacyPreservation);
        run("Élément non adapté sans menu", ArcGenericAspectMenuCharacterization::plainElementHasNoMenu);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcGenericAspectMenu : " + checks + " checks");
    }

    private static void parentCompleteSupportsActiveAspectsWithoutIdentity() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk", "arc.ArcRiskMitigation");
        MenuManager local = fill(element);
        IAction complete = requireAction(requireMenu(local,
                ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID), "action.complete.all");

        complete.run();

        checkNotNull(findExact(element, "@risk.Status"), "Complete parent matérialise Risk");
        checkNotNull(findExact(element, "@mitigation.Status"), "Complete parent matérialise Mitigation");
        checkNull(findExact(element, "@response.Status"), "Response inactif reste absent");
        checkNull(findExact(element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Complete parent ne matérialise pas @natural.Id");
        checkNull(findExact(element, IIdentifiable.PROPERTY_NATURAL_NAMESPACE),
                "Complete parent ne matérialise pas @natural.Namespace");
    }

    private static void aspectWithoutDefaultsHasNoMenu() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk");
        setExactProperty(element, "@obs.uri", "https://example.invalid/observed");
        MenuManager local = fill(element);

        checkNotNull(ArcAspectMenus.findSubMenuById(local, ArcAspectMenus.aspectMenuId("risk")),
                "Risk avec defaults conserve son menu");
        checkNull(ArcAspectMenus.findSubMenuById(local, ArcAspectMenus.aspectMenuId("obs")),
                "Observable sans mappings default-valued ne reçoit pas de menu inopérant");
    }

    private static void propertyOnlyRiskRemainsEditable() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement element = IArchimateFactory.eINSTANCE.createConstraint();
        element.setName("Risk legacy sans profil");
        model.getFolder(FolderType.MOTIVATION).getElements().add(element);
        setExactProperty(element, "@risk.Status", "Identified");
        MenuManager local = fill(element);
        IMenuManager risk = requireMenu(local, ArcAspectMenus.aspectMenuId("risk"));
        IMenuManager defaults = requireMenu(risk, ArcAspectMenus.defaultValuedPropertiesMenuId("risk"));

        requireAction(defaults, "action.complete.risk").run();

        checkNotNull(findExact(element, "@risk.Level"), "Les defaults Risk restent disponibles sans profil");
        check(element.getProfiles().isEmpty(), "Complete Risk ne confère pas de profil legacy");
        checkNull(findExact(element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Complete Risk legacy ne matérialise pas l'identité");

        MenuManager contributor = new MenuManager("Local Aspects", "aspects.local.menu");
        ArcRiskAspectMenu.fill(contributor, element);
        checkNotNull(ArcAspectMenus.findSubMenuById(contributor, ArcAspectMenus.aspectMenuId("risk")),
                "Le contributeur Risk présente le menu actif sur @risk.*");
        checkNull(ArcAspectMenus.findSubMenuById(contributor, ArcAspectMenus.aspectActivatorMenuId("risk")),
                "Le contributeur Risk ne propose plus l'activateur sur un aspect déjà actif");
    }

    private static void propertyOnlyTaskRemainsEditable() {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName("Task legacy sans profil");
        setExactProperty(element, "@task.Label", "Legacy");
        String initialName = element.getName();
        String initialDocumentation = element.getDocumentation();
        MenuManager local = fill(element);
        IMenuManager task = requireMenu(local, ArcAspectMenus.aspectMenuId("task"));
        IMenuManager defaults = requireMenu(task, ArcAspectMenus.defaultValuedPropertiesMenuId("task"));

        requireAction(defaults, "action.complete.task").run();

        checkNotNull(findExact(element, "@task.Date"), "Les defaults Task restent disponibles sans profil");
        checkEquals(initialName, element.getName(), "Complete Task legacy ne renomme pas l'élément");
        checkEquals(initialDocumentation, element.getDocumentation(),
                "Complete Task legacy ne change pas la documentation");
        check(element.getProfiles().isEmpty(), "Complete Task ne confère pas de profil legacy");
    }

    private static void fillIsIdempotent() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk");
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");

        ArcGenericAspectMenu.fill(local, element);
        ArcGenericAspectMenu.fill(local, element);

        checkEquals(1, countMenus(local, ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID),
                "Un seul sous-menu parent default-valued");
        checkEquals(1, countMenus(local, ArcAspectMenus.aspectMenuId("risk")), "Un seul menu Risk");
        IMenuManager risk = requireMenu(local, ArcAspectMenus.aspectMenuId("risk"));
        IMenuManager defaults = requireMenu(risk, ArcAspectMenus.defaultValuedPropertiesMenuId("risk"));
        checkEquals(1, countMenus(risk, ArcAspectMenus.defaultValuedPropertiesMenuId("risk")),
                "Un seul sous-menu default-valued Risk");
        checkEquals(1, countActions(defaults, "action.complete.risk"), "Une seule action Complete Risk");
    }

    private static void scopedCompleteTouchesOnlyRisk() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk", "arc.ArcRiskMitigation");
        MenuManager local = fill(element);
        IMenuManager risk = requireMenu(local, ArcAspectMenus.aspectMenuId("risk"));
        IMenuManager defaults = requireMenu(risk, ArcAspectMenus.defaultValuedPropertiesMenuId("risk"));

        requireAction(defaults, "action.complete.risk").run();

        checkNotNull(findExact(element, "@risk.Status"), "Complete scopé matérialise Risk");
        checkNull(findExact(element, "@mitigation.Status"), "Complete scopé ne touche pas Mitigation");
        checkNull(findExact(element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Complete scopé ne matérialise pas l'identité");
    }

    private static void parentCleanPreservesSpecializedValuesAndAnchors() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk", "arc.ArcRiskMitigation");
        setExactProperty(element, "@risk.Criticity", "Critique");
        MenuManager local = fill(element);
        IMenuManager parent = requireMenu(local, ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID);
        requireAction(parent, "action.complete.all").run();

        requireAction(parent, "action.clean.all").run();

        checkEquals("Critique", value(element, "@risk.Criticity"),
                "Clean parent préserve une valeur spécialisée");
        checkNull(findExact(element, "@risk.Level"),
                "Clean parent retire une propriété default-valued non-ancre Risk");
        checkNull(findExact(element, "@mitigation.Type"),
                "Clean parent retire une propriété default-valued non-ancre Mitigation");
        checkNotNull(findExact(element, "@risk.Status"), "L'ancre Risk reste présente");
        checkNotNull(findExact(element, "@mitigation.Status"), "L'ancre Mitigation reste présente");
        check(ArcGenericArchifieds.activeAspectPrefixes(element).containsAll(List.of("risk", "mitigation")),
                "Les deux aspects restent actifs après Clean");
    }

    private static void cleanProfileOnlyDoesNotWrite() {
        IArchimateElement element = newConstraintWithProfiles("arc.ArcRisk");
        MenuManager local = fill(element);
        IMenuManager parent = requireMenu(local, ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID);

        requireAction(parent, "action.clean.all").run();

        check(element.getProperties().isEmpty(),
                "Clean sans suppression ne doit ni ajouter d'ancre ni toucher @update");
    }

    private static void legacyContributorHidesUnsupportedDefaults() {
        IArchimateElement element = newConstraintWithProfiles();
        setExactProperty(element, "@aspect.riskable", "true");
        MenuManager risk = new MenuManager("as @ Risk @", ArcAspectMenus.aspectMenuId("risk"));

        ArcGenericAspectMenu.fillDefaultValuedPropertiesMenu(risk,
                ArcAspectMenus.defaultValuedPropertiesMenuId("risk"), element, "risk");

        checkEquals(0, risk.getItems().length,
                "Un contributeur legacy ne doit pas afficher des actions sans Control de defaults");
    }

    private static void taskCompleteDoesNotRenameElement() {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName("Task sans date");
        element.getProfiles().add(new ArcTask().createArcOnPrimaryProfile());
        String initialName = element.getName();
        String initialDocumentation = element.getDocumentation();
        MenuManager local = fill(element);
        IMenuManager task = requireMenu(local, ArcAspectMenus.aspectMenuId("task"));
        IMenuManager defaults = requireMenu(task, ArcAspectMenus.defaultValuedPropertiesMenuId("task"));

        requireAction(defaults, "action.complete.task").run();

        checkEquals(initialName, element.getName(), "Complete Task ne renomme pas l'élément");
        checkEquals(initialDocumentation, element.getDocumentation(),
                "Complete Task ne change pas la documentation");
        checkNotNull(findExact(element, "@task.Label"), "Complete Task matérialise les mappings Task");
    }

    private static void taskEventPriorityAndLegacyPreservation() {
        for (String[] profileNames : List.of(
                new String[] { "arc.ArcTask", "arc.ArcTaskEvent" },
                new String[] { "arc.ArcTaskEvent", "arc.ArcTask" })) {
            IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
            element.setName("TaskEvent legacy");
            element.setDocumentation("Documentation legacy");
            for (String profileName : profileNames) {
                IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
                profile.setName(profileName);
                profile.setConceptType("ImplementationEvent");
                element.getProfiles().add(profile);
            }
            setExactProperty(element, "@task.Completed", "true");

            MenuManager local = fill(element);
            checkEquals(1, countMenus(local, ArcAspectMenus.aspectMenuId("task")),
                    "Un seul menu Task pour les profils " + List.of(profileNames));
            checkEquals(ArcTaskEventControl.class, IArcTaskAble.isAbleViaSubArcType(element),
                    "TaskEvent doit gagner dans les deux ordres de profils");
            IMenuManager task = requireMenu(local, ArcAspectMenus.aspectMenuId("task"));
            IMenuManager defaults = requireMenu(task, ArcAspectMenus.defaultValuedPropertiesMenuId("task"));
            checkEquals(1, countActions(defaults, "action.complete.task"),
                    "Une seule action Complete TaskEvent");

            requireAction(defaults, "action.complete.task").run();

            checkNull(findExact(element, "@task.Completion"),
                    "Le Control TaskEvent ne migre pas @task.Completed");
            checkEquals("true", value(element, "@task.Completed"),
                    "La clé legacy TaskEvent est préservée");
            checkEquals("TaskEvent legacy", element.getName(), "Complete TaskEvent ne renomme pas");
            checkEquals("Documentation legacy", element.getDocumentation(),
                    "Complete TaskEvent ne change pas la documentation");
        }
    }

    private static void plainElementHasNoMenu() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement element = IArchimateFactory.eINSTANCE.createConstraint();
        model.getFolder(FolderType.MOTIVATION).getElements().add(element);
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");

        ArcGenericAspectMenu.fill(local, element);

        checkEquals(0, local.getItems().length, "Un élément sans Control enregistré ne reçoit aucun menu");
    }

    private static MenuManager fill(IArchimateElement element) {
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        ArcGenericAspectMenu.fill(local, element);
        return local;
    }

    private static IArchimateElement newConstraintWithProfiles(String... profileNames) {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement element = IArchimateFactory.eINSTANCE.createConstraint();
        element.setName("Entité multi-aspects");
        model.getFolder(FolderType.MOTIVATION).getElements().add(element);
        for (String profileName : profileNames) {
            IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
            profile.setName(profileName);
            profile.setConceptType("Constraint");
            model.getProfiles().add(profile);
            element.getProfiles().add(profile);
        }
        return element;
    }

    private static void setExactProperty(IArchimateElement element, String key, String value) {
        IProperty property = findExact(element, key);
        if (property == null) {
            property = IArchimateFactory.eINSTANCE.createProperty();
            property.setKey(key);
            element.getProperties().add(property);
        }
        property.setValue(value);
    }

    private static IProperty findExact(IArchimateElement element, String key) {
        for (IProperty property : element.getProperties()) {
            if (key.equals(property.getKey())) {
                return property;
            }
        }
        return null;
    }

    private static String value(IArchimateElement element, String key) {
        IProperty property = findExact(element, key);
        return property == null ? null : property.getValue();
    }

    private static IMenuManager requireMenu(IMenuManager parent, String id) {
        IMenuManager menu = ArcAspectMenus.findSubMenuById(parent, id);
        check(menu != null, "Menu requis introuvable : " + id);
        return menu;
    }

    private static IAction requireAction(IMenuManager parent, String id) {
        IAction action = findAction(parent, id);
        check(action != null, "Action requise introuvable : " + id);
        return action;
    }

    private static IAction findAction(IMenuManager parent, String id) {
        for (IContributionItem item : parent.getItems()) {
            if (!id.equals(item.getId())) {
                continue;
            }
            if (item instanceof ActionContributionItem contribution) {
                return contribution.getAction();
            }
            if (item instanceof IAction action) {
                return action;
            }
        }
        return null;
    }

    private static int countMenus(IMenuManager parent, String id) {
        int count = 0;
        for (IContributionItem item : parent.getItems()) {
            if (id.equals(item.getId()) && item instanceof IMenuManager) {
                count++;
            }
        }
        return count;
    }

    private static int countActions(IMenuManager parent, String id) {
        int count = 0;
        for (IContributionItem item : parent.getItems()) {
            if (id.equals(item.getId()) && findAction(parent, id) != null) {
                count++;
            }
        }
        return count;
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

    private static void checkNotNull(Object value, String message) {
        check(value != null, message + " (valeur null)");
    }

    private static void checkNull(Object value, String message) {
        check(value == null, message + " (valeur=" + value + ")");
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " : expected=<" + expected + "> but was=<" + actual + ">");
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
