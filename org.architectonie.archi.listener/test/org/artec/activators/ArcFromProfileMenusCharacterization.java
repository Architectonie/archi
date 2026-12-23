package org.artec.activators;

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.MenuManager;

/**
 * Lot M1 (2026-12-23) — Caractérisation headless du mécanisme des sous-menus « From $X »
 * ({@link ArcFromProfileMenus}) du Menu Contextuel sur entité, et de la requalification
 * ADR/Journey en SPÉCIALISATIONS (arbitrage utilisateur « Aspects vs Spécialisations ») :
 * stéréotype dérivé du profil principal, labels « From $X », ids stables, et sortie de l'ADR
 * du registre des menus d'aspects. Sans SWT.
 */
public final class ArcFromProfileMenusCharacterization {

    private static int checks;
    private static int failures;

    private ArcFromProfileMenusCharacterization() {
    }

    public static void main(String[] args) {
        run("Stéréotype dérivé du profil principal", ArcFromProfileMenusCharacterization::stereotype);
        run("Labels « From $X »", ArcFromProfileMenusCharacterization::labels);
        run("Ids stables", ArcFromProfileMenusCharacterization::ids);
        run("Menu réel créé (ensureFromMenu)", ArcFromProfileMenusCharacterization::createdMenu);
        run("Nom de travail du menu racine", ArcFromProfileMenusCharacterization::rootMenuWorkingName);
        run("ADR sorti du registre des aspects (lot M1)", ArcFromProfileMenusCharacterization::adrOutOfAspectRegistry);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcFromProfileMenus : " + checks + " checks");
    }

    private static void stereotype() {
        checkEquals("Journey", ArcFromProfileMenus.stereotypeOf("arc.ArcJourney"), "arc.ArcJourney → Journey");
        checkEquals("ADR", ArcFromProfileMenus.stereotypeOf("arc.ArcADR"), "arc.ArcADR → ADR");
        checkEquals("TaskEvent", ArcFromProfileMenus.stereotypeOf("arc.ArcTaskEvent"), "arc.ArcTaskEvent → TaskEvent");
        checkEquals("Risk", ArcFromProfileMenus.stereotypeOf("arc.ArcRisk"), "arc.ArcRisk → Risk");
        checkEquals("X", ArcFromProfileMenus.stereotypeOf("arc.X"), "arc.X → X (préfixe arc. seul)");
        checkEquals("?", ArcFromProfileMenus.stereotypeOf(null), "null → ?");
        checkEquals("?", ArcFromProfileMenus.stereotypeOf(""), "vide → ?");
        checkEquals("?", ArcFromProfileMenus.stereotypeOf("arc.Arc"), "arc.Arc seul → ?");
    }

    private static void labels() {
        checkEquals("From Journey", ArcFromProfileMenus.fromLabel("arc.ArcJourney"), "label From Journey");
        checkEquals("From ADR", ArcFromProfileMenus.fromLabel("arc.ArcADR"), "label From ADR");
        checkEquals("From TaskEvent", ArcFromProfileMenus.fromLabel("arc.ArcTaskEvent"), "label From TaskEvent");
        checkEquals("From ?", ArcFromProfileMenus.fromLabel(null), "label null → From ?");
        // Lot M1 : ces labels ne portent PAS le pattern aspectuel « as @ X @ ».
        check(!ArcFromProfileMenus.fromLabel("arc.ArcJourney").contains("as @"),
                "From Journey sans pattern aspectuel « as @ »");
        check(!ArcFromProfileMenus.fromLabel("arc.ArcADR").contains("as @"),
                "From ADR sans pattern aspectuel « as @ »");
    }

    private static void ids() {
        checkEquals("from.profile.arc.ArcJourney", ArcFromProfileMenus.fromMenuId("arc.ArcJourney"),
                "id From Journey");
        checkEquals("from.profile.arc.ArcADR", ArcFromProfileMenus.fromMenuId("arc.ArcADR"), "id From ADR");
        checkEquals("from.profile.?", ArcFromProfileMenus.fromMenuId(null), "id null");
        checkEquals(ArcFromProfileMenus.fromMenuId("arc.ArcADR"), ArcAdrFromMenu.MENU_ID,
                "ArcAdrFromMenu.MENU_ID aligné sur le mécanisme générique");
    }

    private static void createdMenu() {
        MenuManager root = new MenuManager(IArcExtension.VINCE_EXTENSION, IArcExtension.VINCE_EXTENSION_MENU);
        MenuManager fromJourney = ArcFromProfileMenus.ensureFromMenu(root, "arc.ArcJourney");
        checkEquals("From Journey", fromJourney.getMenuText(), "menu créé : label From Journey");
        checkEquals("from.profile.arc.ArcJourney", fromJourney.getId(), "menu créé : id stable");
        // Idempotent : un second appel retourne le MÊME menu (pas de doublon).
        checkSame(fromJourney, ArcFromProfileMenus.ensureFromMenu(root, "arc.ArcJourney"),
                "ensureFromMenu idempotent (même instance)");
        IContributionItem[] items = root.getItems();
        checkEquals(1, items.length, "un seul sous-menu dans la racine");
        // Deux spécialisations distinctes → deux sous-menus distincts dans la racine.
        ArcFromProfileMenus.ensureFromMenu(root, "arc.ArcADR");
        checkEquals(2, root.getItems().length, "From Journey + From ADR coexistent dans la racine");
    }

    private static void rootMenuWorkingName() {
        checkEquals("Menu Contextuel sur entité", IArcExtension.MENU_CONTEXTUEL_SUR_ENTITE,
                "nom de travail du menu racine (lot M1)");
        checkEquals("(@@) Vince Extension", IArcExtension.VINCE_EXTENSION,
                "label affiché du menu racine inchangé");
    }

    private static void adrOutOfAspectRegistry() {
        // Lot M1 : l'ADR n'est plus enregistré comme label d'aspect — le label dérivé par
        // convention (casse simple) prouve que l'enregistrement dédié a été retiré.
        checkEquals("as @ Adr @", ArcAspectMenus.aspectActionLabel("adr"),
                "ADR hors registre des aspects (label dérivé, plus « as @ ADR @ » enregistré)");
        // Les vrais aspects conservent leurs labels enregistrés.
        checkEquals("as @ Risk @", ArcAspectMenus.aspectActionLabel("risk"), "Risk toujours enregistré");
        checkEquals("as @ Task @", ArcAspectMenus.aspectActionLabel("task"), "Task toujours enregistré");
        checkEquals("as @ Observable @", ArcAspectMenus.aspectActionLabel("obs"), "Observable toujours enregistré");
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

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
