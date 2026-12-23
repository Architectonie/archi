package org.artec.activators;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.archi.model.layout.ArcPageFormatLayout;
import org.artec.editor.commands.ArcCmdApplyPageFormat;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.soe.geom.PageFormat;
import org.soe.geom.Size;

import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;

/**
 * Lot G1 « Fiches » (FEAT_040.1) — caractérisation headless du menu « Shape... »
 * ({@link ArcShapeMenu}, libellés anglais, sous « Local View ») et de la chaîne de
 * dimensionnement : formats {@link PageFormat} (artec-sync, mm ISO 216 + DPI 96), calcul
 * {@link ArcPageFormatLayout} et commande undoable {@link ArcCmdApplyPageFormat} (artec-archi).
 * Arbitrages utilisateur 2026-12-23 : 4 formats A4/A5 portrait/landscape, taille exacte du
 * format, position inchangée, menu sous Local View. Sans SWT.
 */
public final class ArcShapeMenuCharacterization {

    private static int checks;
    private static int failures;

    private ArcShapeMenuCharacterization() {
    }

    public static void main(String[] args) {
        run("Formats PageFormat (mm ISO 216 + DPI 96)", ArcShapeMenuCharacterization::pageFormats);
        run("Politique de layout stockée (marges + DPI)", ArcShapeMenuCharacterization::layoutPolicy);
        run("Menu « Shape... » créé (4 entrées anglaises)", ArcShapeMenuCharacterization::menuCreated);
        run("Menu absent sans forme / sur connexion", ArcShapeMenuCharacterization::menuAbsentCases);
        run("Action « A4 Portrait » : taille exacte, position inchangée", ArcShapeMenuCharacterization::actionAppliesExactSize);
        run("Gating FEAT_040", ArcShapeMenuCharacterization::featureGating);
        run("Commande undoable execute/undo", ArcShapeMenuCharacterization::commandUndo);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcShapeMenu : " + checks + " checks");
    }

    private static void pageFormats() {
        checkEquals(4, PageFormat.values().length, "4 formats (A4/A5 × portrait/landscape)");
        checkEquals(new Size(794, 1123), PageFormat.A4_PORTRAIT.toSize(), "A4 portrait @96 DPI = 794×1123 px");
        checkEquals(new Size(1123, 794), PageFormat.A4_LANDSCAPE.toSize(), "A4 landscape @96 DPI = 1123×794 px");
        checkEquals(new Size(559, 794), PageFormat.A5_PORTRAIT.toSize(), "A5 portrait @96 DPI = 559×794 px");
        checkEquals(new Size(794, 559), PageFormat.A5_LANDSCAPE.toSize(), "A5 landscape @96 DPI = 794×559 px");
        checkEquals("A4 Portrait", PageFormat.A4_PORTRAIT.label(), "libellé anglais A4 Portrait");
        checkEquals("A5 Landscape", PageFormat.A5_LANDSCAPE.label(), "libellé anglais A5 Landscape");
        checkEquals(210, PageFormat.A4_PORTRAIT.widthMm(), "A4 = 210 mm de large (ISO 216)");
        checkEquals(297, PageFormat.A4_PORTRAIT.heightMm(), "A4 = 297 mm de haut (ISO 216)");
        checkEquals(new Size(595, 842), PageFormat.A4_PORTRAIT.toSize(72.0), "A4 portrait @72 DPI = 595×842");
    }

    private static void menuCreated() {
        IDiagramModelArchimateObject dmao = newDmao(10, 20, 100, 50);
        MenuManager localView = new MenuManager("Local View", "view.local.menu");
        ArcShapeMenu.fill(localView, dmao);

        IMenuManager shape = ArcAspectMenus.findSubMenuById(localView, ArcShapeMenu.MENU_ID);
        checkNotNull(shape, "sous-menu « Shape... » présent dans Local View");
        checkEquals(ArcShapeMenu.MENU_LABEL, ((MenuManager) shape).getMenuText(), "libellé « Shape... »");
        checkEquals(4, shape.getItems().length, "4 entrées de formats");
        String[] expected = { "A4 Portrait", "A4 Landscape", "A5 Portrait", "A5 Landscape" };
        for (int i = 0; i < expected.length; i++) {
            checkEquals(expected[i], ((ActionContributionItem) shape.getItems()[i]).getAction().getText(),
                    "entrée " + i + " = " + expected[i] + " (anglais)");
            // Règle skill feature-registry n°7 : la feature est référencée dans l'IHM avec « # ».
            String tooltip = ((ActionContributionItem) shape.getItems()[i]).getAction().getToolTipText();
            check(tooltip != null && tooltip.contains("#FEAT_040"),
                    "tooltip entrée " + i + " référence #FEAT_040");
        }
    }

