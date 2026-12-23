package org.artec.activators;

import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

/**
 * Lot M1 (2026-12-23) — mécanisme des sous-menus « <b>From $X</b> » du
 * {@link IArcExtension#MENU_CONTEXTUEL_SUR_ENTITE} (menu racine « (@@) Vince Extension »).
 *
 * <p>Ces sous-menus dérivent de la <b>spécialisation</b> de l'entité (son profil principal),
 * PAS d'un aspect conféré : ils sont accrochés <b>directement au menu racine</b>, pas dans
 * « Local Aspects », et ne portent pas le pattern aspectuel « as @ X @ ». $X est le
 * <b>stéréotype</b> du profil principal, sans le préfixe {@code arc.Arc} :
 * {@code arc.ArcJourney} → « From Journey », {@code arc.ArcADR} → « From ADR »
 * (arbitrage utilisateur 2026-12-23 : Journey et ADR sont des types d'entité profilés,
 * pas des aspects — il n'existe pas de « JourneyAble »).</p>
 *
 * <p>Parties pures ({@link #stereotypeOf}, {@link #fromLabel}, {@link #fromMenuId}) testables
 * headless ; {@link #ensureFromMenu} suit le pattern id-stable du registre {@link ArcAspectMenus}.</p>
 */
public final class ArcFromProfileMenus {

	/** Préfixe d'id des sous-menus « From $X » (ex. {@code from.profile.arc.ArcJourney}). */
	public static final String MENU_ID_PREFIX = "from.profile.";
	/** Préfixe des profils Artec dont on dérive le stéréotype. */
	public static final String ARC_PROFILE_PREFIX = "arc.Arc";

	private ArcFromProfileMenus() {
	}

	/**
	 * @return le stéréotype dérivé d'un nom de profil : {@code "arc.ArcJourney"} → {@code "Journey"}.
	 *         Le préfixe {@code arc.Arc} (ou {@code arc.} à défaut) est retiré ; null/blank → {@code "?"}.
	 */
	public static String stereotypeOf(String profileName) {
		if (profileName == null || profileName.isBlank()) {
			return "?";
		}
		String name = profileName;
		if (name.startsWith(ARC_PROFILE_PREFIX)) {
			name = name.substring(ARC_PROFILE_PREFIX.length());
		} else if (name.startsWith("arc.")) {
			name = name.substring("arc.".length());
		}
		return name.isBlank() ? "?" : name;
	}

	/** @return le label du sous-menu : {@code "From $X"} (ex. {@code "From Journey"}). */
	public static String fromLabel(String profileName) {
		return "From " + stereotypeOf(profileName);
	}

	/** @return l'id stable du sous-menu (ex. {@code "from.profile.arc.ArcJourney"}). */
	public static String fromMenuId(String profileName) {
		return MENU_ID_PREFIX + (profileName == null ? "?" : profileName);
	}

	/**
	 * Retourne le sous-menu « From $X » dans le menu racine, en le créant si absent
	 * (id stable = pas de doublon si plusieurs contributeurs le remplissent).
	 */
	public static MenuManager ensureFromMenu(IMenuManager rootMenu, String profileName) {
		IMenuManager existing = ArcAspectMenus.findSubMenuById(rootMenu, fromMenuId(profileName));
		if (existing instanceof MenuManager mm) {
			return mm;
		}
		MenuManager created = new MenuManager(fromLabel(profileName), fromMenuId(profileName));
		rootMenu.add(created);
		return created;
	}
}
