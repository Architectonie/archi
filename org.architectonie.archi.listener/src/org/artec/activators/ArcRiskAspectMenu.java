package org.artec.activators;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;

import org.artec.doma.arcon.aspects.base.riskable.abs.IArcRiskable;
import org.artec.doma.arcon.aspects.base.riskable.base.ArcRiskAspect;
import org.artec.doma.arcon.aspects.base.riskable.base.ArcRiskProjectionEngine;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;

/**
 * Sous-menu contextuel de l'aspect <b>Riskable</b> (sous {@code Local Aspects}
 * du menu "(@@) Vince Extension").
 *
 * Éligible sur les entités de type Constraint (d'abord). Actions :
 * <ul>
 *   <li>"Conférer l'aspect Riskable" (menu activateur "as Riskable ...") — pose le profil
 *       arc.ArcRisk + marqueur ;</li>
 *   <li>"Projection of All Risks" — génère la vue taguée
 *       "Projection de Risques (incl. cachés) [unique] [projection]" dans le dossier
 *       "Gen - Projections/Risques" (créé si nécessaire) ;</li>
 *   <li>"Projection of All Family Risks" — projette chaque famille (risques, mitigations,
 *       réponses) dans sa propre vue de la section RISQUES, via
 *       {@link ArcRiskProjectionEngine#projectAllFamilies} ;</li>
 *   <li>"Forest of Risks" — projette la forêt complète (toutes familles + relations
 *       d'influence) en grid layout "en ligne" R → M → A, via
 *       {@link ArcRiskProjectionEngine#projectRiskForest}.</li>
 * </ul>
 */
public class ArcRiskAspectMenu {

	public static final String MENU_ID = "cmd.aspects.local.riskable.menu";

	private ArcRiskAspectMenu() {
	}

