package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import com.archimatetool.model.IApplicationFunction;
import com.archimatetool.model.IApplicationProcess;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IBusinessProcess;
import com.archimatetool.model.IConstraint;
import com.archimatetool.model.IDriver;
import com.archimatetool.model.IGrouping;
import com.archimatetool.model.IImplementationEvent;
import com.archimatetool.model.IOutcome;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.ITechnologyProcess;

/**
 * Définition centralisée des ASPECTS portés par une entité — pendant aspect de
 * {@link ArtecViewDefinition} (qui centralise les Views).
 *
 * <p>Lot 4G — symbolisation des aspects (comme les Views) en vue du sélecteur d'aspect
 * à base de toggles dans le filtre de « Properties - Artec ». Chaque aspect déclare :
 * <ul>
 *   <li>un <b>symbole</b> évocateur (affiché sur les toggles et dans les menus) ;</li>
 *   <li>sa <b>clé</b> stable ({@code task}, {@code risk}, {@code obs}, {@code adr},
 *       {@code cmd}, {@code path}, {@code repres}, {@code projection}) — les 4 premières sont
 *       enregistrées dans le registre de menus {@code ArcAspectMenus} ; les 4 clés généralisées
 *       (cmd/path/repres/projection) n'y sont PAS encore enregistrées (revue rev-aspects4 R7,
 *       sans impact fonctionnel : le label est dérivé par convention) ;</li>
 *   <li>ses <b>profils</b> Archi et ses <b>préfixes de properties</b> — utilisés pour la
 *       détection d'aspect actif et le filtrage des properties par aspect ;</li>
 *   <li>sa <b>feature de référence</b> ({@link #featureRef()}) — affichée dans le tooltip
 *       du toggle (traçabilité features).</li>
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
 *
 * <p><b>Lot « aspects généralisés » (2026-12-22)</b> : {@link #CMD} (Commandable),
 * {@link #PATH} (Pathable), {@link #REPRES} (Representable) et {@link #PROJ} (Projectionable)
 * standardisés comme les 4 premiers — arbitrages utilisateur du 2026-12-22 (symboles
 * ⌘ ➔ ▣ ⧉ validés ; Commandable limité aux Process ; Projectionable limité aux Grouping ;
 * activation réelle prime sur l'éligibilité — R1 ; FEAT_039 proposée au backlog pour
 * Representable).
 */
public enum ArtecAspectDefinition {

    TASK("✓", "task", "Task", "Activité — Task, TaskEvent, Journey",
            List.of("arc.ArcTask", "arc.ArcTaskEvent", "arc.ArcJourney"),
            List.of("@task.", "task."),
            "#FEAT_0016"),

    RISK("⚠", "risk", "Risk", "Risque — aspect Riskable",
            List.of("arc.ArcRisk"),
            List.of("@risk.", "risk.", "@aspect.riskable"),
            "#FEAT_0016"),

    OBS("◉", "obs", "Observable", "Observabilité — ressource observée",
            List.of(), // pas de profil dédié identifié : détection par properties
            // 4G.1 (revue) : couvrir la forme arobasée "@obs.*" (ex. @obs.uri) ET la forme
            // canonique legacy "Obs.*" (constantes IArcResourceSimplObservable : Obs.update,
            // Obs.status, Obs.pressure.delay). Le préfixe "@obs" SANS point est retiré :
            // il matchait trop largement (@observer, @obs2... — faux positifs latents).
            List.of("@obs.", "Obs."),
            "#FEAT_0016"),

    ADR("⇄", "adr", "ADR", "Architecture Decision Record",
            List.of("arc.ArcADR"),
            List.of("@adr.", "adr.", "@aspect.adr"),
            "#FEAT_0016"),

    // ===== Lot « aspects généralisés » (2026-12-22) =====

    /** Aspect <b>Commandable</b> — {@code IArcCommandAble} (artec-archi
     *  {@code aspects/base/commandable} depuis le lot « transfert aspects » 2026-12-22 :
     *  {@code @cmd}, {@code @cmd.Main}, {@code @cmd.Main.Details} ; méthodes de vue/fabrique
     *  dans le listener {@code ArcCommandAbleViews}, {@code ArcCommandEd} restant côté listener).
     *  Éligibilité validée utilisateur : UNIQUEMENT les Process (Business / Application /
     *  Technology = « Implementation »), avec activation prime (R1).
     *  <p>Revue rev-aspects4 R4 — DIVERGENCE documentée : {@code ArcCommandAbleViews.isReallyCommandAble}
     *  (ex-{@code IArcCommandAble.isReallyCommandAble}, déplacée lors du lot « transfert aspects »
     *  2026-12-22) cible {@code ITechnologyElement} (pas les Process) et {@code ArcCommandEd} détecte les command
     *  lines par {@code startsWith("@cmd") && endsWith("@start")} — le marqueur {@code @start} n'est
     *  PAS couvert par le présent filtre de vue. L'arbitrage utilisateur (Process uniquement) prime
     *  pour le filtre ; l'alignement enum/métier et le sort du marqueur {@code @start} sont tracés
     *  au backlog (FEATURES_BACKLOG.md §6). */
    CMD("⌘", "cmd", "Commandable", "Commandes — processus porteur de commandes (@cmd, @cmd.Main)",
            List.of(), // pas de profil dédié : détection par properties
            List.of("@cmd.", "@cmd"),
            "#FEAT_0020"),

