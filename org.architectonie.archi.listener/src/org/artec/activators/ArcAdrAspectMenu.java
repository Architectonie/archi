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
 * Sous-menu contextuel de l'aspect <b>ADR</b> (FEAT_028), sous {@code Local Aspects}
 * du menu "(@@) Vince Extension". Miroir de {@link ArcRiskAspectMenu}.
 *
 * Éligible UNIQUEMENT sur les concepts Outcome ou Driver ({@link ArcADR#appliesTo}),
 * et seulement si la feature {@link ArcFeatureId#FEAT_028_ADR} est active. Actions :
 * <ul>
 *   <li>"Conférer l'aspect ADR" (menu activateur "as ADR ...") — pose le profil
 *       arc.ArcADR + marqueur via {@link ArcAdrAspect#conferAspect} ;</li>
 *   <li>sous-menu « ..default-valued properties.. » (clean/complete scopés @adr.*) dans
 *       le menu d'actions "as @ ADR @", comme pour "as @ Risk @" ;</li>
 *   <li>"Export ADR as markdown" (menu d'actions "as @ ADR @") — rend l'ADR en markdown
 *       ({@link AdrMarkdown}) et le place dans le presse-papiers.</li>
 * </ul>
 */
public class ArcAdrAspectMenu {

	public static final String MENU_ID = "cmd.aspects.local.adr.menu";

	private ArcAdrAspectMenu() {
	}

	/**
	 * Ajoute les actions de l'aspect ADR dans le menu "Local Aspects" si le concept
	 * sélectionné est éligible (Outcome/Driver) et FEAT_028 active.
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept) {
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

		if (!ArcADR.isReallyAdred(selectedConcept)) {
			// Aspect non conféré : menu ACTIVATEUR "as ADR ..."
			MenuManager activatorMenu = ArcAspectMenus.ensureAspectActivatorMenu(localAspectsMenu, "adr",
					ArcAdrAspect.ASPECT_NAME);
			activatorMenu.add(new Action("Conférer l'aspect " + ArcAdrAspect.ASPECT_NAME) {
				@Override
				public void run() {
					boolean ok = ArcAdrAspect.conferAspect(model, element);
					System.out.println("[ADR] aspect conféré=" + ok + " (profil "
							+ ArcAdrAspect.ASPECT_PROFILE_NAME + ") sur " + element.getName());
				}
			});
		} else {
			// Aspect conféré : menu d'actions PARTAGÉ "as @ ADR @"
			MenuManager adrMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, "adr",
					ArcAdrAspect.ASPECT_MENU_LABEL);
			// Sous-menu « ..default-valued properties.. » scopé @adr.* (clean/complete),
			// id-stable : aucun doublon si ArcGenericAspectMenu l'a déjà rempli.
			ArcGenericAspectMenu.fillDefaultValuedPropertiesMenu(adrMenu,
					ArcAspectMenus.defaultValuedPropertiesMenuId("adr"), element, "adr");
			adrMenu.add(new Action("Export ADR as markdown") {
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
