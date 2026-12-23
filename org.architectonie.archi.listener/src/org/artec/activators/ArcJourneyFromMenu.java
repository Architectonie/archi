package org.artec.activators;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IProfile;

/**
 * Lot M1 (2026-12-23) — sous-menu « <b>From Journey</b> » du
 * {@link IArcExtension#MENU_CONTEXTUEL_SUR_ENTITE} (menu racine), pour la
 * <b>spécialisation</b> Journey (profil {@code arc.ArcJourney}).
 *
 * <p><b>Ce n'est PAS un menu aspectuel</b> : il n'existe pas de « JourneyAble » (arbitrage
 * utilisateur 2026-12-23) — une Journey est un type d'entité (ImplementationEvent profilé),
 * pas un aspect conférable. Pas de « as @ Journey @ », pas d'activateur : le sous-menu
 * n'apparaît que sur les entités <b>portant déjà le profil</b> arc.ArcJourney, et est accroché
 * directement au menu racine via {@link ArcFromProfileMenus}.</p>
 *
 * <p>Gated par {@link ArcFeatureId#FEAT_0013_TASK_JOURNEY} (feature active, section A depuis
 * le lot M1). Actions : réappliquer la présentation Journey (couleurs + label expression)
 * via {@link ArcControllerOfJourney#updateArconView} — <b>sans mutation du concept</b>
 * (garantie E4/L1).</p>
 */
public final class ArcJourneyFromMenu {

	private ArcJourneyFromMenu() {
	}

	/**
	 * Remplit le sous-menu « From Journey » du menu racine si le concept sélectionné porte le
	 * profil arc.ArcJourney et si FEAT_0013 est active.
	 *
	 * @param rootMenu           le Menu Contextuel sur entité (racine « (@@) Vince Extension »)
	 * @param selectedConcept    le concept sélectionné
	 * @param selectedComponent  le composant diagramme sélectionné (pour la présentation DMO)
	 */
	public static void fill(IMenuManager rootMenu, IArchimateConcept selectedConcept,
			IDiagramModelArchimateComponent selectedComponent) {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
			return;
		}
		if (!(selectedConcept instanceof IArchimateElement element) || !hasJourneyProfile(element)) {
			return;
		}
		// Revue M1 (réserve 6) : le sous-menu n'est créé QUE si une action y sera ajoutée —
		// sinon un « From Journey » vide resterait accroché à la racine.
		if (!(selectedComponent instanceof IDiagramModelArchimateObject dmo)) {
			return;
		}
		MenuManager fromJourney = ArcFromProfileMenus.ensureFromMenu(rootMenu, ArcJourney.PROFILE_NAME);
		fromJourney.add(new Action("Réappliquer la présentation Journey (sans mutation)") {
			@Override
			public void run() {
				// E4/L1 : updateArconView est sans mutation du concept (wrap + présentation DMO).
				ArcControllerOfJourney.updateArconView(element, dmo);
				System.out.println("[Journey] présentation réappliquée (sans mutation) sur "
						+ element.getName());
			}
		});
	}

	/** @return true si l'élément porte le profil {@code arc.ArcJourney} (détection par nom). */
	private static boolean hasJourneyProfile(IArchimateElement element) {
		if (element.getProfiles() == null) {
			return false;
		}
		for (IProfile profile : element.getProfiles()) {
			if (ArcJourney.PROFILE_NAME.equals(profile.getName())) {
				return true;
			}
		}
		return false;
	}
}