    private static void menuAbsentCases() {
        MenuManager localView = new MenuManager("Local View", "view.local.menu");
        ArcShapeMenu.fill(localView, null);
        checkEquals(0, localView.getItems().length, "composant null → aucun menu");

        // Une connexion n'est PAS un IDiagramModelObject → pas de menu « Shape... ».
        IDiagramModelArchimateConnection connection =
                IArchimateFactory.eINSTANCE.createDiagramModelArchimateConnection();
        ArcShapeMenu.fill(localView, connection);
        checkEquals(0, localView.getItems().length, "connexion → aucun menu (hors IDiagramModelObject)");
    }

    private static void actionAppliesExactSize() {
        IDiagramModelArchimateObject dmao = newDmao(10, 20, 100, 50);
        MenuManager localView = new MenuManager("Local View", "view.local.menu");
        ArcShapeMenu.fill(localView, dmao);
        IMenuManager shape = ArcAspectMenus.findSubMenuById(localView, ArcShapeMenu.MENU_ID);

        // Exécute la 1re entrée (« A4 Portrait ») — headless : fallback apply direct
        // (pas de CommandStack hors workbench), politique DEFAULT (NI 5 mm + bordView 7 mm).
        ((ActionContributionItem) shape.getItems()[0]).getAction().run();

        checkEquals(10, dmao.getBounds().getX(), "position x inchangée");
        checkEquals(20, dmao.getBounds().getY(), "position y inchangée");
        // Zone utile A4 portrait @96 DPI, marges défaut (NI 5 + bordView 7 mm) × facteur 1.15 :
        // 186 mm → 702.99 px × 1.15 = 808 ; 273 mm → 1031.81 × 1.15 = 1187.
        checkEquals(808, dmao.getBounds().getWidth(), "zone utile × 1.15 A4 portrait : 808 px");
        checkEquals(1187, dmao.getBounds().getHeight(), "zone utile × 1.15 A4 portrait : 1187 px");

        // 4e entrée (« A5 Landscape ») sur la même forme : 186 mm → 808 ; 124 mm → 468.66×1.15 = 539.
        ((ActionContributionItem) shape.getItems()[3]).getAction().run();
        checkEquals(808, dmao.getBounds().getWidth(), "A5 landscape utile × 1.15 : 808 px de large");
        checkEquals(539, dmao.getBounds().getHeight(), "A5 landscape utile × 1.15 : 539 px de haut");
        checkEquals(10, dmao.getBounds().getX(), "position toujours inchangée");
    }

    private static void featureGating() {
        IDiagramModelArchimateObject dmao = newDmao(0, 0, 100, 50);
        ArcFeatures.setActive(ArcFeatureId.FEAT_040_FICHES, false);
        try {
            MenuManager localView = new MenuManager("Local View", "view.local.menu");
            ArcShapeMenu.fill(localView, dmao);
            checkEquals(0, localView.getItems().length, "FEAT_040 désactivée → aucun menu « Shape... »");
        } finally {
            ArcFeatures.setActive(ArcFeatureId.FEAT_040_FICHES, true);
        }
        // Ré-activée : le menu revient.
        MenuManager localView = new MenuManager("Local View", "view.local.menu");
        ArcShapeMenu.fill(localView, dmao);
        checkNotNull(ArcAspectMenus.findSubMenuById(localView, ArcShapeMenu.MENU_ID),
                "FEAT_040 ré-activée → menu « Shape... » présent");
    }