    /** Aspect <b>Pathable</b> — {@code IArcPathAble} (artec-archi {@code aspects/base/pathable}
     *  depuis le lot « transfert aspects » 2026-12-22 : {@code @path}, défaut {@code ${name}}).
     *  Éligible sur tout concept. */
    PATH("➔", "path", "Pathable", "Chemin — entité porteuse de chemin (@path)",
            List.of(),
            List.of("@path.", "@path"),
            "#FEAT_0023"),

    /** Aspect <b>Representable</b> — {@code IArcRepresentAble} (listener
     *  {@code aspects/representable} : {@code @repres}, {@code @repres.Repro} dont le défaut est
     *  {@code md,jira,openoffice,json}). Feature dédiée <b>FEAT_039 proposée au backlog</b> ;
     *  tooltip sur FEAT_0016 en attendant (arbitrage utilisateur 2026-12-22). */
    REPRES("▣", "repres", "Representable",
            "Représentations — rendus multiples (@repres.Repro : md, jira, openoffice, json)",
            List.of(),
            List.of("@repres.", "@repres"),
            "#FEAT_0016"),

    /** Aspect <b>Projectionable</b> — {@code IArcProjectionAble} (artec-archi
     *  {@code aspects/base/projectionable} : {@code @archi.create.view.*} — name/filter/width/
     *  height/x/y/folder.path, vues indicées {@code <n>} — {@code @archi.grouping.ref}, profil
     *  {@code arc.ArcContainerProjector} et marqueur {@code @aspect.projectionable} posés par
     *  {@code conferProjectionAspect}).
     *  Éligibilité validée utilisateur : restreinte aux <b>Grouping</b> (containers projectors),
     *  avec activation prime (R1). */
    PROJ("⧉", "projection", "Projectionable",
            "Projection — vues projetées / reflets (@archi.create.view.*)",
            // Revue rev-aspects4 R1 : profil CONFÉRANT l'aspect (IArcProjectionAble.ASPECT_PROFILE_NAME,
            // posé par conferProjectionAspect) — sans lui, un Grouping conféré mais sans vue encore
            // déclarée était ELIGIBLE_INACTIVE (non filtrable) alors que isReallyProjectionEd métier
            // = true.
            List.of("arc.ArcContainerProjector"),
            // + marqueur EXACT de confération (IArcProjectionAble.PROPERTY_ASPECT_PROJECTIONABLE_AROBASE_).
            List.of("@archi.create.view.", "@archi.grouping.ref", "@aspect.projectionable"),
            "#FEAT_0024_1_1");

    /** Lot 4G — feature CHAPEAU du « sélecteur d'aspects » dans Properties - Artec (label du
     *  panel). Chaque aspect porte SA PROPRE feature de référence ({@link #featureRef()})
     *  affichée dans son tooltip. */
    public static final String ASPECT_FILTER_FEATURE = "#FEAT_0016";

    private final String symbol;
    private final String aspectKey;
    private final String label;
    private final String signification;
    private final List<String> profileNames;
    private final List<String> propertyPrefixes;
    private final String featureRef;

