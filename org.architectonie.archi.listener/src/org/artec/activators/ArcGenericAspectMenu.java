package org.artec.activators;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;

import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.base.ArcLightArcOnGenericArchified;

/**
 * Sous-menu contextuel des aspects portés par une entité « Controlled Archi Concept »
 * (instance de {@link ArcLightArcOnGenericArchified}), sous
 * {@code (@@) Vince Extension > Local > Local Aspects}.
 *
 * <p>Éligible uniquement si le concept sélectionné est adapté
 * ({@link ArcGenericArchifieds#isAdapted(IArchimateElement)}) : le menu n'apparaît
 * donc que pour les entités gérées par un Control générique.
 *
 * <p>Arborescence produite sous {@code Local Aspects} :
 * <pre>
 * Local Aspects
 * ├── ..default-valued properties..        ← en entête, général (tous les aspects)
 * │   ├── Clean default-valued properties
 * │   └── Complete with default properties
 * ├── @ X @  (par aspect actif, ex. "@ Risk @", "@ ADR @", label {@link ArcAspectMenus})
 * │   └── ..default-valued properties..    ← scopé à l'aspect
 * │       ├── Clean default-valued properties
 * │       └── Complete with default properties
 * └── …
 * </pre>
 * Les libellés sont ceux de la façade {@link ArcGenericArchifieds}
 * ({@code DEFAULT_VALUED_PROPERTIES_SUBMENU}, {@code CLEAN_DEFAULT_VALUED_ACTION},
 * {@code COMPLETE_DEFAULT_VALUED_ACTION}).
 */
public class ArcGenericAspectMenu {

	public static final String MENU_ID = "cmd.aspects.local.generic.menu";

	/** @return l'id du sous-menu partagé d'un aspect (délègue au registre {@link ArcAspectMenus}). */
	public static String aspectMenuId(String aspectPrefix) {
		return ArcAspectMenus.aspectMenuId(aspectPrefix);
	}
	public static final String LABEL_CLEAN = ArcGenericArchifieds.CLEAN_DEFAULT_VALUED_ACTION;
	public static final String LABEL_COMPLETE = ArcGenericArchifieds.COMPLETE_DEFAULT_VALUED_ACTION;

	private ArcGenericAspectMenu() {
	}

	/**
	 * Remplit (id-stable, sans doublon) un sous-menu « ..default-valued properties.. »
	 * avec les deux actions clean/complete :
	 * <ul>
	 *   <li>{@code aspectPrefix = null} → variante générale (tous les aspects), placée
	 *       en entête de "Local Aspects" avec l'id {@link ArcAspectMenus#DEFAULT_VALUED_PROPERTIES_MENU_ID} ;</li>
	 *   <li>{@code aspectPrefix = "adr"} → variante scopée, placée dans le menu d'actions
	 *       de l'aspect avec l'id {@link ArcAspectMenus#defaultValuedPropertiesMenuId(String)}.</li>
	 * </ul>
	 *
	 * @param parent le menu parent (Local Aspects, ou le menu "@ X @" de l'aspect)
	 * @param menuId l'id stable du sous-menu à créer/trouver
	 * @param element l'élément Archi sélectionné
	 * @param aspectPrefix le préfixe d'aspect ciblé, ou null pour tous les aspects
	 */
	public static void fillDefaultValuedPropertiesMenu(IMenuManager parent, String menuId,
			IArchimateElement element, String aspectPrefix) {
		MenuManager propsMenu = ArcAspectMenus.ensureDefaultValuedPropertiesMenu(parent, menuId);
		String scope = aspectPrefix == null ? "all" : aspectPrefix;
		if (!hasItemWithId(propsMenu, "action.clean." + scope)) {
			Action clean = new Action(LABEL_CLEAN) {
				@Override
				public void run() {
					int removed = ArcGenericArchifieds.cleanDefaultValuedProperties(element, aspectPrefix);
					System.out.println("[GenericAspects] clean " + scope + " sur " + element.getName()
							+ " : " + removed + " propriété(s) supprimée(s)");
				}
			};
			clean.setId("action.clean." + scope);
			propsMenu.add(clean);
		}
		if (!hasItemWithId(propsMenu, "action.complete." + scope)) {
			Action complete = new Action(LABEL_COMPLETE) {
				@Override
				public void run() {
					int added = ArcGenericArchifieds.completeWithDefaultProperties(element, aspectPrefix);
					System.out.println("[GenericAspects] complete " + scope + " sur " + element.getName()
							+ " : " + added + " propriété(s) ajoutée(s)");
				}
			};
			complete.setId("action.complete." + scope);
			propsMenu.add(complete);
		}
	}

	/** @return true si le menu contient déjà un item portant cet id (évite les doublons). */
	private static boolean hasItemWithId(IMenuManager menu, String id) {
		for (org.eclipse.jface.action.IContributionItem item : menu.getItems()) {
			if (id.equals(item.getId())) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Remplit le sous-menu "Local Aspects" pour le concept sélectionné, si adapté.
	 *
	 * @param localAspectsMenu le menu "Local Aspects" parent
	 * @param selectedConcept le concept sélectionné (élément Archi)
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept) {
		if (!(selectedConcept instanceof IArchimateElement element)
				|| !ArcGenericArchifieds.isAdapted(element)) {
			return; // menu actif uniquement pour les entités ArcLightArcOnGenericArchified
		}

		// En entête de "Local Aspects" : sous-menu général « ..default-valued properties.. »
		// (clean/complete sur tous les aspects de l'entité).
		fillDefaultValuedPropertiesMenu(localAspectsMenu,
				ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID, element, null);

		// Par aspect actif : sous-menu « ..default-valued properties.. » scopé, dans le
		// menu d'actions partagé "@ X @" (créé/trouvé via le registre).
		for (String aspect : ArcGenericArchifieds.activeAspectPrefixes(element)) {
			MenuManager aspectMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, aspect);
			fillDefaultValuedPropertiesMenu(aspectMenu,
					ArcAspectMenus.defaultValuedPropertiesMenuId(aspect), element, aspect);
		}
	}
}
