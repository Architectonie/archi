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
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.ITechnologyProcess;

/**
 * Définition centralisée des ASPECTS et SPÉCIALISATIONS portés par une entité — pendant
 * aspect de {@link ArtecViewDefinition} (qui centralise les Views).
 *
 * <p>Lot 4G — symbolisation des aspects (comme les Views) en vue du sélecteur d'aspect
 * à base de toggles dans le filtre de « Properties - Artec ». Chaque entrée déclare :
 * <ul>
 *   <li>un <b>symbole</b> évocateur (affiché sur les toggles et dans les menus) ;</li>
 *   <li>sa <b>clé</b> stable ({@code task}, {@code risk}, {@code obs}, {@code cmd},
 *       {@code path}, {@code repres}, {@code projection}, {@code adr}, {@code journey},
 *       {@code technicalprocess}) ;</li>
 *   <li>sa <b>catégorie</b> ({@link AspectCategory}) — voir lot M1 ci-dessous ;</li>
 *   <li>ses <b>profils</b> Archi et ses <b>préfixes de properties</b> — utilisés pour la
 *       détection active et le filtrage des properties ;</li>
 *   <li>sa <b>feature de référence</b> ({@link #featureRef()}) — affichée dans le tooltip
 *       du toggle (traçabilité features).</li>
 * </ul>
 *
 * <p><b>Lot M1 (2026-12-23) — Aspects vs Spécialisations</b> (arbitrage utilisateur) : deux
 * catégories distinctes, jusqu'ici confondues :
 * <ul>
 *   <li><b>Aspect</b> ({@link AspectCategory#ASPECT}) : interface {@code *Able} conférable sur
 *       une entité (Riskable, Taskable, Commandable, Pathable, Representable, Projectionable,
 *       Observable). Menu aspectuel « as @ X @ » dans « Local Aspects » ; section « Aspects »
 *       du filtre ;</li>
 *   <li><b>Spécialisation</b> ({@link AspectCategory#SPECIALISATION}) : type d'entité à profil
 *       principal ({@code arc.ArcADR}, {@code arc.ArcJourney}) — PAS d'interface {@code *Able}
 *       dédiée (il n'existe pas de « JourneyAble »). Sous-menu « From $X » accroché directement
 *       au Menu Contextuel sur entité (racine « (@@) Vince Extension ») ; section
 *       « Spécialisations » du filtre, isolée du groupe des aspects.</li>
 * </ul>
 * Une spécialisation peut être <b>scopée par profil</b> ({@link #isProfileScoped()}) : ses
 * préfixes de properties ne filtrent/alerte que sur les entités <b>portant son profil</b>
 * (ex. Journey filtre {@code @task.*} UNIQUEMENT sur les entités profilées arc.ArcJourney —
 * arbitrage utilisateur « filtre scopé par profil »).</p>
 *
 * <p><b>Détection de VUE</b> (pour le filtre Properties - Artec) : une entrée est dite active sur
 * une entité si l'un de ses profils est posé OU (pour les aspects non scopés) si au moins une
 * property porte l'un de ses préfixes. C'est une détection unifiée et volontairement simple —
 * elle ne remplace pas les détections métier spécialisées (ex. {@code IArcRiskable.isReallyRisked}),
 * dispersées par aspect. À terme, cette enum portera le graphe de dépendances / compatibilités
 * entre aspects.</p>
 *
 * <p>La désactivation d'un aspect est HORS du premier incrément (arbitrage utilisateur) :
 * les toggles sont un filtre de vue, ils ne modifient pas le modèle.</p>
 *
 * <p><b>Lot « aspects généralisés » (2026-12-22)</b> : {@link #CMD} (Commandable),
 * {@link #PATH} (Pathable), {@link #REPRES} (Representable) et {@link #PROJ} (Projectionable)
 * standardisés comme les 4 premiers — arbitrages utilisateur du 2026-12-22 (symboles
 * ⌘ ➔ ▣ ⧉ validés ; Commandable limité aux Process ; Projectionable limité aux Grouping ;
 * activation réelle prime sur l'éligibilité — R1 ; FEAT_039 proposée au backlog pour
 * Representable).</p>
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
            "#FEAT_0024_1_1"),

    // ===== Lot M1 (2026-12-23) — SPÉCIALISATIONS (types d'entité profilés, PAS des aspects) =====

    /**
     * <b>Spécialisation ADR</b> (FEAT_028) — profil {@code arc.ArcADR} sur Outcome/Driver,
     * propriétés {@code @adr.*}. Lot M1 : déplacée du groupe des aspects vers la section
     * « Spécialisations » du filtre (arbitrage utilisateur 2026-12-23 : un ADR n'est pas un
     * aspect, il porte des attributs via sa spécialisation). Son menu est le sous-menu
     * « From ADR » du Menu Contextuel sur entité ({@code ArcAdrFromMenu}) — le menu aspectuel
     * « as @ ADR @ » a été SUPPRIMÉ (lot M1).
     * Non scopée par profil : les préfixes {@code @adr.*} filtrent sur toute entité qui les porte.
     */
    ADR("⇄", "adr", "ADR", "Architecture Decision Record — spécialisation (profil arc.ArcADR), propriétés @adr.*",
            List.of("arc.ArcADR"),
            List.of("@adr.", "adr.", "@aspect.adr"),
            "#FEAT_0028", AspectCategory.SPECIALISATION, false),

    /**
     * <b>Spécialisation Journey</b> (FEAT_0013) — profil {@code arc.ArcJourney} sur
     * ImplementationEvent. Lot M1 : nouvelle entrée de la section « Spécialisations »
     * (arbitrage utilisateur 2026-12-23 : une Journey est un type d'entité, il n'existe pas de
     * « JourneyAble »). <b>Scopée par profil</b> : filtre les propriétés {@code @task.*}
     * UNIQUEMENT sur les entités portant le profil arc.ArcJourney (arbitrage « filtre scopé par
     * profil") — la couverture Taskable reste par ailleurs assurée par l'entrée {@link #TASK}.
     * Son menu est le sous-menu « From Journey » du Menu Contextuel sur entité
     * ({@code ArcJourneyFromMenu}).
     */
    JOURNEY("↻", "journey", "Journey",
            "Journey — spécialisation d'ImplementationEvent (profil arc.ArcJourney), propriétés @task.* scopées profil"
            + " — sur une Journey, le filtrage est identique à « Task » (mêmes préfixes @task.*) :"
            + " la spécialisation identifie le type d'entité",
            List.of("arc.ArcJourney"),
            List.of("@task.", "task."),
            "#FEAT_0013", AspectCategory.SPECIALISATION, true),

    /**
     * <b>Spécialisation Technical Process</b> (FEAT_041) — profil {@code arc.ArcTechnicalProcess}
     * sur TechnologyProcess, propriété {@code @TechnicalProcess.Statut}. Lot M2 (2026-12-23) :
     * entité transférée du listener vers artec-archi ({@code org.artec.doma.arcon.entities
     * .ArcTechnicalProcess}) et <b>requalifiée en spécialisation</b> (arbitrage utilisateur :
     * ce n'est pas un aspect, c'est un type d'entité à profil principal). Son menu est le
     * sous-menu « From TechnicalProcess » du Menu Contextuel sur entité
     * ({@code ArcTechnicalProcessFromMenu}) ; le bouton de Palette Artec existant est conservé.
     * Non scopée par profil (comme ADR) : les préfixes filtrent sur toute entité qui les porte.
     * <b>Formes couvertes</b> (arbitrage utilisateur 2026-12-23, sans migration) : la forme
     * <b>réellement persistée</b> est {@code @technicalProcess.Statut} — découvert par harnais :
     * {@code getOrEnforceArobaseName} ajoute {@code @} et <b>met en minuscule la première
     * lettre après @</b> (la majuscule du scheme est normalisée) ; on couvre aussi les
     * variantes de casse legacy {@code @TechnicalProcess.} et {@code TechnicalProcess.}.</p>
     */
    TECHNICAL_PROCESS("⚙", "technicalprocess", "Technical Process",
            "Technical Process — spécialisation de TechnologyProcess (profil arc.ArcTechnicalProcess),"
            + " propriété @technicalProcess.Statut (forme persistée normalisée)",
            List.of("arc.ArcTechnicalProcess"),
            List.of("@technicalProcess.", "@TechnicalProcess.", "TechnicalProcess."),
            "#FEAT_041", AspectCategory.SPECIALISATION, false),

    /**
     * <b>Aspect Visual</b> ν (FEAT_044) — entité porteuse de properties visuelles de
     * placement {@code @visual.*} : {@code @visual.pos.*} (élasticité
     * {@code @visual.pos.elas-x}/{@code @visual.pos.elas-y}/{@code @visual.pos.elas-x_y} et position
     * privilégiée {@code @visual.pos.priv-x}/{@code @visual.pos.priv-y}) et
     * {@code @visual.elas.*} (élasticité radiale des relations). Absorbe l'ancien aspect
     * <i>Flexibable</i> ⟷ (fusionné dans Visual). Consommé par FEAT_043 Gravitic pour le
     * moteur de placement relatif à ressorts. Éligible sur tout concept (éléments ET relations).
     */
    VISUAL("ν", "visual", "Visual",
            "Placement visuel — position privilégiée + élasticité (@visual.pos.priv-x/y, @visual.pos.elas-x/y/x_y ; @visual.elas.*)",
            List.of(), // pas de profil dédié : détection par properties
            List.of("@visual."),
            "#FEAT_044");

    /** Lot 4G — feature CHAPEAU du « sélecteur d'aspects » dans Properties - Artec (label du
     *  panel). Chaque entrée porte SA PROPRE feature de référence ({@link #featureRef()})
     *  affichée dans son tooltip. */
    public static final String ASPECT_FILTER_FEATURE = "#FEAT_0016";

    /**
     * Lot M1 (2026-12-23) — catégorie d'une entrée du filtre Properties - Artec
     * (arbitrage utilisateur « Aspects vs Spécialisations ») :
     * <ul>
     *   <li>{@link #ASPECT} — vrai aspect conférable (interface {@code *Able}), menu
     *       « as @ X @ », section « Aspects » du filtre ;</li>
     *   <li>{@link #SPECIALISATION} — type d'entité à profil principal, sous-menu « From $X »
     *       du Menu Contextuel sur entité, section « Spécialisations » du filtre.</li>
     * </ul>
     */
    public enum AspectCategory {
        ASPECT,
        SPECIALISATION
    }

    private final String symbol;
    private final String aspectKey;
    private final String label;
    private final String signification;
    private final List<String> profileNames;
    private final List<String> propertyPrefixes;
    private final String featureRef;
    private final AspectCategory category;
    private final boolean profileScoped;

    ArtecAspectDefinition(String symbol, String aspectKey, String label, String signification,
            List<String> profileNames, List<String> propertyPrefixes, String featureRef) {
        this(symbol, aspectKey, label, signification, profileNames, propertyPrefixes, featureRef,
                AspectCategory.ASPECT, false);
    }

    ArtecAspectDefinition(String symbol, String aspectKey, String label, String signification,
            List<String> profileNames, List<String> propertyPrefixes, String featureRef,
            AspectCategory category, boolean profileScoped) {
        this.symbol = symbol;
        this.aspectKey = aspectKey;
        this.label = label;
        this.signification = signification;
        this.profileNames = profileNames;
        this.propertyPrefixes = propertyPrefixes;
        this.featureRef = featureRef;
        this.category = category;
        this.profileScoped = profileScoped;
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

    /** Lot M1 — @return la catégorie de l'entrée (Aspect ou Spécialisation). */
    public AspectCategory category() {
        return category;
    }

    /**
     * Lot M1 — @return true si l'entrée est une spécialisation <b>scopée par profil</b> : ses
     * préfixes de properties ne filtrent (et ne détectent l'activation) que sur les entités
     * portant l'un de ses profils (ex. Journey → {@code @task.*} sur arc.ArcJourney uniquement).
     */
    public boolean isProfileScoped() {
        return profileScoped;
    }

    /** @return la feature de référence de CETTE entrée (tooltip du toggle) — ex. {@code #FEAT_0020}
     *  pour Commandable. Source unique de traçabilité features par aspect/spécialisation. */
    public String featureRef() {
        return featureRef;
    }

    /** Label court pour un toggle : symbole + nom (ex. "✓ Task"). */
    public String toggleLabel() {
        return symbol + " " + label;
    }

    /**
     * Lot 4G — tooltip élégant du filtre : expose le concept (aspect ou spécialisation), sa
     * signification et la feature de référence PROPRE à l'entrée. Format aspect :
     * « Aspect « X » <symbole> — <signification> » puis « Filtre les properties de cet aspect —
     * <featureRef> ». Format spécialisation (lot M1) : « Spécialisation « X » … » puis
     * « Filtre les properties de cette spécialisation (scopées au profil …) — <featureRef> ».
     */
    public String tooltipText() {
        if (category == AspectCategory.SPECIALISATION) {
            return "Spécialisation « " + label + " » " + symbol + " — " + signification
                    + "\nFiltre les properties de cette spécialisation"
                    + (profileScoped && !profileNames.isEmpty()
                            ? " (scopées au profil " + profileNames.get(0) + ")" : "")
                    + " — " + featureRef;
        }
        return "Aspect « " + label + " » " + symbol + " — " + signification
                + "\nFiltre les properties de cet aspect — " + featureRef;
    }

    /**
     * @return true si la clé de property appartient à cette entrée (préfixe ou marqueur exact).
     *         Pur et headless : cœur du filtrage. Ne tient PAS compte du scoping par profil —
     *         pour le filtrage réel sur une entité, utiliser {@link #ownsPropertyOn}.
     *         <p>Revue « 3 états » (mineure) : une entrée de {@link #propertyPrefixes}
     *         <b>terminée par {@code .}</b> est un PRÉFIXE ({@code startsWith}) ; une entrée
     *         <b>sans point final</b> est un MARQUEUR EXACT ({@code equals}) — évite les faux
     *         positifs du type {@code @aspect.riskableX} matché par {@code @aspect.riskable}.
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
            } else if (org.artec.doma.base.ArcArchiProperties.keysEquivalent(propertyKey, prefix)) {
                // Lot U1 — marqueurs exacts comparés SANS tenir compte de la casse de la
                // partie attribuée (arbitrage utilisateur 2026-12-23).
                return true;
            }
        }
        return false;
    }

    /**
     * Lot M1 — la property passe-t-elle le filtre de CETTE entrée <b>sur ce concept</b> ?
     * Pour une spécialisation {@link #isProfileScoped()} (ex. Journey), les préfixes ne
     * passent que si le concept porte l'un de ses profils ; sinon (aspects, spécialisations non
     * scopées comme ADR) le résultat est celui de {@link #ownsProperty(String)}.
     */
    public boolean ownsPropertyOn(IArchimateConcept concept, String propertyKey) {
        if (!ownsProperty(propertyKey)) {
            return false;
        }
        if (!profileScoped) {
            return true;
        }
        return hasAnyProfile(concept);
    }

    /** @return true si le concept porte l'un des profils de cette entrée (détection par nom). */
    private boolean hasAnyProfile(IArchimateConcept concept) {
        if (!(concept instanceof IArchimateElement element) || element.getProfiles() == null) {
            return false;
        }
        for (IProfile profile : element.getProfiles()) {
            if (profileNames.contains(profile.getName())) {
                return true;
            }
        }
        return false;
    }

    /**
     * Détection de VUE : l'entrée est-elle active sur ce concept (profil posé ou — pour les
     * entrées non scopées — property portant un préfixe) ?
     * Lot M1 : une entrée {@link #isProfileScoped()} (ex. Journey) n'est active QUE par son
     * profil — ses préfixes de properties (ex. {@code @task.*}) ne suffisent pas, sinon toute
     * Task serait détectée « Journey active ».
     */
    public boolean isActiveOn(IArchimateConcept concept) {
        if (concept == null) {
            return false;
        }
        if (hasAnyProfile(concept)) {
            return true;
        }
        if (profileScoped) {
            return false;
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

    /** @return les entrées actives sur ce concept, dans l'ordre de déclaration de l'enum. */
    public static List<ArtecAspectDefinition> activeAspectsOn(IArchimateConcept concept) {
        List<ArtecAspectDefinition> actives = new ArrayList<>();
        for (ArtecAspectDefinition aspect : values()) {
            if (aspect.isActiveOn(concept)) {
                actives.add(aspect);
            }
        }
        return actives;
    }

    /**
     * Lot M1.1 (2026-12-23, point utilisateur 2) — <b>règle métier</b> : contrairement aux
     * aspects (cumulables sur une même entité), une entité ne peut porter qu'<b>UNE SEULE
     * spécialisation active</b> (son profil principal). C'est pourquoi la section
     * « Spécialisations » du filtre est placée systématiquement en premier.
     *
     * @return l'unique spécialisation active sur ce concept, ou null si aucune. Si plusieurs
     *         profils de spécialisation étaient posés (cas transitoire/legacy non prévu par la
     *         règle), la première dans l'ordre de déclaration est retournée — la règle métier
     *         interdit ce cas en amont.
     */
    public static ArtecAspectDefinition activeSpecialisationOn(IArchimateConcept concept) {
        for (ArtecAspectDefinition def : values()) {
            if (def.category() == AspectCategory.SPECIALISATION && def.isActiveOn(concept)) {
                return def;
            }
        }
        return null;
    }

    /** @return l'entrée correspondant à une clé stable, ou null si inconnu. */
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

    /**
     * Lot M1 — @return true si la clé correspond à une SPÉCIALISATION (catégorie
     * {@link AspectCategory#SPECIALISATION}) — ex. {@code "adr"}, {@code "journey"}. Utilisé
     * par les contributeurs de menus pour exclure les spécialisations des menus d'aspects
     * « as @ X @ » (elles sont servies par les sous-menus « From $X » du Menu Contextuel sur
     * entité). Clé inconnue → false.
     */
    public static boolean isSpecialisationKey(String aspectKey) {
        ArtecAspectDefinition def = fromKey(aspectKey);
        return def != null && def.category() == AspectCategory.SPECIALISATION;
    }

    // ===== Lot « filtre Properties 3 états » — éligibilité vs activation =====

    /** État d'une entrée pour une entité donnée (filtre Properties - Artec, 3 états visuels). */
    public enum AspectState {
        /** L'entrée ne peut PAS concerner cette entité (type non éligible) → toggle grisé. */
        INELIGIBLE,
        /** L'entrée pourrait concerner l'entité mais n'y est pas activée → toggle grisé-bleuté. */
        ELIGIBLE_INACTIVE,
        /** L'entrée est portée par l'entité (profil ou property) → checkbox active, filtrable. */
        ACTIVE
    }

    /**
     * Lot « 3 états » — @return true si cette entrée PEUT concerner ce type d'entité (éligibilité
     * métier, distincte de l'activation). Règles validées utilisateur :
     * <ul>
     *   <li>ADR (spécialisation) → Outcome / Driver ;</li>
     *   <li>Journey (spécialisation) → ImplementationEvent ;</li>
     *   <li>Technical Process (spécialisation, lot M2) → TechnologyProcess ;</li>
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
     * {@link #stateOn}) — un type non éligible mais porteur de properties de l'entrée reste
     * ACTIVE et filtrable.</p>
     */
    public boolean isEligibleOn(IArchimateConcept concept) {
        if (concept == null) {
            return false;
        }
        // Aspects « potentiellement tout concept » (éléments ET relations).
        if (this == OBS || this == PATH || this == REPRES || this == VISUAL) {
            return true;
        }
        if (!(concept instanceof IArchimateElement el)) {
            return false;
        }
        return switch (this) {
            case ADR -> el instanceof IOutcome || el instanceof IDriver;
            case JOURNEY -> el instanceof IImplementationEvent;
            case TECHNICAL_PROCESS -> el instanceof ITechnologyProcess;
            case RISK -> el instanceof IConstraint;
            case TASK -> el instanceof IImplementationEvent || el instanceof IApplicationFunction;
            case CMD -> el instanceof IBusinessProcess || el instanceof IApplicationProcess
                    || el instanceof ITechnologyProcess;
            case PROJ -> el instanceof IGrouping;
            // Revue rev-aspects4 R3 : cas EXPLICITES, SANS default — le compilateur impose
            // l'exhaustivité : une entrée ajoutée plus tard NE compilera pas silencieusement
            // comme « éligible sur tout élément ».
            case OBS, PATH, REPRES, VISUAL -> true; // déjà retournés ci-dessus (tout concept) — garde-fou
        };
    }

    /**
     * Lot « 3 états » — @return l'état de cette entrée pour l'entité : INELIGIBLE (type non
     * éligible), ELIGIBLE_INACTIVE (éligible mais non activée) ou ACTIVE (profil posé ou
     * property de l'entrée).
     * <p>Revue « 3 états » R1 : l'<b>activation réelle prime sur l'éligibilité de type</b> — une
     * entrée effectivement portée (profil ou property) reste ACTIVE et donc filtrable même sur un
     * type non éligible. Lot M1 : pour une spécialisation scopée par profil (Journey), l'activation
     * ne se détecte QUE par le profil (voir {@link #isActiveOn}).</p>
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

    // ===== Détection sur un porteur de properties QUELCONQUE (concept Archimate OU Group) =====
    // Un IDiagramModelGroup porte ses PROPRES properties (IProperties EMF) sans concept Archimate :
    // ces variantes lisent le porteur de properties directement, pour que les aspects portés par un
    // Group (ex. Visual et ses @visual.*) soient détectés ACTIVE dans Properties - Artec.
    // Additif : les méthodes IArchimateConcept existantes sont inchangées (aucun risque pour les
    // appelants menus/contributor). Pour un concept, stateOnProperties == stateOn (mêmes règles).

    /** Détection d'activation sur un porteur IProperties quelconque (concept OU Group). */
    public boolean isActiveOnProperties(IProperties holder) {
        if (holder == null) {
            return false;
        }
        if (holder instanceof IArchimateConcept concept && hasAnyProfile(concept)) {
            return true;
        }
        if (profileScoped) {
            return false;
        }
        if (holder.getProperties() != null) {
            for (IProperty property : holder.getProperties()) {
                if (ownsProperty(property.getKey())) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * État « 3 états » sur un porteur IProperties quelconque (concept OU Group).
     * <p>Pour un concept, délègue l'éligibilité à {@link #isEligibleOn(IArchimateConcept)} (règles
     * de type inchangées). Pour un non-concept (ex. {@code IDiagramModelGroup}), seuls les aspects
     * « tout support » (Observable/Pathable/Representable/Visual) sont éligibles — les aspects de
     * type métier (Risk/Task/…) restent INELIGIBLE sur un simple conteneur visuel.</p>
     */
    public AspectState stateOnProperties(IProperties holder) {
        if (holder == null) {
            return AspectState.INELIGIBLE;
        }
        if (isActiveOnProperties(holder)) {
            return AspectState.ACTIVE;
        }
        if (holder instanceof IArchimateConcept concept) {
            return isEligibleOn(concept) ? AspectState.ELIGIBLE_INACTIVE : AspectState.INELIGIBLE;
        }
        boolean toutSupport = (this == OBS || this == PATH || this == REPRES || this == VISUAL);
        return toutSupport ? AspectState.ELIGIBLE_INACTIVE : AspectState.INELIGIBLE;
    }

    /** @return les entrées actives sur un porteur IProperties quelconque (concept OU Group). */
    public static List<ArtecAspectDefinition> activeAspectsOnProperties(IProperties holder) {
        List<ArtecAspectDefinition> actives = new ArrayList<>();
        for (ArtecAspectDefinition aspect : values()) {
            if (aspect.isActiveOnProperties(holder)) {
                actives.add(aspect);
            }
        }
        return actives;
    }

    /**
     * Lot M2 (2026-12-23) — @return l'entrée <b>propriétaire</b> d'une clé de property, pour la
     * coloration de la colonne Name de Properties - Artec (distinguer les properties reconnues
     * comme appartenant à un aspect ou à une spécialisation/entité métier, des clés « hors
     * registre"). Même registre que les toggles du filtre — source unique de vérité.
     * <ol>
     *   <li>priorité aux spécialisations <b>scopées par profil</b> portées par le concept
     *       (ex. {@code @task.*} sur une Journey → {@link #JOURNEY}, pas {@link #TASK}) ;</li>
     *   <li>sinon première entrée (ordre de déclaration) dont les préfixes matchent ;</li>
     *   <li>{@code null} si aucune — clé « hors registre ».</li>
     * </ol>
     * Pur et headless : testable sans IHM.
     */
    public static ArtecAspectDefinition ownerOf(String propertyKey, IArchimateConcept concept) {
        if (propertyKey == null) {
            return null;
        }
        if (concept != null) {
            for (ArtecAspectDefinition def : values()) {
                if (def.category == AspectCategory.SPECIALISATION && def.profileScoped
                        && def.ownsPropertyOn(concept, propertyKey)) {
                    return def;
                }
            }
        }
        for (ArtecAspectDefinition def : values()) {
            if (def.ownsProperty(propertyKey)) {
                return def;
            }
        }
        // 3) Lot U1 — clé référée EN VALEUR par des properties d'aspects sur ce concept
        // (mécanisme « @uri » : une valeur égale à « @uri » référence la property « @uri »,
        // ex. « @obs.uri » = « @uri » par défaut) : l aspect exploitant devient propriétaire
        // (premier dans l'ordre de déclaration si plusieurs l exploittent).
        if (concept != null) {
            java.util.List<ArtecAspectDefinition> exploitants = aspectsExploitingInValue(concept, propertyKey);
            if (!exploitants.isEmpty()) {
                return exploitants.get(0);
            }
        }
        return null;
    }

    /**
     * Lot U1 (2026-12-23, arbitrage utilisateur « C1 dynamique ») — @return les aspects /
     * spécialisations qui <b>exploitent</b> la clé {@code key} en la <b>référençant en
     * valeur</b> sur ce concept : il existe une property du concept appartenant à l'entrée
     * (préfixes) dont la <b>valeur</b> référence {@code key} (comparaison tolérante
     * {@link org.artec.doma.base.ArcArchiProperties#keysEquivalent}).
     * Cas directeur : « @uri » (property {@code ArcFileArterfact.PROPERTY_URI}) référencé par
     * la valeur de « @obs.uri » → {@link #OBS} l exploite ; « @uri » est alors présenté
     * (filtre + coloration) dans tous les aspects qui le référencent.
     * Pur et headless.
     */
    public static java.util.List<ArtecAspectDefinition> aspectsExploitingInValue(IArchimateConcept concept, String key) {
        java.util.List<ArtecAspectDefinition> result = new ArrayList<>();
        if (concept == null || key == null || !(concept instanceof com.archimatetool.model.IProperties props)) {
            return result;
        }
        for (ArtecAspectDefinition def : values()) {
            for (com.archimatetool.model.IProperty p : props.getProperties()) {
                if (def.ownsPropertyOn(concept, p.getKey()) && p.getValue() != null
                        && org.artec.doma.base.ArcArchiProperties.keysEquivalent(p.getValue().trim(), key)) {
                    result.add(def);
                    break;
                }
            }
        }
        return result;
    }
}
