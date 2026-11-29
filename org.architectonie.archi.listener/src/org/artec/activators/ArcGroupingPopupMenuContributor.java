package org.artec.activators;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

import org.artec.doma.ArcDiagramModelArchimateObjectUtils;
import org.artec.doma.ArcProfileGroupingHierarchy;
import org.artec.doma.export.GroupingDiagramFilter;
import org.artec.doma.export.GroupingFilterFactory;
import org.artec.doma.export.GroupingHistory;
import org.eclipse.gef.ContextMenuProvider;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.EditPartViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.Display;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

/**
 * @Feature(MentuItem,"Expose Data","FEAT_001","Menu for Grouping...")
 */
public class ArcGroupingPopupMenuContributor implements IMenuListener {


	private final EditPartViewer viewer;

	public ArcGroupingPopupMenuContributor(EditPartViewer viewer) {
		this.viewer = viewer;
	}

	/**
	 * Enregistre ce contributeur sur le ContextMenuProvider du viewer.
	 * 
	 * @param viewer Le GraphicalViewer du diagramme.
	 */
	public static void register(EditPartViewer viewer) {
		ContextMenuProvider provider = (ContextMenuProvider) viewer.getContextMenu();
		if (provider != null) {
			provider.addMenuListener(new ArcGroupingPopupMenuContributor(viewer));
		}
	}

	@Override
	public void menuAboutToShow(IMenuManager manager) {
		if (isArchimateGroupSelected()) {

			MenuManager vinceExtensionMenu = ArcEclipseMenuUtils.searchInMenuManager(manager, IArcExtension.VINCE_EXTENSION_MENU);
			// Menu racine
			if (vinceExtensionMenu==null) {
				vinceExtensionMenu = new MenuManager(IArcExtension.VINCE_EXTENSION, IArcExtension.VINCE_EXTENSION_MENU);
			}
			
			// Sous-menu "From Grouping"
			MenuManager fromGroupingMenu = new MenuManager("From Grouping", "from.grouping.menu");

			// Sous-menu "Recents Last 3 MENU Actions"
			MenuManager recentsMenu = new MenuManager("Recents Last 3 MENU Actions", "recents.menu");
			recentsMenu.add(new RecentAction("--- 1", 0)); // 0 = index du plus récent
			recentsMenu.add(new RecentAction("---- 2", 1));
			recentsMenu.add(new RecentAction("--- 3", 2));

			// Sous-menu "From Visual Grouping"
			MenuManager fromVisualMenu = new MenuManager("From Visual Grouping...", "from.visual.grouping.menu");

			// Inside yet Outside
			MenuManager insideYetOutsideMenu = new MenuManager("Inside yet Outside", "inside.yet.outside.menu");
			insideYetOutsideMenu.add(new FilterAction("inside_yet_outside_with_default", "avec profil 'default'"));
			insideYetOutsideMenu.add(new FilterAction("inside_yet_outside_without_default", "sans profil 'default'"));

			// Inside
			MenuManager insideMenu = new MenuManager("Inside", "inside.menu");
			insideMenu.add(new FilterAction("inside_with_default", "avec profil 'default'"));
			insideMenu.add(new FilterAction("inside_without_default", "sans profil 'default'"));

			// Outside
			MenuManager outsideMenu = new MenuManager("Outside", "outside.menu");
			outsideMenu.add(new FilterAction("outside_with_default", "avec profil 'default'"));
			outsideMenu.add(new FilterAction("outside_without_default", "sans profil 'default'"));

			// Ajout des sous-menus
			fromVisualMenu.add(insideYetOutsideMenu);
			fromVisualMenu.add(insideMenu);
			fromVisualMenu.add(outsideMenu);

			// Intégration
			fromGroupingMenu.add(recentsMenu);
			fromGroupingMenu.add(fromVisualMenu);

//			// Ajout des anciens menus d'export (optionnel)
//			MenuManager exportWithDefaultMenu = new MenuManager("+with 'Default' Profile", "with.default.menu");
//			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, false, false));
//			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, true, false, false));
//			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, true, false));
//
//			MenuManager exportWithoutDefaultMenu = new MenuManager("-without 'Default' Profile",
//					"without.default.menu");
//			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, false, true));
//			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, true, false, true));
//			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, true, true));
//
//			fromGroupingMenu.add(exportWithDefaultMenu);
//			fromGroupingMenu.add(exportWithoutDefaultMenu);

			// Ajout final
			vinceExtensionMenu.add(fromGroupingMenu);
			manager.add(vinceExtensionMenu);
		}
	}

