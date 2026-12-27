package org.artec.activators;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.base.riskable.abs.IArcRiskable;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;

/**
 * Registre partagé des sous-menus d'aspect de "Local Aspects" :
 * systématise la fusion des menus d'un même aspect sous UNE entrée.
 *
 * <p>Deux menus distincts par aspect, avec des ids et des labels distincts :
 * <ul>
 *   <li><b>Menu d'actions d'aspect</b> ({@link #ensureAspectMenu}), id
 *       {@code aspect.menu.<clé>}, label {@code as @ X @} porté par l'interface de
 *       l'aspect (ex. {@code IArcRiskable.ASPECT_MENU_LABEL = "as @ Risk @"},
 *       {@code IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE = "as @ Observable @"})
 *       — affiché quand l'aspect est actif, reçoit clean/complete et les actions
 *       de l'aspect ;</li>
 *   <li><b>Menu activateur d'aspect</b> ({@link #ensureAspectActivatorMenu}), id
 *       {@code aspect.activator.<clé>}, label {@code as X ...} (ex. "as Riskable ...",
 *       "as Observable ...") — reçoit l'action qui confère l'aspect.</li>
 * </ul>
 *
 * <p>Usage : chaque contributeur d'aspect (ex. {@link ArcRiskAspectMenu},
 * {@link ArcGenericAspectMenu}, menus observable) obtient le sous-menu partagé via
 * {@link #ensureAspectMenu(IMenuManager, String)} et y ajoute ses actions —
 * plus de menu dupliqué par aspect.
 */
public final class ArcAspectMenus {

	public static final String MENU_ID_PREFIX = "aspect.menu.";
	public static final String ACTIVATOR_MENU_ID_PREFIX = "aspect.activator.";
	/** Id du sous-menu général « ..default-valued properties.. » en entête de "Local Aspects". */
	public static final String DEFAULT_VALUED_PROPERTIES_MENU_ID = "aspects.local.default-valued-properties";

	/** @return l'id stable du sous-menu « ..default-valued properties.. » d'un aspect (ex. "aspect.menu.adr.default-valued-properties"). */
	public static String defaultValuedPropertiesMenuId(String aspectKey) {
		return aspectMenuId(aspectKey) + ".default-valued-properties";
	}

	/** Labels des menus d'actions, enregistrés par clé d'aspect (marqueur de properties). */
	private static final Map<String, String> ACTION_LABELS = new HashMap<>();

	/** Priorités futures des aspects : valeur plus petite = menu plus à gauche. Défaut 0 pour tous. */
	private static final Map<String, Integer> ASPECT_PRIORITIES = new HashMap<>();

	static {
		// Libellés portés par les interfaces d'aspect (unification "as @ X @" pour les menus d'actions).
		registerAspectActionLabel("risk", IArcRiskable.ASPECT_MENU_LABEL);      // "as @ Risk @"
		registerAspectActionLabel("obs", IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE); // "as @ Observable @"
		registerAspectActionLabel(IArcTaskAble.ASPECT_KEY, IArcTaskAble.ASPECT_MENU_LABEL); // "as @ Task @"
		// Lot M1 (2026-12-23) : l'entrée "adr" est RETIRÉE du registre — l'ADR n'est plus un
		// aspect mais une SPÉCIALISATION, servie par le sous-menu « From ADR » du Menu Contextuel
		// sur entité (ArcAdrFromMenu / ArcFromProfileMenus), plus par un « as @ ADR @ » ici.
	}

	private ArcAspectMenus() {
	}

	/**
	 * Lot « labels menus d'aspects » (2026-12-22) — <b>pattern canonique</b> de label d'un
	 * sous-menu d'aspect (harmonisation validée utilisateur) : <b>activateur</b>
	 * {@code as X ...} quand l'aspect n'est PAS conféré sur l'entité, <b>menu d'actions</b>
	 * {@code as @ X @} quand il l'est. Centralisé ici pour que tous les contributeurs
	 * (y compris les aspects legacy Commandable/Pathable/Representable/SelfView dont les
	 * {@code ASPECT_NAME} portaient historiquement des marqueurs « § ») partagent la même
	 * convention d'affichage.
	 *
	 * @param aspectName nom simple de l'aspect (ex. "Commandable", SANS marqueurs « § »)
	 * @param aspectActive true si l'aspect est conféré sur l'entité courante
	 * @return le label du sous-menu, ex. {@code "as Commandable ..."} ou {@code "as @ Commandable @"}
	 */
	public static String menuLabel(String aspectName, boolean aspectActive) {
		return aspectActive ? "as @ " + aspectName + " @" : "as " + aspectName + " ...";
	}

	/** @return l'id stable du sous-menu d'actions d'un aspect (ex. "aspect.menu.risk"). */
	public static String aspectMenuId(String aspectKey) {
		return MENU_ID_PREFIX + aspectKey;
	}

	/** @return l'id stable du sous-menu activateur d'un aspect (ex. "aspect.activator.obs"). */
	public static String aspectActivatorMenuId(String aspectKey) {
		return ACTIVATOR_MENU_ID_PREFIX + aspectKey;
	}

