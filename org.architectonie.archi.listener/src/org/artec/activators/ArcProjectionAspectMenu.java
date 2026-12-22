package org.artec.activators;

import java.util.List;

import org.eclipse.emf.ecore.util.EcoreUtil;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IGrouping;

import org.artec.doma.arcon.aspects.base.projectionable.abs.IArcProjectionAble;
import org.artec.doma.arcon.aspects.base.projectionable.base.ArcProjection;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.artec.doma.base.projection.ArcGroupingProjection;

/**
 * Sous-menu contextuel de l'aspect <b>Projectionable</b> (sous {@code Local Aspects}
 * du menu "(@@) Vince Extension"), label du pattern canonique (lot « labels menus » 2026-12-22) :
 * {@code as Projectionable ...} (activateur) / {@code as @ Projectionable @} (menu d'actions).
 *
 * <b>ETAPE 2b — lien Adapter/Wrapper</b> : les actions résolvent le modèle via
 * {@link ArchiModelIdentifiedAdapter#wrapIdentified}, puis agissent dessus :
 * confération de l'aspect (profil arc.ArcContainerProjector), ajout d'une projection,
 * refresh d'une projection déclarée.
 */
public class ArcProjectionAspectMenu {

	public static final String MENU_ID = "cmd.aspects.local.projectionable.menu";
	public static final String LIST_MENU_ID = "cmd.projections.list.menu";
	public static final String ATTRS_MENU_ID = "cmd.projections.attrs.menu";
	public static final String PROJECTOR_MENU_ID = "cmd.projectionable.projector.menu";
	public static final String PROJECTOR_ACTIONS_MENU_ID = "cmd.projectionable.projector.actions.menu";
	public static final String DIMS_MENU_ID = "cmd.projectionable.projector.dims.menu";

	private ArcProjectionAspectMenu() {
	}

