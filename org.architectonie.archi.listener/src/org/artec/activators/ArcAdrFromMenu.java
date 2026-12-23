package org.artec.activators;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Display;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.aspects.base.adr.base.ArcAdrAspect;
import org.artec.doma.arcon.entities.ArcADR;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.soe.adr.AdrMarkdown;

/**
 * Lot M1 (2026-12-23) — sous-menu « <b>From ADR</b> » du
 * {@link IArcExtension#MENU_CONTEXTUEL_SUR_ENTITE} (menu racine), pour la
 * <b>spécialisation</b> ADR (profil {@code arc.ArcADR}, FEAT_028).
 *
 * <p><b>Requalifié depuis l'ex-{@code ArcAdrAspectMenu}</b> (« as @ ADR @ » / « as ADR ... »
 * dans « Local Aspects ») : un ADR n'est pas un aspect, c'est une spécialisation qui porte des
 * attributs {@code @adr.*} (arbitrage utilisateur 2026-12-23). Le sous-menu est accroché
 * <b>directement au menu racine</b> via {@link ArcFromProfileMenus} — plus de « as @ ADR @ ».</p>
 *
 * <p>Éligible UNIQUEMENT sur les concepts Outcome ou Driver ({@link ArcADR#appliesTo}), et
 * seulement si la feature {@link ArcFeatureId#FEAT_028_ADR} est active. Contenu :</p>
 * <ul>
 *   <li>spécialisation pas encore posée : action « Poser la spécialisation ADR »
 *       (pose le profil arc.ArcADR + {@code @adr.Title} via {@link ArcAdrAspect#conferAspect}) ;</li>
 *   <li>spécialisation portée : sous-menu « ..default-valued properties.. » scopé {@code @adr.*}
 *       (clean/complete) + « Export ADR as markdown » (presse-papiers).</li>
 * </ul>
 */
public final class ArcAdrFromMenu {

	/** Id stable du sous-menu « From ADR » (dérivé du profil principal). */
	public static final String MENU_ID = ArcFromProfileMenus.fromMenuId(ArcAdrAspect.ASPECT_PROFILE_NAME);

	private ArcAdrFromMenu() {
	}

	/**
	 * Remplit le sous-menu « From ADR » du menu racine si le concept sélectionné est éligible
	 * (Outcome/Driver) et FEAT_028 active.
	 *
	 * @param rootMenu         le Menu Contextuel sur entité (racine « (@@) Vince Extension »)
	 * @param selectedConcept  le concept sélectionné
	 */
	public static void fill(IMenuManager rootMenu, IArchimateConcept selectedConcept) {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_028_ADR)) {
			return;
		}
		if (selectedConcept == null || !ArcADR.appliesTo(selectedConcept)) {
			return;
		}
		ArchiModelIdentifiedAdapter adapter = wrapModel(selectedConcept);
		if (adapter == null) {
			return;
		}
		IArchimateElement element = (IArchimateElement) selectedConcept;
		IArchimateModel model = adapter.getModel();

		MenuManager fromAdr = ArcFromProfileMenus.ensureFromMenu(rootMenu, ArcAdrAspect.ASPECT_PROFILE_NAME);
		if (!ArcADR.isReallyAdred(selectedConcept)) {
			// Spécialisation pas encore posée : action de pose (ex-« Conférer l'aspect ADR »).
			fromAdr.add(new Action("Poser la spécialisation ADR (profil " + ArcAdrAspect.ASPECT_PROFILE_NAME + ")") {
				@Override
				public void run() {
					boolean ok = ArcAdrAspect.conferAspect(model, element);
					System.out.println("[ADR] spécialisation posée=" + ok + " (profil "
							+ ArcAdrAspect.ASPECT_PROFILE_NAME + ") sur " + element.getName());
				}
			});
		} else {
			// Spécialisation portée : default-valued properties scopé @adr.* (clean/complete),
			// id stable : aucun doublon si un autre contributeur l'a déjà rempli.
			ArcGenericAspectMenu.fillDefaultValuedPropertiesMenu(fromAdr,
					MENU_ID + ".default-valued-properties", element, "adr");
			fromAdr.add(new Action("Export ADR as markdown") {
				@Override
				public void run() {
					try {
						ArcADR arcAdr = new ArcADR(element);
						String md = AdrMarkdown.render(arcAdr.getData());
						// Fichier généré dans le répertoire temporaire de l'utilisateur
						String safeId = arcAdr.getData().getNaturalId() != null
								? arcAdr.getData().getNaturalId().replaceAll("[^A-Za-z0-9._-]", "_")
								: "ADR";
						java.nio.file.Path out = java.nio.file.Path.of(
								System.getProperty("java.io.tmpdir"), safeId + ".md");
						java.nio.file.Files.writeString(out, md);
						// + presse-papiers pour usage immédiat
						Clipboard clipboard = new Clipboard(Display.getDefault());
						clipboard.setContents(new Object[] { md }, new org.eclipse.swt.dnd.Transfer[] { TextTransfer.getInstance() });
						clipboard.dispose();
						System.out.println("[ADR] markdown exporté dans " + out + " (et presse-papiers) pour " + element.getName());
					} catch (Throwable t) {
						System.out.println("[ADR] export markdown en échec : " + t);
					}
				}
			});
		}
	}

	/** Résout le modèle conteneur du concept et le wrappe dans l'adapter identifié. */
	private static ArchiModelIdentifiedAdapter wrapModel(IArchimateConcept concept) {
		Object root = EcoreUtil.getRootContainer(concept);
		if (root instanceof IArchimateModel model) {
			return ArchiModelIdentifiedAdapter.wrapIdentified(model);
		}
		return null;
	}
}