	/**
	 * Ajoute les actions de l'aspect Riskable dans le menu "Local Aspects" :
	 * <ul>
	 *   <li>si l'aspect n'est pas encore conféré : action "Conférer l'aspect Riskable"
	 *       dans le menu <b>activateur</b> "as Riskable ..." ;</li>
	 *   <li>si l'aspect est conféré : actions de projection dans le menu <b>d'actions</b>
	 *       partagé "as @ Risk @" (créé par {@link ArcGenericAspectMenu} pour les entités
	 *       adaptées, ou créé ici).</li>
	 * </ul>
	 * Éligible uniquement si le concept sélectionné est éligible (IConstraint pour l'instant).
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept) {
		System.out.println("[RiskMenu] fill() concept=" + (selectedConcept == null ? "null" : selectedConcept.getName()
				+ " (" + selectedConcept.getClass().getSimpleName() + ")"));
		if (selectedConcept == null || !IArcRiskable.isReallyRiskable(selectedConcept)) {
			System.out.println("[RiskMenu] -> non éligible (pas un IConstraint), pas de sous-menu");
			return;
		}
		ArchiModelIdentifiedAdapter adapter = wrapModel(selectedConcept);
		if (adapter == null) {
			System.out.println("[RiskMenu] -> modèle introuvable (root container non IArchimateModel)");
			return;
		}
		IArchimateElement element = (IArchimateElement) selectedConcept;
		IArchimateModel model = adapter.getModel();
		System.out.println("[RiskMenu] éligible: constraint=" + element.getName()
				+ " aspectConféréd=" + IArcRiskable.isReallyRisked(selectedConcept));

		if (!IArcRiskable.isReallyRisked(selectedConcept)) {
			// Aspect non conféré : menu ACTIVATEUR "as Riskable ..." (id aspect.activator.risk)
			MenuManager activatorMenu = ArcAspectMenus.ensureAspectActivatorMenu(localAspectsMenu, "risk",
					IArcRiskable.ASPECT_NAME); // "as Riskable ...", nom porté par l'interface d'aspect
			activatorMenu.add(new Action("Conférer l'aspect " + IArcRiskable.ASPECT_NAME) {
				@Override
				public void run() {
					System.out.println("[Riskable] run: conferAspect sur " + element.getName());
					boolean ok = ArcRiskAspect.conferAspect(model, element);
					System.out.println("[Riskable] aspect conféré=" + ok + " (profil " + IArcRiskable.ASPECT_PROFILE_NAME
							+ ") sur " + element.getName()
							+ " (après: conféré=" + IArcRiskable.isReallyRisked(element) + ")");
				}
			});
		} else {
			// Aspect conféré : actions sous le menu d'actions PARTAGÉ "as @ Risk @"
			// (créé par ArcGenericAspectMenu pour les entités adaptées, ou créé ici) :
			// un seul menu d'actions par aspect, via le registre ArcAspectMenus.
			MenuManager riskMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, "risk",
					IArcRiskable.ASPECT_MENU_LABEL); // "as @ Risk @", libellé porté par l'interface d'aspect
			// Sous-menu « ..default-valued properties.. » scopé @risk.* (clean/complete),
			// id-stable : aucun doublon si ArcGenericAspectMenu l'a déjà rempli.
			ArcGenericAspectMenu.fillDefaultValuedPropertiesMenu(riskMenu,
					ArcAspectMenus.defaultValuedPropertiesMenuId("risk"), element, "risk");
			riskMenu.add(new Action("Projection of All Risks") {
				@Override
				public void run() {
					System.out.println("[Riskable] run: Projection of All Risks depuis " + element.getName());
					IArchimateDiagramModel view = ArcRiskAspect.projectAllRisks(adapter);
					System.out.println("[Riskable] vue projetée '" + view.getName() + "' dans '"
							+ IArcRiskable.PROJECTION_FOLDER_PATH + "'");
				}
			});
			riskMenu.add(new Action("Projection of All Family Risks") {
				@Override
				public void run() {
					System.out.println("[Riskable] run: Projection of All Family Risks depuis " + element.getName());
					java.util.List<IArchimateDiagramModel> views = ArcRiskProjectionEngine.projectAllFamilies(adapter);
					for (IArchimateDiagramModel v : views) {
						System.out.println("[Riskable] vue famille projetée '" + v.getName() + "'");
					}
				}
			});
			riskMenu.add(new Action("Forest of Risks") {
				@Override
				public void run() {
					System.out.println("[Riskable] run: Forest of Risks depuis " + element.getName());
					IArchimateDiagramModel forest = ArcRiskProjectionEngine.projectRiskForest(adapter, true);
					System.out.println("[Riskable] forêt projetée '" + forest.getName() + "'");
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


	/**
	 * Variante pour un Diagram complet (aucun concept sélectionné) : ajoute le menu
	 * d'actions "as @ Risk @" dans "Local Aspects" avec directement l'action
	 * "Projection of All Risks" sur le modèle actif.
	 */
	public static void fillForDiagram(IMenuManager localAspectsMenu, IArchimateModel model) {
		if (model == null) {
			System.out.println("[RiskMenu] fillForDiagram() -> modèle null, pas de sous-menu");
			return;
		}
		ArchiModelIdentifiedAdapter adapter = ArchiModelIdentifiedAdapter.wrapIdentified(model);
		System.out.println("[RiskMenu] fillForDiagram() modèle=" + model.getName());

		MenuManager riskMenu = ArcAspectMenus.ensureAspectMenu(localAspectsMenu, "risk",
				IArcRiskable.ASPECT_MENU_LABEL); // "as @ Risk @", libellé porté par l'interface d'aspect

		riskMenu.add(new Action("Projection of All Risks") {
			@Override
			public void run() {
				System.out.println("[Riskable] run: Projection of All Risks sur le diagramme (modèle=" + model.getName() + ")");
				IArchimateDiagramModel view = ArcRiskAspect.projectAllRisks(adapter);
				System.out.println("[Riskable] vue projetée '" + view.getName() + "' dans '"
						+ IArcRiskable.PROJECTION_FOLDER_PATH + "'");
			}
		});

		riskMenu.add(new Action("Projection of All Family Risks") {
			@Override
			public void run() {
				System.out.println("[Riskable] run: Projection of All Family Risks sur le diagramme (modèle=" + model.getName() + ")");
				java.util.List<IArchimateDiagramModel> views = ArcRiskProjectionEngine.projectAllFamilies(adapter);
				for (IArchimateDiagramModel v : views) {
					System.out.println("[Riskable] vue famille projetée '" + v.getName() + "'");
				}
			}
		});

		riskMenu.add(new Action("Forest of Risks") {
			@Override
			public void run() {
				System.out.println("[Riskable] run: Forest of Risks sur le diagramme (modèle=" + model.getName() + ")");
				IArchimateDiagramModel forest = ArcRiskProjectionEngine.projectRiskForest(adapter, true);
				System.out.println("[Riskable] forêt projetée '" + forest.getName() + "'");
			}
		});
	}
}