	/**
	 * Ajoute le sous-menu Projectionable (label du pattern canonique) dans le menu
	 * "Local Aspects", uniquement si le concept sélectionné est en capacité d'être
	 * Projecteur (Grouping).
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept) {
		fill(localAspectsMenu, selectedConcept, null);
	}

	/**
	 * Variante avec le composant diagramme sélectionné : permet à l'action
	 * « Take Projection attribut from Projector » de retrouver la vue (et la figure
	 * reflet du projector) dans laquelle se trouve la sélection.
	 */
	public static void fill(IMenuManager localAspectsMenu, IArchimateConcept selectedConcept,
			IDiagramModelArchimateComponent selectedComponent) {
		System.out.println("[ProjectionMenu] fill() concept=" + (selectedConcept == null ? "null" : selectedConcept.getName()
				+ " (" + selectedConcept.getClass().getSimpleName() + ")"));
		if (selectedConcept == null || !IArcProjectionAble.isReallyProjectionAble(selectedConcept)) {
			System.out.println("[ProjectionMenu] -> non éligible (pas un IGrouping), pas de sous-menu");
			return;
		}
		IGrouping grouping = (IGrouping) selectedConcept;
		ArchiModelIdentifiedAdapter adapter = wrapModel(selectedConcept);
		if (adapter == null) {
			System.out.println("[ProjectionMenu] -> modèle introuvable (root container non IArchimateModel)");
			return;
		}
		System.out.println("[ProjectionMenu] éligible: grouping=" + grouping.getName()
				+ " aspectConféréd=" + IArcProjectionAble.isReallyProjectionEd(selectedConcept)
				+ " déclarations=" + ArcProjection.getCreateViewNames(grouping).size());

		// Lot « labels menus » 2026-12-22 : pattern canonique « as X ... » (activateur) /
		// « as @ X @ » (menu d'actions) selon que l'aspect est conféré ou non.
		boolean projectionEd = IArcProjectionAble.isReallyProjectionEd(selectedConcept);
		MenuManager projectionMenu = new MenuManager(
				ArcAspectMenus.menuLabel(IArcProjectionAble.ASPECT_NAME, projectionEd), MENU_ID);
		localAspectsMenu.add(projectionMenu);

		if (!projectionEd) {
			projectionMenu.add(new Action("Conférer l'aspect " + IArcProjectionAble.ASPECT_NAME) {
				@Override
				public void run() {
					System.out.println("[Projection] run: conferProjectionAspect sur " + grouping.getName()
							+ " (avant: conféré=" + IArcProjectionAble.isReallyProjectionEd(grouping) + ")");
					IArcProjectionAble.conferProjectionAspect((IArchimateElement) grouping);
					System.out.println("[Projection] aspect conféré (profil " + IArcProjectionAble.ASPECT_PROFILE_NAME
							+ ") sur " + grouping.getName()
							+ " (après: conféré=" + IArcProjectionAble.isReallyProjectionEd(grouping)
							+ ", profils=" + grouping.getProfiles().size() + ")");
				}
			});
		} else {
			projectionMenu.add(new Action("Add Projection") {
				@Override
				public void run() {
					addProjection(adapter, grouping);
				}
			});
			// La sélection porte-t-elle sur un REFLET du projector (vue projetée), ou sur
			// sa figure MAÎTRE ? L'action « Take Projection attribut from Projector » n'a de
			// sens que sur un reflet ; sur la figure maître, on propose à la place le menu
			// « as Projector ... » (avec un sous-menu vide pour le moment).
			IArchimateDiagramModel selectedView = viewOfComponent(selectedComponent);
			IDiagramModelArchimateObject mainFigure = ArcProjection.findMainFigure(adapter, grouping);
			IDiagramModelArchimateObject reflet = selectedView != null
					? ArcGroupingProjection.findReflectedFigureOf(selectedView, grouping, mainFigure)
					: null;
			if (reflet != null) {
				// Sélection sur un reflet (vue projetée) : sous-menu dédié
				MenuManager attrsMenu = new MenuManager("Projection Attributes", ATTRS_MENU_ID);
				projectionMenu.add(attrsMenu);
				attrsMenu.add(new Action("Take Projection attribut from Projector") {
					@Override
					public void run() {
						takeProjectionAttributesFromProjector(adapter, grouping, selectedComponent);
					}
				});
			} else {
				// Sélection sur la figure maître du Projector : menu « as Projector ... »
				MenuManager projectorMenu = new MenuManager("as Projector ...", PROJECTOR_MENU_ID);
				projectionMenu.add(projectorMenu);
				// Sous-menu « Take Dimensions from my Figure » : capture les vrais bounds de
				// la figure maître dans les properties globales @archi.create.view.x/y/width/height
				// (récupérées ensuite par les reflets via « Take Projection attribut from Projector »).
				MenuManager dimsMenu = new MenuManager("Take Dimensions from my Figure", DIMS_MENU_ID);
				projectorMenu.add(dimsMenu);
				dimsMenu.add(new Action("Capture my Figure bounds into @archi.create.view.x/y/width/height") {
					@Override
					public void run() {
						boolean ok = ArcProjection.captureMainFigureBoundsAsViewPlacement(adapter, grouping);
						System.out.println("[Projection] Take Dimensions from my Figure sur '" + grouping.getName()
								+ "' : ok=" + ok + " -> @archi.create.view.x/y/width/height="
								+ ArcProjection.getReflectedX(grouping) + "/" + ArcProjection.getReflectedY(grouping)
								+ "/" + ArcProjection.getReflectedWidth(grouping) + "/"
								+ ArcProjection.getReflectedHeight(grouping));
					}
				});
				// Sous-menu d'actions du Projector : style de la figure maître
				MenuManager actionsMenu = new MenuManager("Projector Actions", PROJECTOR_ACTIONS_MENU_ID);
				projectorMenu.add(actionsMenu);
				actionsMenu.add(new Action("Style Projector figure (rose, dotted)") {
					@Override
					public void run() {
						// S'appuie sur le code artec-archi : style IArcProjectorStyle appliqué
						// à la figure PRINCIPALE du projector (ligne rose pas trop clair, pointillés).
						boolean ok = ArcGroupingProjection.styleMainFigureAsProjector(adapter, grouping);
						System.out.println("[Projection] Style Projector figure sur '" + grouping.getName()
								+ "' : ok=" + ok);
					}
				});
			}
			MenuManager listMenu = new MenuManager("List of Projections", LIST_MENU_ID);
			projectionMenu.add(listMenu);
			List<String> declared = ArcProjection.getCreateViewNames(grouping);
			System.out.println("[ProjectionMenu] 'List of Projections' : " + declared.size() + " déclaration(s) " + declared);
			// Première entrée : Refresh All (refresh de toutes les projections du projector)
			listMenu.add(new Action("Refresh All") {
				@Override
				public void run() {
					refreshProjection(adapter, grouping, -1);
				}
			});
			for (int i = 0; i < declared.size(); i++) {
				final int n = i + 1;
				String name = declared.get(i);
				listMenu.add(new Action("P" + n + " - " + name + " - refresh !") {
					@Override
					public void run() {
						refreshProjection(adapter, grouping, n);
					}
				});
			}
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
	 * Action « Take Projection attribut from Projector » : applique à la figure reflet du
	 * projector présente dans la vue de la sélection courante les attributs déclarés sur le
	 * projector (bounds/fillColor/alpha, repli : figure PRINCIPALE du projector — jamais un
	 * reflet), FIXE ces valeurs dans les properties de la déclaration correspondante
	 * (@archi.create.view.&lt;n&gt;.x/y/width/height, réutilisées aux refresh), puis lance
	 * un refresh de cette projection. Délègue au moteur artec-archi
	 * {@link ArcGroupingProjection#takeProjectionAttributesFromProjectorAndRefresh}.
	 */
	private static void takeProjectionAttributesFromProjector(ArchiModelIdentifiedAdapter adapter, IGrouping grouping,
			IDiagramModelArchimateComponent selectedComponent) {
		IArchimateDiagramModel view = viewOfComponent(selectedComponent);
		if (view == null) {
			System.out.println("[Projection] Take Projection attribut from Projector : vue de la sélection introuvable");
			return;
		}
		IDiagramModelArchimateObject mainFigure = ArcProjection.findMainFigure(adapter, grouping);
		IDiagramModelArchimateObject reflet = ArcGroupingProjection.findReflectedFigureOf(view, grouping, mainFigure);
		if (reflet == null) {
			System.out.println("[Projection] Take Projection attribut from Projector : aucun reflet de '"
					+ grouping.getName() + "' dans la vue '" + view.getName()
					+ "' (la sélection est peut-être sur la figure principale)");
			return;
		}
		boolean ok = ArcGroupingProjection.takeProjectionAttributesFromProjectorAndRefresh(
				adapter, grouping, reflet, null, null);
		System.out.println("[Projection] Take Projection attribut from Projector sur '" + grouping.getName()
				+ "' dans '" + view.getName() + "' : ok=" + ok + " (valeurs fixées dans view.<n>.* + refresh lancé) bounds="
				+ (reflet.getBounds() == null ? "null"
						: reflet.getBounds().getX() + "," + reflet.getBounds().getY() + " "
								+ reflet.getBounds().getWidth() + "x" + reflet.getBounds().getHeight()));
	}

	/** @return la vue (diagramme) contenant le composant sélectionné, ou null. */
	private static IArchimateDiagramModel viewOfComponent(IDiagramModelArchimateComponent selectedComponent) {
		if (selectedComponent == null) {
			return null;
		}
		org.eclipse.emf.ecore.EObject c = selectedComponent;
		while (c != null && !(c instanceof IArchimateDiagramModel)) {
			c = c.eContainer();
		}
		return c instanceof IArchimateDiagramModel v ? v : null;
	}

	/** Ajoute une déclaration de projection (n+1) sur le concept et projette. */
	private static void addProjection(ArchiModelIdentifiedAdapter adapter, IGrouping grouping) {
		int n = ArcProjection.getCreateViewNames(grouping).size() + 1;
		String autoName = "Projection - " + grouping.getName() + " - P" + n;
		ArcProjection.setCreateViewName(grouping, n, autoName);
		System.out.println("[Projection] run: Add Projection P" + n + " déclarée @archi.create.view." + n + ".name=" + autoName);
		IArchimateDiagramModel sourceView = findSourceView(adapter, grouping);
		if (sourceView == null) {
			System.out.println("[Projection] Add Projection P" + n + " déclarée (" + autoName
					+ ") mais AUCUNE figure principale du Grouping dans une vue (views="
					+ adapter.views().find_Views(v -> true).size() + ") : projection non lancée");
			return;
		}
		java.util.List<IArchimateDiagramModel> projections = ArcGroupingProjection.project(adapter, grouping, sourceView, null, null);
		System.out.println("[Projection] Add Projection P" + n + " -> " + projections.size() + " vue(s) projetée(s) depuis "
				+ sourceView.getName() + " : " + projections.stream().map(IArchimateDiagramModel::getName).toList());
	}

	/**
	 * Refresh de la n-ième projection déclarée (n >= 1), ou de TOUTES les projections si n < 0
	 * (entrée "Refresh All" : un seul refresh global, le moteur parcourt toutes les vues).
	 */
	private static void refreshProjection(ArchiModelIdentifiedAdapter adapter, IGrouping grouping, int n) {
		System.out.println("[Projection] run: refresh " + (n < 0 ? "ALL" : "P" + n) + " sur " + grouping.getName());
		IArchimateDiagramModel sourceView = findSourceView(adapter, grouping);
		int removed = adapter.views().refreshProjection(grouping, sourceView, null, null);
		System.out.println("[Projection] refresh " + (n < 0 ? "ALL" : "P" + n) + " sur " + grouping.getName() + " (sourceView="
				+ (sourceView == null ? "null" : sourceView.getName()) + ") : " + removed
				+ " objet(s) orphelin(s) supprimé(s), figures viables mises à jour in place");
	}

	/** @return la vue contenant la figure principale (DMAO) du concept Grouping, ou null */
	private static IArchimateDiagramModel findSourceView(ArchiModelIdentifiedAdapter adapter, IGrouping grouping) {
		java.util.List<IArchimateDiagramModel> views = adapter.views().find_Views(v -> true);
		for (IArchimateDiagramModel view : views) {
			for (IDiagramModelObject child : view.getChildren()) {
				if (child instanceof IDiagramModelArchimateObject dmao && dmao.getArchimateElement() == grouping) {
					System.out.println("[ProjectionMenu] figure principale de '" + grouping.getName() + "' trouvée dans la vue '" + view.getName() + "'");
					return view;
				}
			}
		}
		System.out.println("[ProjectionMenu] aucune figure principale de '" + grouping.getName() + "' dans les " + views.size() + " vue(s)");
		return null;
	}
}
