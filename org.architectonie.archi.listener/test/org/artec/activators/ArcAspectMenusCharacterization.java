package org.artec.activators;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.doma.arcon.aspects.base.adr.base.ArcAdrAspect;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.base.riskable.abs.IArcRiskable;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateModel;

/** Caractérisation headless du nommage homogène des sous-menus d'aspects. */
public final class ArcAspectMenusCharacterization {

    private static int checks;
    private static int failures;

    private ArcAspectMenusCharacterization() {
    }

    public static void main(String[] args) {
        run("Labels portés par les aspects", ArcAspectMenusCharacterization::aspectConstantsShareTaskPattern);
        run("Labels du registre partagé", ArcAspectMenusCharacterization::registryLabelsShareTaskPattern);
        run("Menus réellement créés", ArcAspectMenusCharacterization::createdMenusShareTaskPattern);
        run("Variante explicite des contributeurs", ArcAspectMenusCharacterization::explicitContributorVariantKeepsCanonicalLabels);
        run("Contributeur Risk et actions préservées", ArcAspectMenusCharacterization::riskContributorKeepsLabelAndActions);
        run("Activateurs homogènes", ArcAspectMenusCharacterization::activatorLabelsKeepTheirDistinctPattern);
        run("Ordre alphabétique préservé", ArcAspectMenusCharacterization::labelChangePreservesAlphabeticalOrder);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcAspectMenus : " + checks + " checks");
    }

    private static void aspectConstantsShareTaskPattern() {
        checkEquals("as @ Task @", IArcTaskAble.ASPECT_MENU_LABEL, "Label Task");
        checkEquals("as @ ADR @", ArcAdrAspect.ASPECT_MENU_LABEL, "Label ADR");
        checkEquals("as @ Risk @", IArcRiskable.ASPECT_MENU_LABEL, "Label Risk");
        checkEquals("as @ Observable @", IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE,
                "Label Observable");
    }

    private static void registryLabelsShareTaskPattern() {
        checkEquals("as @ Task @", ArcAspectMenus.aspectActionLabel("task"), "Registre Task");
        checkEquals("as @ ADR @", ArcAspectMenus.aspectActionLabel("adr"), "Registre ADR");
        checkEquals("as @ Risk @", ArcAspectMenus.aspectActionLabel("risk"), "Registre Risk");
        checkEquals("as @ Observable @", ArcAspectMenus.aspectActionLabel("obs"), "Registre Observable");
        checkEquals("as @ Mitigation @", ArcAspectMenus.aspectActionLabel("mitigation"),
                "Label générique dérivé");
    }

    private static void createdMenusShareTaskPattern() {
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        String[] aspects = { "task", "adr", "risk", "obs" };
        String[] expectedLabels = { "as @ Task @", "as @ ADR @", "as @ Risk @", "as @ Observable @" };
        for (int i = 0; i < aspects.length; i++) {
            MenuManager menu = ArcAspectMenus.ensureAspectMenu(local, aspects[i]);
            checkEquals(expectedLabels[i], menu.getMenuText(), "Menu créé pour " + aspects[i]);
            checkEquals(ArcAspectMenus.aspectMenuId(aspects[i]), menu.getId(),
                    "ID inchangé pour " + aspects[i]);
        }
    }

    private static void explicitContributorVariantKeepsCanonicalLabels() {
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        assertExplicitMenu(local, "task", IArcTaskAble.ASPECT_MENU_LABEL, "as @ Task @");
        assertExplicitMenu(local, "adr", ArcAdrAspect.ASPECT_MENU_LABEL, "as @ ADR @");
        assertExplicitMenu(local, "risk", IArcRiskable.ASPECT_MENU_LABEL, "as @ Risk @");
    }

    private static void assertExplicitMenu(MenuManager parent, String aspect, String label,
            String expectedLabel) {
        MenuManager created = ArcAspectMenus.ensureAspectMenu(parent, aspect, label);
        checkEquals(expectedLabel, created.getMenuText(), "Variante explicite " + aspect);
        checkEquals(ArcAspectMenus.aspectMenuId(aspect), created.getId(), "ID explicite " + aspect);
        checkSame(created, ArcAspectMenus.ensureAspectMenu(parent, aspect),
                "Menu partagé sans doublon " + aspect);
    }

    private static void riskContributorKeepsLabelAndActions() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");

        ArcRiskAspectMenu.fillForDiagram(local, model);

        MenuManager risk = (MenuManager) ArcAspectMenus.findSubMenuById(local,
                ArcAspectMenus.aspectMenuId("risk"));
        checkEquals("as @ Risk @", risk.getMenuText(), "Label du contributeur Risk");
        checkEquals(3, risk.getItems().length, "Les trois actions Risk sont préservées");
    }

    private static void activatorLabelsKeepTheirDistinctPattern() {
        checkEquals("as Task ...", ArcAspectMenus.aspectActivatorLabel(IArcTaskAble.ASPECT_NAME),
                "Activateur Task");
        checkEquals("as ADR ...", ArcAspectMenus.aspectActivatorLabel(ArcAdrAspect.ASPECT_NAME),
                "Activateur ADR");
        checkEquals("as Riskable ...", ArcAspectMenus.aspectActivatorLabel(IArcRiskable.ASPECT_NAME),
                "Activateur Riskable");
        checkEquals("as Observable ...",
                ArcAspectMenus.aspectActivatorLabel(IArcResourceSimplObservable.ASPECT_NAME),
                "Activateur Observable");
    }

    private static void labelChangePreservesAlphabeticalOrder() {
        MenuManager local = new MenuManager("Local Aspects", "aspects.local.menu");
        ArcAspectMenus.ensureAspectMenu(local, "task");
        ArcAspectMenus.ensureAspectMenu(local, "risk");
        ArcAspectMenus.ensureAspectMenu(local, "adr");

        ArcAspectMenus.sortAspectMenus(local);

        IContributionItem[] items = local.getItems();
        checkEquals(3, items.length, "Nombre de menus inchangé");
        checkEquals(ArcAspectMenus.aspectMenuId("adr"), items[0].getId(), "ADR reste premier");
        checkEquals(ArcAspectMenus.aspectMenuId("risk"), items[1].getId(), "Risk reste deuxième");
        checkEquals(ArcAspectMenus.aspectMenuId("task"), items[2].getId(), "Task reste troisième");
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

    private static void checkSame(Object expected, Object actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " : instances différentes");
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " : expected=<" + expected + "> but was=<" + actual + ">");
        }
    }
}