    ArtecAspectDefinition(String symbol, String aspectKey, String label, String signification,
            List<String> profileNames, List<String> propertyPrefixes, String featureRef) {
        this.symbol = symbol;
        this.aspectKey = aspectKey;
        this.label = label;
        this.signification = signification;
        this.profileNames = profileNames;
        this.propertyPrefixes = propertyPrefixes;
        this.featureRef = featureRef;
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

    /** @return la feature de référence de CET aspect (tooltip du toggle) — ex. {@code #FEAT_0020}
     *  pour Commandable. Source unique de traçabilité features par aspect. */
    public String featureRef() {
        return featureRef;
    }

    /** Label court pour un toggle : symbole + nom (ex. "✓ Task"). */
    public String toggleLabel() {
        return symbol + " " + label;
    }

    /**
     * Lot 4G — tooltip élégant du filtre : expose le concept « aspect », sa signification et la
     * feature de référence PROPRE à l'aspect. Format :
     * « Aspect « X » <symbole> — <signification> » puis « Filtre les properties de cet aspect —
     * <featureRef> ».
     */
    public String tooltipText() {
        return "Aspect « " + label + " » " + symbol + " — " + signification
                + "\nFiltre les properties de cet aspect — " + featureRef;
    }

    /**
     * @return true si la clé de property appartient à cet aspect (préfixe ou marqueur exact).
     *         Pur et headless : cœur du filtrage par aspect.
     *         <p>Revue « 3 états » (mineure) : une entrée de {@link #propertyPrefixes}
     *         <b>terminée par {@code .}</b> est un PRÉFIXE ({@code startsWith}) ; une entrée
     *         <b>sans point final</b> est un MARQUEUR EXACT ({@code equals}) — évite les faux
     *         positifs du type {@code @aspect.riskableX} matché par {@code @aspect.riskable}
     *         (même correction que celle déjà documentée pour {@code @obs}).
     */
    public boolean ownsProperty(String propertyKey) {
        if (propertyKey == null) {
            return false;
        }
        for (String prefix : propertyPrefixes) {
            if (prefix.endsWith(".")) {
                if (propertyKey.startsWith(prefix)) {
                    return true;
                }
            } else if (propertyKey.equals(prefix)) {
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

    // ===== Lot « filtre Properties 3 états » — éligibilité vs activation =====

    /** État d'un aspect pour une entité donnée (filtre Properties - Artec, 3 états visuels). */
    public enum AspectState {
        /** L'aspect ne peut PAS concerner cette entité (type non éligible) → toggle grisé. */
        INELIGIBLE,
        /** L'aspect pourrait concerner l'entité mais n'y est pas activé → toggle grisé-bleuté. */
        ELIGIBLE_INACTIVE,
        /** L'aspect est porté par l'entité (profil ou property) → checkbox active, filtrable. */
        ACTIVE
    }

    /**
     * Lot « 3 états » — @return true si cet aspect PEUT concerner ce type d'entité (éligibilité
     * métier, distincte de l'activation). Règles validées utilisateur :
     * <ul>
     *   <li>ADR → Outcome / Driver ;</li>
     *   <li>Risk → Constraint ;</li>
     *   <li>Task → ImplementationEvent / ApplicationFunction (couvre « Feature », spécialisation
     *       arc.ArcFeature d'ApplicationFunction) ;</li>
     *   <li>Observable, Pathable, Representable → potentiellement tout <b>concept</b>
     *       (éléments ET relations) ;</li>
     *   <li><b>Commandable → UNIQUEMENT les Process</b> (BusinessProcess / ApplicationProcess /
     *       TechnologyProcess = « Implementation ») — arbitrage utilisateur 2026-12-22 ;</li>
     *   <li><b>Projectionable → UNIQUEMENT les Grouping</b> (containers projectors) — arbitrage
     *       utilisateur 2026-12-22.</li>
     * </ul>
     * <p>Revue « 3 états » R1 : l'activation réelle prime sur l'éligibilité (voir
     * {@link #stateOn}) — un type non éligible mais porteur de properties de l'aspect reste
     * ACTIVE et filtrable.
     */
    public boolean isEligibleOn(IArchimateConcept concept) {
        if (concept == null) {
            return false;
        }
        // Aspects « potentiellement tout concept » (éléments ET relations).
        if (this == OBS || this == PATH || this == REPRES) {
            return true;
        }
        if (!(concept instanceof IArchimateElement el)) {
            return false;
        }
        return switch (this) {
            case ADR -> el instanceof IOutcome || el instanceof IDriver;
            case RISK -> el instanceof IConstraint;
            case TASK -> el instanceof IImplementationEvent || el instanceof IApplicationFunction;
            case CMD -> el instanceof IBusinessProcess || el instanceof IApplicationProcess
                    || el instanceof ITechnologyProcess;
            case PROJ -> el instanceof IGrouping;
            // Revue rev-aspects4 R3 : cas EXPLICITES, SANS default — le compilateur impose
            // l'exhaustivité : un 9e aspect ajouté plus tard NE compilera pas silencieusement
            // comme « éligible sur tout élément ».
            case OBS, PATH, REPRES -> true; // déjà retournés ci-dessus (tout concept) — garde-fou
        };
    }

    /**
     * Lot « 3 états » — @return l'état de cet aspect pour l'entité : INELIGIBLE (type non éligible),
     * ELIGIBLE_INACTIVE (éligible mais non activé) ou ACTIVE (profil posé ou property de l'aspect).
     * <p>Revue « 3 états » R1 : l'<b>activation réelle prime sur l'éligibilité de type</b> — un
     * aspect effectivement porté (profil ou property) reste ACTIVE et donc filtrable même sur un
     * type non éligible (ex. relation portant {@code Obs.status}, élément non-Constraint portant
     * {@code @risk.*}, non-process portant {@code @cmd.*}, non-Grouping portant
     * {@code @archi.create.view.*}).
     */
    public AspectState stateOn(IArchimateConcept concept) {
        if (concept == null) {
            return AspectState.INELIGIBLE;
        }
        if (isActiveOn(concept)) {
            return AspectState.ACTIVE;
        }
        return isEligibleOn(concept) ? AspectState.ELIGIBLE_INACTIVE : AspectState.INELIGIBLE;
    }
}
