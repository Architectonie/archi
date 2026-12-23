package org.artec.activators;

import org.architectonie.archi.views.ArtecAspectDefinition;
import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Lot M2 (2026-12-23) — caractérisation headless de la spécialisation
 * <b>Technical Process</b> (FEAT_041) :
 * <ul>
 *   <li>{@link ArcTechnicalProcess} transféré du listener vers artec-archi
 *       ({@code org.artec.doma.arcon.entities}) — constantes, profil, {@code createArcon}
 *       (statut « Backloged » + présentation verte) préservés à l'identique ;</li>
 *   <li>entrée {@link ArtecAspectDefinition#TECHNICAL_PROCESS} (catégorie SPECIALISATION,
 *       2 formes de préfixes couvertes) et filtrage {@code ownsPropertyOn} ;</li>
 *   <li>sous-menu « From TechnicalProcess » ({@link ArcTechnicalProcessFromMenu}) : pose du
 *       profil si absent, initialisation/présentation si porté, gating FEAT_041, éligibilité
 *       restreinte aux TechnologyProcess, pas de menu vide (revue M1 réserve 6).</li>
 * </ul>
 */
public final class ArcTechnicalProcessCharacterization {

    private static int checks;

    private ArcTechnicalProcessCharacterization() {
    }

    public static void main(String[] args) {
        entityConstantsAndProfile();
        createArconPreserved();
        filterEntryAndMatches();
        fromMenuPoseThenInit();
        fromMenuEligibilityAndGating();
        System.out.println("OK ArcTechnicalProcess M2 : " + checks + " checks");
    }

    // _____ Entité transférée : constantes et profil inchangés _____

    private static void entityConstantsAndProfile() {
        checkEquals("ArcTechnicalProcess", ArcTechnicalProcess.ARC_TYPE, "ARC_TYPE inchangé");
        checkEquals("arc.ArcTechnicalProcess", ArcTechnicalProcess.ARC_PRIMARY_PROFILE_NAME,
                "ARC_PRIMARY_PROFILE_NAME public (lot M2) = arc.ArcTechnicalProcess");
        checkEquals("TechnicalProcess.Statut", ArcTechnicalProcess.PROPERTY_STATUT, "PROPERTY_STATUT inchangé");
        checkEquals("#22AA22", ArcTechnicalProcess.LINE_GREEN_EXECUTABLE_22AA22, "couleur ligne inchangée");
        checkEquals("#33CC33", ArcTechnicalProcess.FILL_GREEN_EXECUTABLE_33CC33, "couleur remplissage inchangée");

        IProfile profile = new ArcTechnicalProcess().createArcOnPrimaryProfile();
        checkEquals("arc.ArcTechnicalProcess", profile.getName(), "profil : nom canonique");
        checkEquals("TechnologyProcess", profile.getConceptType(), "profil : conceptType TechnologyProcess");
    }

    // _____ createArcon préservé à l'identique (comportement historique) _____

    private static void createArconPreserved() {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        element.setName("Processus technique");
        IDiagramModelArchimateObject dmo = newDmo(element);

        ArcTechnicalProcess arcon = ArcTechnicalProcess.createArcon(element, dmo);

        // Le statut est persisté sous la forme NORMALISÉE @technicalProcess.Statut :
        // getOrEnforceArobaseName ajoute @ et met en minuscule la 1re lettre après @
        // (découvert par ce harnais — la majuscule du scheme est normalisée).
        checkEquals("Backloged", findProperty(element, "@technicalProcess.Statut"),
                "createArcon — statut « Backloged » posé sous la clé normalisée @technicalProcess.Statut");
        check(findProperty(element, "@TechnicalProcess.Statut") == null,
                "createArcon — PAS de clé @TechnicalProcess.Statut (majuscule normalisée)");
        checkEquals("#33CC33", dmo.getFillColor(), "createArcon — remplissage vert executable");
        checkEquals("#22AA22", dmo.getLineColor(), "createArcon — contour vert executable");
        checkEquals(3, dmo.getLineWidth(), "createArcon — épaisseur 3");

        // Statut déjà présent : jamais écrasé.
        IArchimateElement element2 = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        element2.setName("Processus existant");
        addProperty(element2, "@technicalProcess.Statut", "En cours");
        ArcTechnicalProcess.createArcon(element2, newDmo(element2));
        checkEquals("En cours", findProperty(element2, "@technicalProcess.Statut"),
                "createArcon — un statut existant n'est PAS écrasé");
    }

    // _____ Entrée de filtre et filtrage _____