	/** Enregistre le label du menu d'actions d'un aspect (ex. "obs" -> "as @ Observable @"). */
	public static void registerAspectActionLabel(String aspectKey, String label) {
		ACTION_LABELS.put(aspectKey, label);
	}

	/** @return le label du menu d'actions d'un aspect : enregistré, sinon dérivé {@code as @ X @}. */
	public static String aspectActionLabel(String aspectKey) {
		return ACTION_LABELS.getOrDefault(aspectKey, aspectMenuLabel(aspectKey));
	}

	/** @return le label conventionnel dérivé d'un aspect (ex. "as @ Risk @"). */
	public static String aspectMenuLabel(String aspectKey) {
		if (aspectKey == null || aspectKey.isEmpty()) {
			return "as @ ? @";
		}
		return "as @ " + Character.toUpperCase(aspectKey.charAt(0)) + aspectKey.substring(1) + " @";
	}

	/** @return le label du menu activateur d'un aspect (ex. "as Observable ..."). */
	public static String aspectActivatorLabel(String aspectName) {
		return "as " + aspectName + " ...";
	}

	/**
	 * Retourne le sous-menu d'actions partagé d'un aspect dans le menu parent, en le
	 * créant si absent (label {@link #aspectActionLabel(String)}, id {@link #aspectMenuId(String)}).
	 */
	public static MenuManager ensureAspectMenu(IMenuManager parent, String aspectKey) {
		return ensureAspectMenu(parent, aspectKey, aspectActionLabel(aspectKey));
	}

	/**
	 * Retourne le sous-menu activateur d'un aspect dans le menu parent, en le créant
	 * si absent (label {@code as <aspectName> ...}, id {@link #aspectActivatorMenuId(String)}).
	 */
	public static MenuManager ensureAspectActivatorMenu(IMenuManager parent, String aspectKey, String aspectName) {
		IMenuManager existing = findSubMenuById(parent, aspectActivatorMenuId(aspectKey));
		if (existing instanceof MenuManager mm) {
			return mm;
		}
		MenuManager created = new MenuManager(aspectActivatorLabel(aspectName), aspectActivatorMenuId(aspectKey));
		parent.add(created);
		return created;
	}

	/**
	 * Variante avec libellé porté par l'interface de l'aspect (ex.
	 * {@code IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE = "as @ Observable @"}).
	 * Si le sous-menu existe déjà, il est retourné tel quel (id stable = clé d'aspect).
	 */
	public static MenuManager ensureAspectMenu(IMenuManager parent, String aspectKey, String aspectLabel) {
		IMenuManager existing = findSubMenuById(parent, aspectMenuId(aspectKey));
		if (existing instanceof MenuManager mm) {
			return mm;
		}
		MenuManager created = new MenuManager(aspectLabel, aspectMenuId(aspectKey));
		parent.add(created);
		return created;
	}

	/**
	 * Retourne le sous-menu « ..default-valued properties.. » dans le menu parent, en le
	 * créant si absent (label {@code ArcGenericArchifieds.DEFAULT_VALUED_PROPERTIES_SUBMENU},
	 * id fourni — stable, ex. {@link #DEFAULT_VALUED_PROPERTIES_MENU_ID} pour la variante
	 * générale en entête de "Local Aspects", {@link #defaultValuedPropertiesMenuId(String)}
	 * pour la variante scopée d'un aspect).
	 */
	public static MenuManager ensureDefaultValuedPropertiesMenu(IMenuManager parent, String menuId) {
		IMenuManager existing = findSubMenuById(parent, menuId);
		if (existing instanceof MenuManager mm) {
			return mm;
		}
		MenuManager created = new MenuManager(
				org.artec.doma.arcon.ArcGenericArchifieds.DEFAULT_VALUED_PROPERTIES_SUBMENU, menuId);
		parent.add(created);
		return created;
	}

	/**
	 * Réserve une priorité à un aspect pour les tris futurs. Tous les aspects ont
	 * actuellement la priorité 0 : le tri est donc alphabétique. Une valeur plus
	 * petite place l'aspect plus à gauche, à nom d'aspect égal.
	 *
	 * @param aspectKey clé stable de l'aspect, ou nom legacy normalisable (ex. "task")
	 * @param priority priorité numérique, sans borne imposée
	 */
	public static void registerAspectPriority(String aspectKey, int priority) {
		if (aspectKey == null || aspectKey.isBlank()) {
			throw new IllegalArgumentException("La clé d'aspect ne peut pas être vide");
		}
		ASPECT_PRIORITIES.put(normalizedAspectName(aspectKey), priority);
	}