    private static void commandUndo() {
        IDiagramModelArchimateObject dmao = newDmao(7, 8, 100, 50);
        // Constructeur politique : DEFAULT (NI 5 mm + bordView 7 mm, DPI 96).
        ArcCmdApplyPageFormat cmd = new ArcCmdApplyPageFormat(dmao, PageFormat.A5_PORTRAIT,
                org.soe.geom.PageLayoutPolicy.DEFAULT);
        check(!cmd.canUndo(), "pas d'undo avant execute");
        cmd.execute();
        // A5 portrait utile × facteur 1.15 : 124 mm → 468.66×1.15 = 539 ; 186 mm → 808.
        checkEquals(539, dmao.getBounds().getWidth(), "execute : A5 portrait utile × 1.15 = 539 px");
        checkEquals(808, dmao.getBounds().getHeight(), "execute : A5 portrait utile × 1.15 = 808 px");
        checkEquals(7, dmao.getBounds().getX(), "execute : position conservée");
        check(cmd.canUndo(), "undo disponible après execute");
        checkEquals(1.15, cmd.getPolicy().facteurEloignement(), "facteur d'éloignement 1.15 stocké");
        cmd.undo();
        checkEquals(100, dmao.getBounds().getWidth(), "undo : largeur d'origine restaurée");
        checkEquals(50, dmao.getBounds().getHeight(), "undo : hauteur d'origine restaurée");
        checkEquals(7, dmao.getBounds().getX(), "undo : position restaurée");
        checkEquals("Apply A5 Portrait", cmd.getLabel(), "label de commande anglais");

        // Calcul pur de la couche adaptateur (politique stockée par défaut, facteur 1.15).
        checkEquals(808, ArcPageFormatLayout.computeTargetBounds(dmao, PageFormat.A4_PORTRAIT).getWidth(),
                "computeTargetBounds 2 args : zone utile × 1.15 A4 portrait 808 px");
        // Compat G1 : variante 3 args (int dpi) = page entière sans marges ni facteur.
        checkEquals(794, ArcPageFormatLayout.computeTargetBounds(dmao, PageFormat.A4_PORTRAIT, 96).getWidth(),
                "computeTargetBounds 3 args : page entière 794 px (compat G1)");
    }

    private static void layoutPolicy() {
        // Variables stockées dans le layout (artec-sync, pur) — formule claire :
        // utile_mm = page − NI − bordView, puis round(mm/25.4 × dpi × facteurEloignement).
        checkEquals(new org.soe.geom.Size(808, 1187),
                org.soe.geom.PageLayoutPolicy.DEFAULT.contentSize(PageFormat.A4_PORTRAIT),
                "politique défaut : A4 portrait utile × 1.15 = 808×1187");
        checkEquals(new org.soe.geom.Size(794, 1123),
                org.soe.geom.PageLayoutPolicy.FULL_PAGE.contentSize(PageFormat.A4_PORTRAIT),
                "politique FULL_PAGE : page entière 794×1123 (compat G1, facteur 1.0)");
        checkEquals(10.0, org.soe.geom.Margins.symmetric(5.0).horizontal(),
                "Margins symétriques 5 mm → 10 mm horizontaux");
        checkEquals(96.0, org.soe.geom.PageLayoutPolicy.DEFAULT.dpi(), "DPI stocké défaut 96");
        checkEquals(org.soe.geom.Margins.symmetric(5.0),
                org.soe.geom.PageLayoutPolicy.DEFAULT.nonImprimable(), "NI stockée 5 mm/côté");
        checkEquals(org.soe.geom.Margins.symmetric(7.0),
                org.soe.geom.PageLayoutPolicy.DEFAULT.bordView(), "bordView stocké 7 mm/côté");
        checkEquals(1.15, org.soe.geom.PageLayoutPolicy.DEFAULT.facteurEloignement(),
                "facteur d'éloignement stocké 1.15 (+15 %)");
        checkEquals(1.15, org.soe.geom.PageLayoutPolicy.DEFAULT_FACTEUR_ELOIGNEMENT,
                "constante DEFAULT_FACTEUR_ELOIGNEMENT = 1.15");
        // Workflow scan 300 DPI + facteur : A4 portrait utile 186×273 mm → 2526×3708 px.
        org.soe.geom.PageLayoutPolicy scan = new org.soe.geom.PageLayoutPolicy(300.0,
                org.soe.geom.PageLayoutPolicy.DEFAULT.nonImprimable(),
                org.soe.geom.PageLayoutPolicy.DEFAULT.bordView(),
                org.soe.geom.PageLayoutPolicy.DEFAULT.facteurEloignement());
        checkEquals(new org.soe.geom.Size(2526, 3708), scan.contentSize(PageFormat.A4_PORTRAIT),
                "politique scan 300 DPI × 1.15 : A4 portrait utile 2526×3708");
    }

    // _____ Helpers _____

    private static IDiagramModelArchimateObject newDmao(int x, int y, int w, int h) {
        IDiagramModelArchimateObject dmao = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmao.setBounds(x, y, w, h);
        return dmao;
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
