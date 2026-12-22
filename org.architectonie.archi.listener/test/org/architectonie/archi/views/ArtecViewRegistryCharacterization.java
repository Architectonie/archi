package org.architectonie.archi.views;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

/** Vérification headless du registre des vues et de sa correspondance avec plugin.xml. */
public final class ArtecViewRegistryCharacterization {

    private static int checks;

    private ArtecViewRegistryCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        registryContainsTenUniqueViews();
        strictLabelsAndMeanings();
        pluginXmlMatchesRegistry(args.length == 0 ? "plugin.xml" : args[0]);
        documentationMatchesRegistry(args.length < 2 ? "docs/managed-views.md" : args[1]);
        System.out.println("OK ArtecViewRegistry : " + checks
                + " checks (Enum, plugin.xml, Managed Views et documentation)");
    }

    private static void registryContainsTenUniqueViews() {
        checkEquals(10, ArtecViewRegistry.managedViews().size(), "Dix vues managées");
        Set<String> ids = new HashSet<>();
        for (ArtecViewDefinition view : ArtecViewRegistry.managedViews()) {
            ids.add(view.getViewId());
            checkSame(view, ArtecViewRegistry.findByViewId(view.getViewId()).orElseThrow(),
                    "Recherche par ID de " + view.name());
        }
        checkEquals(10, ids.size(), "IDs de vues uniques");
        checkEquals(true, ArtecViewRegistry.findByViewId("unknown").isEmpty(),
                "ID inconnu absent du registre");
        checkEquals("unknown", ArtecViewRegistry.tabLabel("unknown"),
                "Repli du label sur un ID inconnu");
    }

    private static void strictLabelsAndMeanings() {
        checkDefinition(ArtecViewDefinition.PROPERTIES,
                "♏Properties - Artec", "♏Properties - Artec #FEAT_024", "Scorpion");
        checkDefinition(ArtecViewDefinition.MCP,
                "♈MCP - Artec", "♈MCP - Artec #FEAT_032", "Bélier");
        checkDefinition(ArtecViewDefinition.JSHELL,
                "♌JShell - Artec", "♌JShell - Artec #FEAT_030", "Lion");
        checkDefinition(ArtecViewDefinition.JSHELL_EVOLV,
                "♋JShell Evolv. - Artec", "♋JShell Evolv. - Artec #FEAT_030.1", "Cancer");
        checkDefinition(ArtecViewDefinition.PYTHON,
                "⛎Python - Artec", "⛎Python - Artec #FEAT_031", "Serpentaire");
        checkDefinition(ArtecViewDefinition.PALETTE,
                "♑Palette - Artec", "♑Palette - Artec #FEAT_015", "Capricorne");
        checkDefinition(ArtecViewDefinition.SEARCH,
                "♐Search - Artec", "♐Search - Artec #FEAT_034", "Sagittaire");
        checkDefinition(ArtecViewDefinition.LOGGER,
                "🪵Logger - Artec", "🪵Logger - Artec #FEAT_035", "Bois / bûche — log, dominance marron");
        checkDefinition(ArtecViewDefinition.TERMINAL,
                "⬛Terminal - Artec", "⬛Terminal - Artec #FEAT_036", "Écran noir — console, dominance noire");
        checkDefinition(ArtecViewDefinition.MANAGED_VIEWS,
                "📚Managed Views - Artec", "📚Managed Views - Artec #FEAT_037", "Livres — registre/panneau des vues managées");
    }

    private static void checkDefinition(ArtecViewDefinition view, String tabLabel,
            String menuLabel, String signification) {
        checkEquals(tabLabel, view.tabLabel(), "Label d'onglet de " + view.name());
        checkEquals(menuLabel, view.menuLabel(), "Label Managed Views de " + view.name());
        checkEquals(signification, view.getSignification(), "Signification de " + view.name());
        checkEquals(tabLabel, ArtecViewRegistry.tabLabel(view.getViewId()),
                "Registre du label d'onglet de " + view.name());
        checkEquals(menuLabel, ArtecViewRegistry.menuLabel(view.getViewId()),
                "Registre du label menu de " + view.name());
    }

    private static void pluginXmlMatchesRegistry(String path) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setXIncludeAware(false);
        factory.setExpandEntityReferences(false);
        Document document = factory.newDocumentBuilder().parse(new File(path));
        String pluginXml = Files.readString(Path.of(path));
        checkEquals(false, pluginXml.toLowerCase().contains("tigre")
                        || pluginXml.contains("terminal_icon.png"),
                "Aucune icône tigre ou terminal_icon dans plugin.xml");

        Map<String, String> viewNames = new HashMap<>();
        NodeList views = document.getElementsByTagName("view");
        for (int i = 0; i < views.getLength(); i++) {
            Element view = (Element) views.item(i);
            viewNames.put(view.getAttribute("id"), view.getAttribute("name"));
        }
        checkEquals(10, viewNames.size(), "Dix déclarations de vues dans plugin.xml");
        for (ArtecViewDefinition view : ArtecViewRegistry.managedViews()) {
            checkEquals(view.tabLabel(), viewNames.get(view.getViewId()),
                    "Déclaration plugin.xml de " + view.name());
        }

        Element managedMenu = null;
        NodeList menus = document.getElementsByTagName("menu");
        for (int i = 0; i < menus.getLength(); i++) {
            Element menu = (Element) menus.item(i);
            if ("org.architectonie.archi.menu.myPreferredViews.managed".equals(menu.getAttribute("id"))) {
                managedMenu = menu;
                break;
            }
        }
        checkEquals(true, managedMenu != null, "Menu Managed Views présent");

        Map<String, String> commandLabels = new HashMap<>();
        NodeList commands = managedMenu.getElementsByTagName("command");
        for (int i = 0; i < commands.getLength(); i++) {
            Element command = (Element) commands.item(i);
            NodeList parameters = command.getElementsByTagName("parameter");
            String viewId = parameters.getLength() == 0 ? ""
                    : ((Element) parameters.item(0)).getAttribute("value");
            commandLabels.put(viewId, command.getAttribute("label"));
        }
        checkEquals(10, commands.getLength(), "Dix commandes Managed Views");
        checkEquals(10, commandLabels.size(), "Dix IDs de vues dans Managed Views");
        for (ArtecViewDefinition view : ArtecViewRegistry.managedViews()) {
            checkEquals(view.menuLabel(), commandLabels.get(view.getViewId()),
                    "Commande Managed Views de " + view.name());
        }
    }

    private static void documentationMatchesRegistry(String path) throws Exception {
        String markdown = Files.readString(Path.of(path));
        checkEquals(true, markdown.contains("https://www.w3schools.com/charsets/ref_emoji.asp"),
                "Référence W3Schools emoji présente");
        for (ArtecViewDefinition view : ArtecViewRegistry.managedViews()) {
            String row = "| `" + view.tabLabel() + "` | `" + view.menuLabel()
                    + "` | `" + view.getViewId() + "` |";
            checkEquals(true, markdown.contains(row), "Table documentaire de " + view.name());
        }
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " : expected=<" + expected + "> but was=<" + actual + ">");
        }
    }

    private static void checkSame(Object expected, Object actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " : expected same instance");
        }
    }
}
