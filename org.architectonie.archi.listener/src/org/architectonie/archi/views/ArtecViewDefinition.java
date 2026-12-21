package org.architectonie.archi.views;

/**
 * Définition centralisée des vues introduites par le listener Architectonie.
 *
 * <p>Le libellé d'onglet est {@code symbol + label}. Le libellé Managed Views ajoute le
 * marqueur de feature. Logger utilise 🪵 (bûche/log, marron) et Terminal ⬛ (écran noir).</p>
 */
public enum ArtecViewDefinition {

    PROPERTIES("♏", "Properties - Artec", "org.architectonie.archi.views.ArcPropertiesView",
            "#FEAT_024", "Scorpion"),
    MCP("♈", "MCP - Artec", "org.architectonie.archi.views.ArtecMcpView",
            "#FEAT_032", "Bélier"),
    JSHELL("♌", "JShell - Artec", "org.architectonie.archi.views.JShellView",
            "#FEAT_30", "Lion"),
    JSHELL_EVOLV("♋", "JShell Evolv. - Artec",
            "org.architectonie.archi.views.jshell.evolv.JShellEvolvView",
            "#FEAT_30.1", "Cancer"),
    PYTHON("⛎", "Python - Artec", "org.architectonie.archi.views.PythonShellView",
            "#FEAT_31", "Serpentaire"),
    PALETTE("♑", "Palette - Artec", "org.artec.view.ArcPaletteView",
            "#FEAT_015", "Capricorne"),
    SEARCH("♐", "Search - Artec", "org.architectonie.archi.views.SearchArtecView",
            "#FEAT_034", "Sagittaire"),
    LOGGER("🪵", "Logger - Artec", "org.architectonie.archi.views.SimpleListenerView",
            "#FEAT_035", "Bois / bûche — log, dominance marron"),
    TERMINAL("⬛", "Terminal - Artec", "org.architectonie.archi.views.CustomTerminalView",
            "#FEAT_036", "Écran noir — console, dominance noire");

    private final String symbol;
    private final String label;
    private final String viewId;
    private final String feature;
    private final String signification;

    ArtecViewDefinition(String symbol, String label, String viewId, String feature, String signification) {
        this.symbol = symbol;
        this.label = label;
        this.viewId = viewId;
        this.feature = feature;
        this.signification = signification;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getLabel() {
        return label;
    }

    public String getViewId() {
        return viewId;
    }

    public String getFeature() {
        return feature;
    }

    public String getSignification() {
        return signification;
    }

    /** Label strict de l'onglet, sans suffixe de feature. */
    public String tabLabel() {
        return symbol + label;
    }

    /** Label strict du menu Managed Views, avec suffixe de feature lorsqu'il existe. */
    public String menuLabel() {
        return feature.isEmpty() ? tabLabel() : tabLabel() + " " + feature;
    }
}