	private boolean isArchimateGroupSelected() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IArchimateElement element = ((IDiagramModelArchimateObject) model).getArchimateElement();
					// Vérifie si l'élément est de type "Grouping"
					if (element != null && element.eClass() == IArchimatePackage.eINSTANCE.getGrouping()) {
						return true;
					}
				}
			}
		}
		return false;
	}


	
	/**
	 * Récupère le Grouping sélectionné dans le viewer
	 */
	private IDiagramModelArchimateObject getSelectedGroupingObject() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) model;
					IArchimateElement element = diagramObject.getArchimateElement();
					if (element != null && element.eClass() == IArchimatePackage.eINSTANCE.getGrouping()) {
						return diagramObject;
					}
				}
			}
		}
		return null;
	}

	/**
	 * Récupère le Grouping sélectionné dans le viewer
	 */
	private IDiagramModelArchimateObject getSelectedConceptObject() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) model;
					IArchimateElement element = diagramObject.getArchimateElement();
					if (element != null) {
						return diagramObject;
					}
				}
			}
		}
		return null;
	}
	
	/**
	 * Méthode utilitaire pour copier du texte dans le presse-papiers
	 */
	private void copyToClipboard(String text) {
		Display display = Display.getCurrent();
		if (display != null) {
			Clipboard clipboard = new Clipboard(display);
			try {
				TextTransfer textTransfer = TextTransfer.getInstance();
				clipboard.setContents(new Object[] { text }, new Transfer[] { textTransfer });
			} finally {
				clipboard.dispose();
			}
		}
	}

	/**
	 * Action générique pour exporter les éléments du Grouping avec différentes
	 * options
	 */
	private class ExportGroupingElementsAction extends Action {
		private final EditPartViewer viewer;
		private final boolean includeViewableRelations;
		private final boolean includeConnectedElements;
		private final boolean excludeDefaultProfile;
		private final String menuPath; // Chemin du menu pour le header

		public ExportGroupingElementsAction(EditPartViewer viewer, boolean includeViewableRelations,
				boolean includeConnectedElements, boolean excludeDefaultProfile) {
			this.viewer = viewer;
			this.includeViewableRelations = includeViewableRelations;
			this.includeConnectedElements = includeConnectedElements;
			this.excludeDefaultProfile = excludeDefaultProfile;

			// Construire le chemin du menu pour le header
			StringBuilder pathBuilder = new StringBuilder("Vince Extension > Grouping > ");
			pathBuilder.append(excludeDefaultProfile ? "-without 'Default' Profile" : "+with 'Default' Profile");
			pathBuilder.append(" > ");

			if (includeConnectedElements) {
				pathBuilder.append(
						"Export Viewable Element inside the Grouping Shape +but Viewable Connected on the Diagram");
			} else if (includeViewableRelations) {
				pathBuilder.append("Export Viewable Element inside the Grouping Shape +Viewable Relations");
			} else {
				pathBuilder.append("Export Viewable Element inside the Grouping Shape");
			}

			this.menuPath = pathBuilder.toString();
			setText(getActionText(includeViewableRelations, includeConnectedElements));
		}

		private String getActionText(boolean includeViewableRelations, boolean includeConnectedElements) {
			if (includeConnectedElements) {
				return "Export Viewable Element inside the Grouping Shape +but Viewable Connected on the Diagram";
			} else if (includeViewableRelations) {
				return "Export Viewable Element inside the Grouping Shape +Viewable Relations";
			} else {
				return "Export Viewable Element inside the Grouping Shape";
			}
		}

		@Override
		public void run() {
			IDiagramModelArchimateObject groupingObject = getSelectedGroupingObject();
			if (groupingObject != null) {
				// Créer une collection des objets diagramme enfants
				Collection<IDiagramModelArchimateObject> diagramObjects = new ArrayList<>();
				for (IDiagramModelObject child : groupingObject.getChildren()) {
					if (child instanceof IDiagramModelArchimateObject) {
						diagramObjects.add((IDiagramModelArchimateObject) child);
					}
				}

				// Créer une instance de VexProfileGroupingHierarchy
				ArcProfileGroupingHierarchy hierarchy = new ArcProfileGroupingHierarchy(groupingObject,
						excludeDefaultProfile);
				hierarchy.buildHierarchies();

				// Générer la sortie en fonction des options
				String output;
				if (includeConnectedElements) {
					// Option: éléments connectés visibles sur le diagramme
					output = generateConnectedElementsOutput(diagramObjects, hierarchy, menuPath);
				} else if (includeViewableRelations) {
					// Option: éléments avec relations visibles
					output = generateWithRelationsOutput(diagramObjects, hierarchy, menuPath);
				} else {
					// Option: éléments de base
					output = hierarchy.getYamlLikeOutput(true, menuPath); // Ajouter le menuPath au header
				}

				// Afficher dans la console et copier dans le presse-papiers
				System.out.println(output);
				copyToClipboard(output);
			} else {
				String message = "=== " + menuPath + " ===\nAucun élément Grouping sélectionné.";
				System.out.println(message);
				copyToClipboard(message);
			}
		}

		private String generateWithRelationsOutput(Collection<IDiagramModelArchimateObject> diagramObjects,
				ArcProfileGroupingHierarchy hierarchy, String menuPath) {
			StringBuilder output = new StringBuilder();
			if (menuPath != null && !menuPath.isEmpty()) {
				output.append("=== ").append(menuPath).append(" ===\n");
			} else {
				output.append("=== Contenu Visuel du Grouping avec Relations ===\n");
			}

			output.append(hierarchy.getYamlLikeOutput(false));
			output.append(hierarchy.getInterProfileRelationsYamlOutput());
			return output.toString();
		}

		private String generateConnectedElementsOutput(Collection<IDiagramModelArchimateObject> diagramObjects,
				ArcProfileGroupingHierarchy hierarchy, String menuPath) {
			StringBuilder output = new StringBuilder();
			if (menuPath != null && !menuPath.isEmpty()) {
				output.append("=== ").append(menuPath).append(" ===\n");
			} else {
				output.append("=== Contenu Visuel du Grouping avec Connexions ===\n");
			}

			output.append(hierarchy.getYamlLikeOutput(true));
			output.append("\n=== Éléments Connectés Visibles sur le Diagramme ===\n");

			// Parcourir tous les éléments du grouping
			for (String profile : hierarchy.getProfiles()) {
				for (IDiagramModelArchimateObject diagramObject : hierarchy.getSortedDiagramObjects(profile)) {
					IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(diagramObject);
					output.append("Éléments connectés pour: ").append(element.getName()).append("\n");

					// Trouver les connexions visibles sur le diagramme
					for (IDiagramModelArchimateObject child : diagramObjects) {
						IArchimateElement childElement = ArcDiagramModelArchimateObjectUtils.getArchimateElement(child);

						// Vérifier les relations entre les éléments
						for (IArchimateRelationship rel : element.getSourceRelationships()) {
							if (rel.getTarget() == childElement) {
								output.append("  - Relation sortante vers: ").append(childElement.getName())
										.append("\n");
							}
						}

						for (IArchimateRelationship rel : element.getTargetRelationships()) {
							if (rel.getSource() == childElement) {
								output.append("  - Relation entrante depuis: ").append(childElement.getName())
										.append("\n");
							}
						}
					}
				}
			}

			return output.toString();
		}
	}

	// --- Actions pour "Recents Last 3 MENU Actions" ---
	private class RecentAction extends Action {
		private final int index;

		public RecentAction(String label, int index) {
			this.index = index;
			setText(label);
		}

		@Override
		public void run() {
			// Logique pour afficher l'action récente (à adapter selon votre historique)
			String message = "Action récente #" + (index + 1) + " exécutée.";
			System.out.println(message);
			copyToClipboard(message);
		}
	}

	// --- Actions pour les filtres ---
	private class FilterAction extends Action {
		private final String filterType;
		private final String label;

		public FilterAction(String filterType, String label) {
			this.filterType = filterType;
			this.label = label;
			setText(label);
		}

		@Override
		public void run() {
			IDiagramModelArchimateObject groupingObject = getSelectedGroupingObject();
			if (groupingObject != null) {

				try {
					GroupingDiagramFilter filter = GroupingFilterFactory.createFilter(filterType);
					List<IDiagramModelObject> filtered = filter.filter(groupingObject);
					List<IDiagramModelArchimateObject> filtered_typed = filtered.stream()
							.filter(IDiagramModelArchimateObject.class::isInstance) // Filtre avec instanceof
							.map(IDiagramModelArchimateObject.class::cast) // Cast vers ChildType
							.collect(Collectors.toList());
					// Créer une instance de VexProfileGroupingHierarchy
					ArcProfileGroupingHierarchy hierarchy = new ArcProfileGroupingHierarchy(groupingObject, false);
					hierarchy.buildHierarchies();
					List<IDiagramModelArchimateObject> filtered_then_sorted = hierarchy
							.getSortedDiagramObjectsOfSublist(filtered_typed);

					String output = "=== Filtre: " + label + " ===\n";
					for (IDiagramModelObject element : filtered_then_sorted) {
						output += "- "
								+ ArcDiagramModelArchimateObjectUtils.to_info((IDiagramModelArchimateObject) element)
								+ "\n";
					}
					System.out.println(output);
					copyToClipboard(output);
				} catch (IllegalArgumentException e) {
					System.err.println("Erreur: " + e.getMessage());
				}
			}
		}
	}

	private class ShowRecentAction extends Action {
		private final String type;

		public ShowRecentAction(String type) {
			this.type = type;
			setText("Most 3 recent " + type + "...");
		}

		@Override
		public void run() {
			List<IArchimateConcept> recentElements = new ArrayList<>();
			switch (type) {
			case "changes":
				recentElements = GroupingHistory.getRecentChanges();
				break;
			case "additions":
				recentElements = GroupingHistory.getRecentAdditions();
				break;
			case "removals":
				recentElements = GroupingHistory.getRecentRemovals();
				break;
			}
			String output = "=== Historique des " + type + " ===\n";
			for (IArchimateConcept element : recentElements) {
				output += "- " + element.getName() + "\n";
			}
			System.out.println(output);
			copyToClipboard(output);
		}
	}
}