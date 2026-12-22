package org.architectonie.archi.views;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Point d'accès central au registre des vues managées par le listener Architectonie. */
public final class ArtecViewRegistry {

    private static final List<ArtecViewDefinition> MANAGED_VIEWS = List.of(ArtecViewDefinition.values());
    private static final Map<String, ArtecViewDefinition> BY_VIEW_ID = new HashMap<>();

    static {
        for (ArtecViewDefinition view : MANAGED_VIEWS) {
            BY_VIEW_ID.put(view.getViewId(), view);
        }
    }

    private ArtecViewRegistry() {
    }

    /** Vues dans l'ordre strict du registre. */
    public static List<ArtecViewDefinition> managedViews() {
        return MANAGED_VIEWS;
    }

    public static Optional<ArtecViewDefinition> findByViewId(String viewId) {
        return Optional.ofNullable(BY_VIEW_ID.get(viewId));
    }

    public static boolean isManaged(String viewId) {
        return BY_VIEW_ID.containsKey(viewId);
    }

    /** Label d'onglet pour un ID, ou l'ID lui-même si la vue n'est pas managée. */
    public static String tabLabel(String viewId) {
        return findByViewId(viewId).map(ArtecViewDefinition::tabLabel).orElse(viewId);
    }

    /** Label Managed Views pour un ID, ou l'ID lui-même si la vue n'est pas managée. */
    public static String menuLabel(String viewId) {
        return findByViewId(viewId).map(ArtecViewDefinition::menuLabel).orElse(viewId);
    }

    /**
     * Lot C généralisé — label synthétique court avec symbole, ex. {@code "♏ Properties"}.
     * Source de vérité : {@link ArtecViewDefinition#shortLabel()} qui délègue à ArcFeatureId.
     */
    public static String shortLabel(String viewId) {
        return findByViewId(viewId)
                .map(d -> d.getSymbol() + " " + d.shortLabel())
                .orElse(viewId);
    }
}
