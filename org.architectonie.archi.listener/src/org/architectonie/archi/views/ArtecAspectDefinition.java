package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Définition centralisée des ASPECTS portés par une entité — pendant aspect de
 * {@link ArtecViewDefinition} (qui centralise les Views).
 *
 * <p>Lot 4G — symbolisation des aspects (comme les Views) en vue du sélecteur d'aspect
 * à base de toggles dans le filtre de « Properties - Artec ». Chaque aspect déclare :
 * <ul>
 *   <li>un <b>symbole</b> évocateur (affiché sur les toggles et dans les menus) ;</li>
 *   <li>sa <b>clé</b> stable ({@code task}, {@code risk}, {@code obs}, {@code adr}) — alignée
 *       sur le registre de menus {@code ArcAspectMenus} ;</li>
 *   <li>ses <b>profils</b> Archi et ses <b>préfixes de properties</b> — utilisés pour la
 *       détection d'aspect actif et le filtrage des properties par aspect.</li>
 * </ul>
 *
 * <p><b>Détection de VUE</b> (pour le filtre Properties - Artec) : un aspect est dit actif sur
 * une entité si l'un de ses profils est posé OU si au moins une property porte l'un de ses
 * préfixes. C'est une détection unifiée et volontairement simple — elle ne remplace pas les
 * détections métier spécialisées (ex. {@code IArcRiskable.isReallyRisked}), dispersées par
 * aspect. À terme, cette enum portera le graphe de dépendances / compatibilités entre aspects.
 *
 * <p>La désactivation d'un aspect est HORS du premier incrément (arbitrage utilisateur) :
 * les toggles sont un filtre de vue, ils ne modifient pas le modèle.
 */
public enum ArtecAspectDefinition {

    TASK("✓", "task", "Task", "Activité — Task, TaskEvent, Journey",
            List.of("arc.ArcTask", "arc.ArcTaskEvent", "arc.ArcJourney"),
            List.of("@task.", "task.")),

    RISK("⚠", "risk", "Risk", "Risque — aspect Riskable",
            List.of("arc.ArcRisk"),
            List.of("@risk.", "risk.", "@aspect.riskable")),

    OBS("◉", "obs", "Observable", "Observabilité — ressource observée",
            List.of(), // pas de profil dédié identifié : détection par properties
            // 4G.1 (revue) : couvrir la forme arobasée "@obs.*" (ex. @obs.uri) ET la forme
            // canonique legacy "Obs.*" (constantes IArcResourceSimplObservable : Obs.update,
            // Obs.status, Obs.pressure.delay). Le préfixe "@obs" SANS point est retiré :
            // il matchait trop largement (@observer, @obs2... — faux positifs latents).
            List.of("@obs.", "Obs.")),

    ADR("⇄", "adr", "ADR", "Architecture Decision Record",
            List.of("arc.ArcADR"),
            List.of("@adr.", "adr.", "@aspect.adr"));

    /** Lot 4G — feature du « sélecteur d'aspects » dans Properties - Artec, référencée dans les
     *  tooltips. Rattachée à l'aspectualisation transverse (validé utilisateur). Centralisée ici
     *  pour aligner features et docs. */
    public static final String ASPECT_FILTER_FEATURE = "#FEAT_0016";

    private final String symbol;
    private final String aspectKey;
    private final String label;
    private final String signification;
    private final List<String> profileNames;
    private final List<String> propertyPrefixes;

    ArtecAspectDefinition(String symbol, String aspectKey, String label, String signification,
            List<String> profileNames, List<String> propertyPrefixes) {
        this.symbol = symbol;
        this.aspectKey = aspectKey;
        this.label = label;
        this.signification = signification;
        this.profileNames = profileNames;
        this.propertyPrefixes = propertyPrefixes;
    }

    public String getSymbol() {
        return symbol;
    }

    public String getAspectKey() {
        return aspectKey;
    }

    public String getLabel() {
        return label;
    }

    public String getSignification() {
        return signification;
    }

    /** Label court pour un toggle : symbole + nom (ex. "✓ Task"). */
    public String toggleLabel() {
        return symbol + " " + label;
    }

    /**
     * Lot 4G — tooltip élégant du filtre : expose le concept « aspect », sa signification et la
     * feature de référence. Format :
     * « Aspect « X » <symbole> — <signification> » puis « Filtre les properties de cet aspect —
     * <feature> ».
     */
    public String tooltipText() {
        return "Aspect « " + label + " » " + symbol + " — " + signification
                + "\nFiltre les properties de cet aspect — " + ASPECT_FILTER_FEATURE;
    }

    /**
     * @return true si la clé de property appartient à cet aspect (préfixe ou marqueur exact).
     *         Pur et headless : cœur du filtrage par aspect.
     */
    public boolean ownsProperty(String propertyKey) {
        if (propertyKey == null) {
            return false;
        }
        for (String prefix : propertyPrefixes) {
            if (propertyKey.startsWith(prefix) || propertyKey.equals(prefix)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Détection de VUE : l'aspect est-il actif sur ce concept (profil posé ou property
     * portant un préfixe de l'aspect) ?
     */
    public boolean isActiveOn(IArchimateConcept concept) {
        if (concept == null) {
            return false;
        }
        if (concept instanceof IArchimateElement element && element.getProfiles() != null) {
            for (IProfile profile : element.getProfiles()) {
                if (profileNames.contains(profile.getName())) {
                    return true;
                }
            }
        }
        if (concept.getProperties() != null) {
            for (IProperty property : concept.getProperties()) {
                if (ownsProperty(property.getKey())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** @return les aspects actifs sur ce concept, dans l'ordre de déclaration de l'enum. */
    public static List<ArtecAspectDefinition> activeAspectsOn(IArchimateConcept concept) {
        List<ArtecAspectDefinition> actives = new ArrayList<>();
        for (ArtecAspectDefinition aspect : values()) {
            if (aspect.isActiveOn(concept)) {
                actives.add(aspect);
            }
        }
        return actives;
    }

    /** @return l'aspect correspondant à une clé stable, ou null si inconnu. */
    public static ArtecAspectDefinition fromKey(String aspectKey) {
        if (aspectKey == null) {
            return null;
        }
        for (ArtecAspectDefinition aspect : values()) {
            if (aspect.aspectKey.equals(aspectKey)) {
                return aspect;
            }
        }
        return null;
    }
}
