package org.artec.activators;

import org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble;
import org.artec.doma.arcon.aspects.base.featureable.abs.IArcFeatureAble;
import org.artec.doma.arcon.aspects.base.pathable.IArcPathAble;
import org.artec.doma.arcon.aspects.base.projectionable.abs.IArcProjectionAble;
import org.artec.doma.arcon.aspects.representable.IArcRepresentAble;
import org.artec.doma.arcon.aspects.self.viewable.IArcSelfViewAble;

/**
 * Lot « labels menus d'aspects » (2026-12-22) — verrouille le <b>pattern canonique</b> de labels
 * des sous-menus d'aspects (harmonisation validée utilisateur) : <b>activateur</b>
 * {@code as X ...} quand l'aspect n'est pas conféré, <b>menu d'actions</b> {@code as @ X @}
 * quand il l'est.
 *
 * <p>Concerne les aspects « legacy » dont les {@code ASPECT_NAME} portaient historiquement des
 * marqueurs « § »/« & » (affichage « as § Commandable § ... », non conforme) : Commandable,
 * Pathable, Representable, Self.View, Projectionable, Feature — plus le label de l'item
 * « as Model » d'{@link ArcModelPopupMenuContributor} (constante {@code AS_MODEL_LABEL}, revue
 * rev-menu-labels2 n°1). Vérifie l'utilitaire centralisée {@link ArcAspectMenus#menuLabel},
 * les constantes assainies, et les labels réellement dérivés par les contributeurs.</p>
 */
public final class ArcAspectMenuLabelsCharacterization {

	private static int checks;

	private ArcAspectMenuLabelsCharacterization() {
	}

	public static void main(String[] args) {
		// _____ Pattern canonique de l'utilitaire centralisée _____
		checkEquals("as Commandable ...", ArcAspectMenus.menuLabel("Commandable", false), "activateur Commandable");
		checkEquals("as @ Commandable @", ArcAspectMenus.menuLabel("Commandable", true), "menu actif Commandable");
		checkEquals("as Pathable ...", ArcAspectMenus.menuLabel("Pathable", false), "activateur Pathable");
		checkEquals("as @ Pathable @", ArcAspectMenus.menuLabel("Pathable", true), "menu actif Pathable");
		checkEquals("as Representable ...", ArcAspectMenus.menuLabel("Representable", false), "activateur Representable");
		checkEquals("as @ Representable @", ArcAspectMenus.menuLabel("Representable", true), "menu actif Representable");
		checkEquals("as Self.View ...", ArcAspectMenus.menuLabel("Self.View", false), "activateur Self.View");
		checkEquals("as @ Self.View @", ArcAspectMenus.menuLabel("Self.View", true), "menu actif Self.View");

		// _____ Constantes ASPECT_NAME assainies (plus de marqueurs « § ») _____
		checkEquals("Commandable", IArcCommandAble.ASPECT_NAME, "ASPECT_NAME Commandable");
		checkEquals("Pathable", IArcPathAble.ASPECT_NAME, "ASPECT_NAME Pathable");
		checkEquals("Representable", IArcRepresentAble.ASPECT_NAME, "ASPECT_NAME Representable");
		checkEquals("Self.View", IArcSelfViewAble.ASPECT_NAME, "ASPECT_NAME Self.View");
		check(!IArcCommandAble.ASPECT_NAME.contains("§"), "Commandable sans §");
		check(!IArcPathAble.ASPECT_NAME.contains("§"), "Pathable sans §");
		check(!IArcRepresentAble.ASPECT_NAME.contains("§"), "Representable sans §");
		check(!IArcSelfViewAble.ASPECT_NAME.contains("§"), "Self.View sans §");

		// _____ Labels réellement dérivés par le contributeur (constantes + état) _____
		checkEquals("as Commandable ...", ArcAspectMenus.menuLabel(IArcCommandAble.ASPECT_NAME, false),
				"contributeur : Commandable inactif");
		checkEquals("as @ Commandable @", ArcAspectMenus.menuLabel(IArcCommandAble.ASPECT_NAME, true),
				"contributeur : Commandable actif");
		checkEquals("as Pathable ...", ArcAspectMenus.menuLabel(IArcPathAble.ASPECT_NAME, false),
				"contributeur : Pathable inactif");
		checkEquals("as @ Pathable @", ArcAspectMenus.menuLabel(IArcPathAble.ASPECT_NAME, true),
				"contributeur : Pathable actif");
		checkEquals("as Representable ...", ArcAspectMenus.menuLabel(IArcRepresentAble.ASPECT_NAME, false),
				"contributeur : Representable inactif");
		checkEquals("as @ Representable @", ArcAspectMenus.menuLabel(IArcRepresentAble.ASPECT_NAME, true),
				"contributeur : Representable actif");
		checkEquals("as Self.View ...", ArcAspectMenus.menuLabel(IArcSelfViewAble.ASPECT_NAME, false),
				"contributeur : Self.View inactif");
		checkEquals("as @ Self.View @", ArcAspectMenus.menuLabel(IArcSelfViewAble.ASPECT_NAME, true),
				"contributeur : Self.View actif");

		// _____ 2e vague (revue rev-menu-labels) : Projectionable & Feature _____
		checkEquals("as Projectionable ...", ArcAspectMenus.menuLabel("Projectionable", false),
				"activateur Projectionable");
		checkEquals("as @ Projectionable @", ArcAspectMenus.menuLabel("Projectionable", true),
				"menu actif Projectionable");
		checkEquals("Projectionable", IArcProjectionAble.ASPECT_NAME, "ASPECT_NAME Projectionable");
		check(!IArcProjectionAble.ASPECT_NAME.contains("§") && !IArcProjectionAble.ASPECT_NAME.contains("&"),
				"Projectionable sans § ni &");
		checkEquals("as Projectionable ...",
				ArcAspectMenus.menuLabel(IArcProjectionAble.ASPECT_NAME, false),
				"contributeur : Projectionable inactif (ArcProjectionAspectMenu)");
		checkEquals("as @ Projectionable @",
				ArcAspectMenus.menuLabel(IArcProjectionAble.ASPECT_NAME, true),
				"contributeur : Projectionable actif (ArcProjectionAspectMenu)");
		checkEquals("Feature", IArcFeatureAble.ASPECT_NAME, "ASPECT_NAME Feature");
		check(!IArcFeatureAble.ASPECT_NAME.contains("§"), "Feature sans §");

		// _____ Item « as Model » (ArcModelPopupMenuContributor, revue rev-menu-labels2 n°1) _____
		checkEquals("as Model (ArcModel)", ArcModelPopupMenuContributor.AS_MODEL_LABEL,
				"label item as Model (constante verrouillée)");
		check(!ArcModelPopupMenuContributor.AS_MODEL_LABEL.contains("§")
				&& !ArcModelPopupMenuContributor.AS_MODEL_LABEL.contains("&"),
				"as Model sans § ni &");

		System.out.println("OK ArcAspectMenuLabels : " + checks + " checks");
	}

	private static void checkEquals(Object expected, Object actual, String message) {
		checks++;
		if (expected == null ? actual != null : !expected.equals(actual)) {
			throw new AssertionError(message + " — attendu=<" + expected + "> reçu=<" + actual + ">");
		}
	}

	private static void check(boolean condition, String message) {
		checks++;
		if (!condition) {
			throw new AssertionError(message);
		}
	}
}
