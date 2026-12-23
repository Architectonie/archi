package org.artec.activators;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Lot M1 (2026-12-23) — revue rev-m1 réserve 2 : <b>tests de câblage</b> des mécanismes
 * « Aspects vs Spécialisations », au-delà des tests unitaires de l'enum :
 * <ul>
 *   <li>{@link ArcAdrFromMenu} : menu « From ADR » sur Outcome profilé / non profilé,
 *       inéligibilité, gating FEAT_028 ;</li>
 *   <li>{@link ArcJourneyFromMenu} : profil requis, composant DMO requis (pas de menu vide —
 *       réserve 6), gating FEAT_0013 ;</li>
 *   <li>{@link ArcGenericAspectMenu#fill} : le skip des spécialisations est EFFECTIF au
 *       câblage (entité ADR → aucun menu « as @ … » ni agrégé dans « Local Aspects »), avec
 *       précondition vérifiée (non vacuous) et témoin Risk sans régression ;</li>
 *   <li>{@link ArcControllerOfJourney} : gardes FEAT_0013 sur les chemins de création
 *       (réserve 1 — chaînes TimeLine/commandes).</li>
 * </ul>
 * Sans SWT. Les features sont remises à leur état actif dans des blocs finally.
 */
public final class ArcFromMenusWiringCharacterization {

    private static int checks;
    private static int failures;

    private ArcFromMenusWiringCharacterization() {
    }

    public static void main(String[] args) {
        run("From ADR sur Outcome profilé", ArcFromMenusWiringCharacterization::adrMenuOnProfiledOutcome);
        run("From ADR sur Outcome non profilé (action de pose)", ArcFromMenusWiringCharacterization::adrMenuOnUnprofiledOutcome);
        run("From ADR : concept inéligible", ArcFromMenusWiringCharacterization::adrMenuIneligibleConcept);
        run("From ADR : gating FEAT_028", ArcFromMenusWiringCharacterization::adrMenuFeatureGated);
        run("From Journey : DMO requis (pas de menu vide)", ArcFromMenusWiringCharacterization::journeyMenuRequiresDmo);
        run("From Journey : profil requis", ArcFromMenusWiringCharacterization::journeyMenuRequiresProfile);
        run("From Journey : gating FEAT_0013", ArcFromMenusWiringCharacterization::journeyMenuFeatureGated);
        run("Câblage : ArcGenericAspectMenu.skip spécialisations effectif", ArcFromMenusWiringCharacterization::genericFillSkipsSpecialisations);
        run("Câblage : témoin Risk sans régression", ArcFromMenusWiringCharacterization::genericFillKeepsRisk);
        run("Gating contrôleur : createArcon", ArcFromMenusWiringCharacterization::controllerGatingCreateArcon);
        run("Gating contrôleur : search_find_or_createArcon", ArcFromMenusWiringCharacterization::controllerGatingSearchFindOrCreate);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcFromMenusWiring : " + checks + " checks");
    }

    // _____ From ADR _____

    private static void adrMenuOnProfiledOutcome() {
        IArchimateElement outcome = newOutcome("arc.ArcADR");
        MenuManager root = newRoot();
        ArcAdrFromMenu.fill(root, outcome);

        MenuManager menu = (MenuManager) ArcAspectMenus.findSubMenuById(root, ArcAdrFromMenu.MENU_ID);
        checkNotNull(menu, "Outcome profilé arc.ArcADR → sous-menu From ADR présent");
        checkEquals("From ADR", menu.getMenuText(), "label du sous-menu ADR");
        checkNotNull(ArcAspectMenus.findSubMenuById(menu, ArcAdrFromMenu.MENU_ID + ".default-valued-properties"),
                "sous-menu ..default-valued properties.. scopé @adr.* présent");
        checkEquals(2, menu.getItems().length, "default-valued + Export ADR as markdown");
    }

    private static void adrMenuOnUnprofiledOutcome() {
        IArchimateElement outcome = newOutcome();
        MenuManager root = newRoot();
        ArcAdrFromMenu.fill(root, outcome);

        MenuManager menu = (MenuManager) ArcAspectMenus.findSubMenuById(root, ArcAdrFromMenu.MENU_ID);
        checkNotNull(menu, "Outcome éligible non profilé → sous-menu From ADR présent (action de pose)");
        checkEquals(1, menu.getItems().length, "une seule action : poser la spécialisation");
        String actionLabel = menu.getItems()[0] instanceof org.eclipse.jface.action.ActionContributionItem aci
                ? aci.getAction().getText()
                : String.valueOf(menu.getItems()[0]);
        check(actionLabel.contains("Poser la spécialisation ADR"),
                "libellé de l'action de pose (plus de « Conférer l'aspect ») : " + actionLabel);
    }

    private static void adrMenuIneligibleConcept() {
        IArchimateElement event = newImplementationEvent();
        MenuManager root = newRoot();
        ArcAdrFromMenu.fill(root, event);
        checkEquals(0, root.getItems().length, "ImplementationEvent (ni Outcome ni Driver) → aucun menu");
    }

    private static void adrMenuFeatureGated() {
        IArchimateElement outcome = newOutcome("arc.ArcADR");
        ArcFeatures.setActive(ArcFeatureId.FEAT_028_ADR, false);
        try {
            MenuManager root = newRoot();
            ArcAdrFromMenu.fill(root, outcome);
            checkEquals(0, root.getItems().length, "FEAT_028 désactivée → aucun menu From ADR");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_028_ADR, true);
        }
    }

    // _____ From Journey _____

    private static void journeyMenuRequiresDmo() {
        IArchimateElement journey = newImplementationEvent(ArcJourney.PROFILE_NAME);
        MenuManager root = newRoot();
        // Revue M1 réserve 6 : sans composant DMO, AUCUN menu ne doit être créé (pas de menu vide).
        ArcJourneyFromMenu.fill(root, journey, null);
        checkEquals(0, root.getItems().length, "profil Journey mais composant null → aucun menu (pas de menu vide)");
    }

    private static void journeyMenuRequiresProfile() {
        IArchimateElement event = newImplementationEvent();
        MenuManager root = newRoot();
        ArcJourneyFromMenu.fill(root, event, null);
        checkEquals(0, root.getItems().length, "ImplementationEvent sans profil Journey → aucun menu");
    }

    private static void journeyMenuFeatureGated() {
        IArchimateElement journey = newImplementationEvent(ArcJourney.PROFILE_NAME);
        ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, false);
        try {
            MenuManager root = newRoot();
            ArcJourneyFromMenu.fill(root, journey, null);
            checkEquals(0, root.getItems().length, "FEAT_0013 désactivée → aucun menu From Journey");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, true);
        }
    }

    // _____ Câblage ArcGenericAspectMenu.fill (réserve 2) _____

    private static void genericFillSkipsSpecialisations() {
        IArchimateElement adr = newOutcome("arc.ArcADR");
        setProperty(adr, "@adr.Title", "Decision");
        // Précondition (non vacuous) : sans le filtre M1, l'ADR produireait bien des menus.
        check(ArcGenericArchifieds.activeAspectPrefixes(adr).contains("adr"),
                "précondition : activeAspectPrefixes contient bien \"adr\" sur cette entité");
        check(ArcGenericArchifieds.hasDefaultValuedProperties(adr, "adr"),
                "précondition : hasDefaultValuedProperties(adr) est vrai sur cette entité");

        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        ArcGenericAspectMenu.fill(local, adr);

        checkNull(ArcAspectMenus.findSubMenuById(local, ArcAspectMenus.aspectMenuId("adr")),
                "câblage : AUCUN menu « as @ … » pour l'ADR dans Local Aspects");
        checkNull(ArcAspectMenus.findSubMenuById(local, ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID),
                "câblage : l'ADR n'alimente plus le menu agrégé d'entête (exclue dès la source)");
        checkEquals(0, local.getItems().length, "Local Aspects vide pour une entité ADR pure");
    }

    private static void genericFillKeepsRisk() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement constraint = IArchimateFactory.eINSTANCE.createConstraint();
        constraint.setName("Risk témoin");
        model.getFolder(FolderType.MOTIVATION).getElements().add(constraint);
        addProfile(model, constraint, "arc.ArcRisk", "Constraint");

        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        ArcGenericAspectMenu.fill(local, constraint);

        checkNotNull(ArcAspectMenus.findSubMenuById(local, ArcAspectMenus.aspectMenuId("risk")),
                "témoin : le menu « as @ Risk @ » est toujours créé (le skip ne touche pas les aspects)");
    }

    // _____ Gating contrôleur (réserve 1) _____

    private static void controllerGatingCreateArcon() {
        IArchimateElement event = newImplementationEvent();
        ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, false);
        try {
            boolean thrown = false;
            try {
                // dmo null volontaire : la garde doit throw AVANT toute utilisation du dmo.
                ArcControllerOfJourney.createArcon(event, null);
            } catch (IllegalStateException e) {
                thrown = true;
                check(String.valueOf(e.getMessage()).contains("FEAT_0013"),
                        "message de garde explicite : " + e.getMessage());
            }
            check(thrown, "FEAT_0013 désactivée → createArcon throw IllegalStateException");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, true);
        }
    }

    private static void controllerGatingSearchFindOrCreate() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, false);
        try {
            boolean thrown = false;
            try {
                ArcControllerOfJourney.search_find_or_createArcon(model, "2026-12-23_X Journey");
            } catch (IllegalStateException e) {
                thrown = true;
            } catch (Throwable t) {
                throw new AssertionError("exception inattendue : " + t);
            }
            check(thrown, "FEAT_0013 désactivée → search_find_or_createArcon throw IllegalStateException"
                    + " (chaînes TimeLine/commandes couvertes)");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY, true);
        }
    }

    // _____ Helpers _____

    private static MenuManager newRoot() {
        return new MenuManager(IArcExtension.VINCE_EXTENSION, IArcExtension.VINCE_EXTENSION_MENU);
    }

    private static IArchimateElement newOutcome(String... profileNames) {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement outcome = IArchimateFactory.eINSTANCE.createOutcome();
        outcome.setName("Outcome test");
        model.getFolder(FolderType.MOTIVATION).getElements().add(outcome);
        for (String profileName : profileNames) {
            addProfile(model, outcome, profileName, "Outcome");
        }
        return outcome;
    }

    private static IArchimateElement newImplementationEvent(String... profileNames) {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        IArchimateElement event = IArchimateFactory.eINSTANCE.createImplementationEvent();
        event.setName("Event test");
        model.getFolder(FolderType.IMPLEMENTATION_MIGRATION).getElements().add(event);
        for (String profileName : profileNames) {
            addProfile(model, event, profileName, "ImplementationEvent");
        }
        return event;
    }

    private static void addProfile(IArchimateModel model, IArchimateElement element, String profileName,
            String conceptType) {
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName(profileName);
        profile.setConceptType(conceptType);
        model.getProfiles().add(profile);
        element.getProfiles().add(profile);
    }

    private static void setProperty(IArchimateElement element, String key, String value) {
        IProperty property = IArchimateFactory.eINSTANCE.createProperty();
        property.setKey(key);
        property.setValue(value);
        element.getProperties().add(property);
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
        checks++;
        if (value == null) {
            throw new AssertionError(message);
        }
    }

    private static void checkNull(Object value, String message) {
        checks++;
        if (value != null) {
            throw new AssertionError(message + " (valeur inattendue : " + value + ")");
        }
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
