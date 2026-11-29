package org.artec.activators;

import java.util.HashMap;
import java.util.Map;

import org.eclipse.jface.action.IContributionItem;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.base.riskable.abs.IArcRiskable;

/**
 * Registre partagé des sous-menus d'aspect de "Local Aspects" :
 * systématise la fusion des menus d'un même aspect sous UNE entrée.
 *
 * <p>Deux menus distincts par aspect, avec des ids et des labels distincts :
 * <ul>
 *   <li><b>Menu d'actions d'aspect</b> ({@link #ensureAspectMenu}), id
 *       {@code aspect.menu.<clé>}, label {@code @ X @} porté par l'interface de
 *       l'aspect (ex. {@code IArcRiskable.ASPECT_MENU_LABEL = "@ Risk @"},
 *       {@code IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE = "@ Observable @"})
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

	static {
		// Libellés portés par les interfaces d'aspect (unification "@ X @" pour les menus d'actions).
		registerAspectActionLabel("risk", IArcRiskable.ASPECT_MENU_LABEL);      // "@ Risk @"
		registerAspectActionLabel("obs", IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE); // "@ Observable @"
		registerAspectActionLabel("adr", org.artec.doma.arcon.aspects.base.adr.base.ArcAdrAspect.ASPECT_MENU_LABEL); // "@ ADR @"
	}

	private ArcAspectMenus() {
	}

	/** @return l'id stable du sous-menu d'actions d'un aspect (ex. "aspect.menu.risk"). */
	public static String aspectMenuId(String aspectKey) {
		return MENU_ID_PREFIX + aspectKey;
	}

	/** @return l'id stable du sous-menu activateur d'un aspect (ex. "aspect.activator.obs"). */
	public static String aspectActivatorMenuId(String aspectKey) {
		return ACTIVATOR_MENU_ID_PREFIX + aspectKey;
	}

	/** Enregistre le label du menu d'actions d'un aspect (ex. "obs" -> "@ Observable @"). */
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
	 * {@code IArcResourceSimplObservable.ASPECT_SIMPLE_OBSERVABLE = "@ Observable @"}).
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