	/**
	 * Trie les sous-menus d'un parent « Local Aspects » ou « Global Aspects ».
	 * <ul>
	 *   <li>priorité croissante (0 pour tous actuellement), puis nom d'aspect
	 *       normalisé alphabétiquement, puis libellé et id pour un ordre déterministe ;</li>
	 *   <li>les menus standards et legacy sont triés dans leurs emplacements existants ;</li>
	 *   <li>{@code ..default-valued properties..} puis {@code o Refatoe o} sont <b>épinglés
	 *       en tête</b>, dans cet ordre, avant les menus d'aspects triés (arbitrage
	 *       utilisateur) ; les actions et autres contributions non-menu conservent leur
	 *       emplacement relatif.</li>
	 * </ul>
	 * L'appel est idempotent : aucun item n'est reconstruit si l'ordre est déjà correct.
	 */
	public static void sortAspectMenus(IMenuManager parent) {
		if (parent == null) {
			return;
		}
		IContributionItem[] items = parent.getItems();

		// 1) Isoler les deux menus d'entête « épinglés » : ..default-valued properties..
		//    puis o-o Refactor — ils doivent TOUJOURS ouvrir "Local Aspects", dans cet
		//    ordre, avant les menus d'aspects triés (arbitrage utilisateur), quel que soit
		//    le nombre de menus triables et l'ordre de remplissage des contributeurs.
		IContributionItem defaultValued = null;
		IContributionItem refactor = null;
		List<IContributionItem> rest = new ArrayList<>();
		for (IContributionItem item : items) {
			String id = item.getId();
			if (DEFAULT_VALUED_PROPERTIES_MENU_ID.equals(id)) {
				defaultValued = item;
			} else if (ArcRefactorMenu.REFACTOR_MENU_ID.equals(id)) {
				refactor = item;
			} else {
				rest.add(item);
			}
		}

		// 2) Trier les sous-menus d'aspect triables parmi « rest » (les contributions non
		//    triables — actions, séparateurs, menus non-aspect — conservent leur emplacement).
		List<MenuManager> sortedMenus = new ArrayList<>();
		for (IContributionItem item : rest) {
			if (isSortableAspectMenu(item)) {
				sortedMenus.add((MenuManager) item);
			}
		}
		Comparator<MenuManager> order = Comparator
				.comparingInt(ArcAspectMenus::aspectPriority)
				.thenComparing(menu -> normalizedAspectName(menu.getMenuText()))
				.thenComparing(MenuManager::getMenuText,
						Comparator.nullsFirst(Comparator.naturalOrder()))
				.thenComparing(MenuManager::getId,
						Comparator.nullsFirst(Comparator.naturalOrder()));
		sortedMenus.sort(order);

		// 3) Ordre cible : default-valued, Refactor, puis « rest » (menus d'aspects triés).
		List<IContributionItem> target = new ArrayList<>();
		if (defaultValued != null) {
			target.add(defaultValued);
		}
		if (refactor != null) {
			target.add(refactor);
		}
		int sortedIndex = 0;
		for (IContributionItem item : rest) {
			target.add(isSortableAspectMenu(item) ? sortedMenus.get(sortedIndex++) : item);
		}

		// 4) Idempotence : ne rien reconstruire si l'ordre est déjà correct.
		boolean changed = target.size() != items.length;
		if (!changed) {
			for (int i = 0; i < items.length; i++) {
				if (target.get(i) != items[i]) {
					changed = true;
					break;
				}
			}
		}
		if (!changed) {
			return;
		}

		parent.removeAll();
		for (IContributionItem item : target) {
			parent.add(item);
		}
	}

	/** Dans un parent d'aspects, tout sous-menu non structurel est triable. */
	private static boolean isSortableAspectMenu(IContributionItem item) {
		if (!(item instanceof MenuManager menu)) {
			return false;
		}
		String id = menu.getId();
		return !DEFAULT_VALUED_PROPERTIES_MENU_ID.equals(id)
				&& !ArcRefactorMenu.REFACTOR_MENU_ID.equals(id);
	}

	private static int aspectPriority(MenuManager menu) {
		return ASPECT_PRIORITIES.getOrDefault(aspectKeyOf(menu), 0);
	}

	private static String aspectKeyOf(MenuManager menu) {
		String id = menu.getId();
		if (id != null) {
			if (id.startsWith(MENU_ID_PREFIX)) {
				return normalizedAspectName(id.substring(MENU_ID_PREFIX.length()));
			}
			if (id.startsWith(ACTIVATOR_MENU_ID_PREFIX)) {
				return normalizedAspectName(id.substring(ACTIVATOR_MENU_ID_PREFIX.length()));
			}
		}
		return normalizedAspectName(menu.getMenuText());
	}

	/** Clé alphabétique : casse/accents/pictogrammes ignorés, préfixe « as » retiré. */
	static String normalizedAspectName(String label) {
		if (label == null) {
			return "";
		}
		String normalized = Normalizer.normalize(label, Normalizer.Form.NFD)
				.replaceAll("\\p{M}+", "")
				.toLowerCase(Locale.ROOT)
				.replaceAll("[^\\p{L}\\p{N}]+", " ")
				.trim()
				.replaceAll("\\s+", " ");
		return normalized.startsWith("as ") ? normalized.substring(3) : normalized;
	}

	/** Recherche un sous-menu par id dans un menu parent (IMenuManager n'expose pas findMenuUsingId). */
	public static IMenuManager findSubMenuById(IMenuManager parent, String id) {
		for (IContributionItem item : parent.getItems()) {
			if (id.equals(item.getId()) && item instanceof IMenuManager menu) {
				return menu;
			}
		}
		return null;
	}
}