    private static void filterEntryAndMatches() {
        checkEquals(ArtecAspectDefinition.AspectCategory.SPECIALISATION,
                ArtecAspectDefinition.TECHNICAL_PROCESS.category(), "entrée en section Spécialisations");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("@technicalProcess.Statut"),
                "filtre — forme persistée normalisée couverte");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("@TechnicalProcess.Statut"),
                "filtre — variante de casse arobée couverte aussi");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsProperty("TechnicalProcess.Statut"),
                "filtre — forme legacy couverte (arbitrage utilisateur)");

        IArchimateElement element = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        element.setName("Processus technique");
        addProperty(element, "@technicalProcess.Statut", "Backloged");
        addProperty(element, "@task.Label", "une tâche");
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.ownsPropertyOn(element, "@technicalProcess.Statut"),
                "ownsPropertyOn — @technicalProcess.Statut passe le filtre Technical Process");
        check(!ArtecAspectDefinition.TECHNICAL_PROCESS.ownsPropertyOn(element, "@task.Label"),
                "ownsPropertyOn — @task.Label ne passe PAS le filtre Technical Process");

        // Éligibilité 3 états : TechnologyProcess éligible, ImplementationEvent non éligible.
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.isEligibleOn(element),
                "éligible sur TechnologyProcess");
        check(!ArtecAspectDefinition.TECHNICAL_PROCESS.isEligibleOn(
                IArchimateFactory.eINSTANCE.createImplementationEvent()),
                "non éligible sur ImplementationEvent");
        // Activation par profil posé.
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName("arc.ArcTechnicalProcess");
        element.getProfiles().add(profile);
        check(ArtecAspectDefinition.TECHNICAL_PROCESS.isActiveOn(element),
                "active sur TechnologyProcess portant le profil arc.ArcTechnicalProcess");
    }

    // _____ Menu « From TechnicalProcess » : pose puis initialisation _____

    private static void fromMenuPoseThenInit() {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        element.setName("Mon process");
        IDiagramModelArchimateObject dmo = newDmo(element);
        MenuManager root = new MenuManager("(@@) Vince Extension", "root");

        // 1) Profil absent → action de pose.
        ArcTechnicalProcessFromMenu.fill(root, element, dmo);
        IMenuManager fromTp = ArcAspectMenus.findSubMenuById(root, ArcTechnicalProcessFromMenu.MENU_ID);
        checkNotNull(fromTp, "From TechnicalProcess — sous-menu créé sur TechnologyProcess sans profil");
        checkEquals("From TechnicalProcess", ((MenuManager) fromTp).getMenuText(), "label « From TechnicalProcess »");
        checkEquals(1, fromTp.getItems().length, "une action (pose) quand le profil est absent");
        checkEquals(ArcFromProfileMenus.fromMenuId("arc.ArcTechnicalProcess"), ArcTechnicalProcessFromMenu.MENU_ID,
                "id stable dérivé du profil principal");

        // Exécute la pose.
        ((org.eclipse.jface.action.ActionContributionItem) fromTp.getItems()[0]).getAction().run();
        check(hasProfile(element, "arc.ArcTechnicalProcess"), "pose — profil arc.ArcTechnicalProcess posé");

        // 2) Profil porté → action d'initialisation/présentation.
        MenuManager root2 = new MenuManager("(@@) Vince Extension", "root2");
        ArcTechnicalProcessFromMenu.fill(root2, element, dmo);
        IMenuManager fromTp2 = ArcAspectMenus.findSubMenuById(root2, ArcTechnicalProcessFromMenu.MENU_ID);
        checkNotNull(fromTp2, "From TechnicalProcess — sous-menu créé quand le profil est porté");
        checkEquals(1, fromTp2.getItems().length, "une action (initialisation) quand le profil est porté");
        ((org.eclipse.jface.action.ActionContributionItem) fromTp2.getItems()[0]).getAction().run();
        checkEquals("Backloged", findProperty(element, "@technicalProcess.Statut"),
                "initialisation — statut « Backloged » posé par l'action explicite");
        checkEquals("#33CC33", dmo.getFillColor(), "initialisation — présentation verte réappliquée");
    }

    // _____ Éligibilité, gating FEAT_041, pas de menu vide _____

    private static void fromMenuEligibilityAndGating() {
        // Concept non TechnologyProcess → aucun menu.
        IArchimateElement event = IArchimateFactory.eINSTANCE.createImplementationEvent();
        event.setName("Événement");
        MenuManager root = new MenuManager("root", "root");
        ArcTechnicalProcessFromMenu.fill(root, event, newDmo(event));
        checkEquals(0, root.getItems().length, "ImplementationEvent → aucun menu From TechnicalProcess");

        // Profil porté mais SANS DMO → aucun menu (revue M1 réserve 6 : pas de menu vide).
        IArchimateElement tp = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        tp.setName("Process sans DMO");
        IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
        profile.setName("arc.ArcTechnicalProcess");
        tp.getProfiles().add(profile);
        MenuManager root2 = new MenuManager("root2", "root2");
        ArcTechnicalProcessFromMenu.fill(root2, tp, null);
        checkEquals(0, root2.getItems().length, "profil porté sans DMO → aucun menu vide");

        // FEAT_041 désactivée → aucun menu (puis réactivée).
        IArchimateElement tp2 = IArchimateFactory.eINSTANCE.createTechnologyProcess();
        tp2.setName("Process gateé");
        MenuManager root3 = new MenuManager("root3", "root3");
        ArcFeatures.setActive(ArcFeatureId.FEAT_041_TECHNICAL_PROCESS, false);
        try {
            ArcTechnicalProcessFromMenu.fill(root3, tp2, newDmo(tp2));
            checkEquals(0, root3.getItems().length, "FEAT_041 désactivée → aucun menu");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_041_TECHNICAL_PROCESS, true);
        }
        ArcTechnicalProcessFromMenu.fill(root3, tp2, newDmo(tp2));
        checkEquals(1, root3.getItems().length, "FEAT_041 réactivée → menu de nouveau présent");
    }

    // _____ Helpers _____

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

    private static String findProperty(IArchimateElement element, String key) {
        for (IProperty property : element.getProperties()) {
            if (key.equals(property.getKey())) {
                return property.getValue();
            }
        }
        return null;
    }

    private static boolean hasProfile(IArchimateElement element, String profileName) {
        for (IProfile profile : element.getProfiles()) {
            if (profileName.equals(profile.getName())) {
                return true;
            }
        }
        return false;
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

    private static void checkNotNull(Object actual, String message) {
        check(actual != null, message + " — attendu non null");
    }
}
