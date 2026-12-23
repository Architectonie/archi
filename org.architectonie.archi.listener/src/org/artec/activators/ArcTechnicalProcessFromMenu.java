package org.artec.activators;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.ITechnologyProcess;

/**
 * Lot M2 (2026-12-23) — sous-menu « <b>From TechnicalProcess</b> » du
 * {@link IArcExtension#MENU_CONTEXTUEL_SUR_ENTITE} (menu racine), pour la
 * <b>spécialisation</b> Technical Process (profil {@code arc.ArcTechnicalProcess}, FEAT_041).
 *
 * <p><b>Ce n'est PAS un menu aspectuel</b> (arbitrage utilisateur 2026-12-23) : un Technical
 * Process est un type d'entité (TechnologyProcess profilé), pas un aspect conférable — pas de
 * « as @ TechnicalProcess @ ». Le sous-menu est accroché <b>directement au menu racine</b> via
 * {@link ArcFromProfileMenus}, comme « From Journey » / « From ADR » (lot M1).</p>
 *
 * <p>Éligible UNIQUEMENT sur les concepts {@link ITechnologyProcess} (le conceptType du profil),
 * et seulement si {@link ArcFeatureId#FEAT_041_TECHNICAL_PROCESS} est active. Contenu :</p>
 * <ul>
 *   <li>spécialisation pas encore posée : action « Poser la spécialisation Technical Process »
 *       (pose le profil principal — sans autre mutation) ;</li>
 *   <li>spécialisation portée : action « Initialiser / réappliquer la présentation Technical
 *       Process » via {@link ArcTechnicalProcess#createArcon} (statut « Backloged » si absent +
 *       présentation verte) — <b>action explicite</b> de l'utilisateur, nécessite un DMO
 *       sélectionné. Le sous-menu default-valued properties n'est PAS proposé : il vise les
 *       Controls {@code ArcLightArcOnGenericArchified} à mappings {@code @ArcAttributeProperty},
 *       et {@code ArcTechnicalProcess} est un {@code ArcLightArcOnArchiElement} simple.</li>
 * </ul>
 *
 * <p>Le bouton de Palette Artec de création est par ailleurs <b>conservé</b> (arbitrage
 * utilisateur), gateé par la même feature.</p>
 */
public final class ArcTechnicalProcessFromMenu {

	/** Nom canonique du profil principal. */
	public static final String PROFILE_NAME = ArcTechnicalProcess.ARC_PRIMARY_PROFILE_NAME;

	/** Id stable du sous-menu « From TechnicalProcess » (dérivé du profil principal). */
	public static final String MENU_ID = ArcFromProfileMenus.fromMenuId(PROFILE_NAME);

	private ArcTechnicalProcessFromMenu() {
	}

	/**
	 * Remplit le sous-menu « From TechnicalProcess » du menu racine si le concept sélectionné
	 * est un TechnologyProcess et si FEAT_041 est active.
	 *
	 * @param rootMenu           le Menu Contextuel sur entité (racine « (@@) Vince Extension »)
	 * @param selectedConcept    le concept sélectionné
	 * @param selectedComponent  le composant diagramme sélectionné (pour la présentation DMO)
	 */
	public static void fill(IMenuManager rootMenu, IArchimateConcept selectedConcept,
			IDiagramModelArchimateComponent selectedComponent) {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_041_TECHNICAL_PROCESS)) {
			return;
		}
		if (!(selectedConcept instanceof ITechnologyProcess)) {
			return;
		}
		IArchimateElement element = (IArchimateElement) selectedConcept;
		boolean posed = hasTechnicalProcessProfile(element);
		IDiagramModelArchimateObject dmo = selectedComponent instanceof IDiagramModelArchimateObject d
				? d : null;
		// Revue M1 (réserve 6) : le sous-menu n'est créé QUE si une action y sera ajoutée —
		// sinon un « From TechnicalProcess » vide resterait accroché à la racine.
		if (posed && dmo == null) {
			return;
		}
		MenuManager fromTp = ArcFromProfileMenus.ensureFromMenu(rootMenu, PROFILE_NAME);
		if (!posed) {
			// Spécialisation pas encore posée : action de pose du profil (sans autre mutation).
			fromTp.add(new Action("Poser la spécialisation Technical Process (profil " + PROFILE_NAME + ")") {
				@Override
				public void run() {
					element.getProfiles().add(new ArcTechnicalProcess().createArcOnPrimaryProfile());
					System.out.println("[TechnicalProcess] spécialisation posée (profil " + PROFILE_NAME
							+ ") sur " + element.getName());
				}
			});
		} else {
			// Spécialisation portée : initialisation / présentation (action explicite).
			fromTp.add(new Action("Initialiser / réappliquer la présentation Technical Process") {
				@Override
				public void run() {
					ArcTechnicalProcess.createArcon(element, dmo);
					System.out.println("[TechnicalProcess] présentation réappliquée (statut « Backloged »"
							+ " si absent + vert executable) sur " + element.getName());
				}
			});
		}
	}

	/** @return true si l'élément porte le profil {@code arc.ArcTechnicalProcess} (détection par nom). */
	private static boolean hasTechnicalProcessProfile(IArchimateElement element) {
		if (element.getProfiles() == null) {
			return false;
		}
		for (IProfile profile : element.getProfiles()) {
			if (PROFILE_NAME.equals(profile.getName())) {
				return true;
			}
		}
		return false;
	}
}
