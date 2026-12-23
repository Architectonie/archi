package org.artec.activators;

import java.util.Collection;
import java.util.List;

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
 * <p>Le menu est produit si au moins un aspect actif déclare des
 * attribute-properties default-valued et si un Control d'édition est associé à
 * cet aspect, y compris pour un legacy porté par ses propriétés sans profil.
 * Les aspects sans mappings de défauts ne reçoivent pas de sous-menu inopérant.
 *
 * <p>Arborescence produite sous {@code Local Aspects} :
 * <pre>
 * Local Aspects
 * ├── ..default-valued properties..        ← en entête, aspects actifs uniquement
 * │   ├── Clean default-valued properties
 * │   └── Complete with default properties
 * ├── as @ X @  (par aspect actif avec defaults, ex. "as @ Risk @" — lot M1 : les
 * │              spécialisations comme l'ADR n'apparaissent PLUS ici, elles sont servies
 * │              par leur sous-menu « From $X » du Menu Contextuel sur entité)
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

	@FunctionalInterface
	private interface PropertyEdition {
		int run();
	}

	/**
	 * Remplit (id-stable, sans doublon) le sous-menu Clean/Complete d'un aspect.
	 *
	 * @param parent le menu "as @ X @" de l'aspect, ou un parent pour un appel legacy
	 * @param menuId l'id stable du sous-menu à créer/trouver
	 * @param element l'élément Archi sélectionné
	 * @param aspectPrefix le préfixe ciblé ; null conserve l'opération legacy sur
	 *        tous les mappings, mais n'est plus utilisé par le menu parent générique
	 */
	public static void fillDefaultValuedPropertiesMenu(IMenuManager parent, String menuId,
			IArchimateElement element, String aspectPrefix) {
		if (aspectPrefix != null
				&& !ArcGenericArchifieds.hasDefaultValuedProperties(element, aspectPrefix)) {
			return; // aucun sous-menu visible dont les actions retourneraient -1
		}
		String scope = aspectPrefix == null ? "all" : aspectPrefix;
		fillDefaultValuedActions(parent, menuId, scope, element,
				() -> ArcGenericArchifieds.cleanDefaultValuedProperties(element, aspectPrefix),
				() -> ArcGenericArchifieds.completeWithDefaultProperties(element, aspectPrefix));
	}

	/**
	 * Remplit le sous-menu agrégé du parent pour une liste figée d'aspects actifs.
	 * Les actions itèrent sur chaque préfixe au lieu d'appeler l'opération legacy
	 * {@code null} sur tous les mappings, ce qui exclut les aspects inactifs et
	 * les clés d'identité {@code @natural.*}.
	 */
	public static void fillAggregatedDefaultValuedPropertiesMenu(IMenuManager parent, String menuId,
			IArchimateElement element, Collection<String> aspectPrefixes) {
		List<String> scopes = aspectPrefixes == null ? List.of() : List.copyOf(aspectPrefixes);
		fillDefaultValuedActions(parent, menuId, "all", element,
				() -> ArcGenericArchifieds.cleanDefaultValuedPropertiesForAspects(element, scopes),
				() -> ArcGenericArchifieds.completeWithDefaultPropertiesForAspects(element, scopes));
	}

	private static void fillDefaultValuedActions(IMenuManager parent, String menuId, String scope,
			IArchimateElement element, PropertyEdition cleanEdition, PropertyEdition completeEdition) {
		MenuManager propsMenu = ArcAspectMenus.ensureDefaultValuedPropertiesMenu(parent, menuId);
		if (!hasItemWithId(propsMenu, "action.clean." + scope)) {
			Action clean = new Action(LABEL_CLEAN) {
				@Override
				public void run() {
					int removed = cleanEdition.run();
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
					int added = completeEdition.run();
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
	 * Remplit le sous-menu "Local Aspects" pour les aspects actifs avec defaults.
	 *
	 * @param localAspectsMenu le menu "Local Aspects" parent
	 * @param selectedConcept le concept sélectionné (élément Archi)
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept) {
		if (!(selectedConcept instanceof IArchimateElement element)) {
			return;
		}

		// Lot M1 (2026-12-23, revue réserve « double emploi ») : les SPÉCIALISATIONS (ex. "adr")
		// sont exclues DÈS LA SOURCE — ni menu par aspect « as @ X @ », ni scope dans le menu
		// agrégé d'entête : elles sont servies exclusivement par leur sous-menu « From $X » du
		// Menu Contextuel sur entité (ArcAdrFromMenu), cohérent avec l'arbitrage utilisateur
		// « un ADR n'est pas un aspect ».
		List<String> aspects = ArcGenericArchifieds.activeAspectPrefixes(element).stream()
				.filter(aspect -> ArcGenericArchifieds.hasDefaultValuedProperties(element, aspect))
				.filter(aspect -> !org.architectonie.archi.views.ArtecAspectDefinition.isSpecialisationKey(aspect))
				.toList();
		if (aspects.isEmpty()) {
			return;
		}

		// En entête : Clean/Complete agrégés sur les aspects actifs uniquement.
		fillAggregatedDefaultValuedPropertiesMenu(localAspectsMenu,
				ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID, element, aspects);

		// Par aspect actif avec defaults : sous-menu scopé dans le menu partagé "as @ X @".
		for (String aspect : aspects) {
			MenuManager aspectMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, aspect);
			fillDefaultValuedPropertiesMenu(aspectMenu,
					ArcAspectMenus.defaultValuedPropertiesMenuId(aspect), element, aspect);
		}
	}
}
