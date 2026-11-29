package org.artec.doma;

import java.util.ArrayList;
import java.util.List;

import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.eclipse.swt.widgets.Display;

import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.editor.diagram.ArchimateDiagramModelFactory;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

public class ArcVisualDiagramModelObjectFactory {

	private static final ArcVisualDiagramModelObjectFactory _factory = new ArcVisualDiagramModelObjectFactory();

	public static final ArcVisualDiagramModelObjectFactory getFactory() {
		return _factory;
	}

	public List<IDiagramModelArchimateObject> find_visualDiagramModel(IArchimateModel model, String type, String id,
			String name) throws ArcEventParseException {
		IArchimateConcept archiConcept = ArcElementConceptFactory.getFactory().create_archiConcept(type, id,
				name);
		return find_visualDiagramModel(model, archiConcept);

	}

	public List<IDiagramModelArchimateObject> highlight_flip_visualDiagramModel(IArchimateModel model,
			IArchimateConcept concept, String colorationUp, String colorationDown) throws ArcEventParseException {
		List<IDiagramModelArchimateObject> found = highlight_visualDiagramModel(model, concept, colorationUp);

		Thread highlightingThread = new Thread(() -> {
			boolean isUp = true;
			while (true) {

				try {
					Thread.sleep(2000);
				} catch (InterruptedException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}
				String nextColoration = colorationUp;

				if (isUp) {
					isUp = false;
					Display.getDefault().asyncExec(() -> {
						for (IDiagramModelArchimateObject dmao : found) {
							String c = colorationDown;
							dmao.setLineColor(c);
							dmao.setIconColor(c);
						}
					});
				} else {
					isUp = true;
					// Mettre à jour l'UI dans le thread UI
					Display.getDefault().asyncExec(() -> {
						for (IDiagramModelArchimateObject dmao : found) {
							String c = colorationUp;
							dmao.setLineColor(c);
							dmao.setIconColor(c);
						}
					});

				}

			}
		});
		highlightingThread.start();
		return found;
	}

	public List<IDiagramModelArchimateObject> highlight_visualDiagramModel(IArchimateModel model,
			IArchimateConcept concept, String coloration) throws ArcEventParseException {
		List<IDiagramModelArchimateObject> found = find_visualDiagramModel(model, concept);

		if (!found.isEmpty()) {
			ArchimateDiagramEditor my_diagramEditor = ArcArchimateDiagramEditorUtil.getActiveDiagramEditor();
			IDiagramModel diagramModel = my_diagramEditor.getModel().getDiagramModel();

			for (IDiagramModelArchimateObject dmao : found) {
				String c = coloration;

				dmao.setLineColor(c);
				dmao.setIconColor(c);
			}
		}
		return found;
	}

	public List<IDiagramModelArchimateObject> find_visualDiagramModel(IArchimateModel model, IArchimateConcept concept)
			throws ArcEventParseException {

		ArchimateDiagramEditor my_diagramEditor = ArcArchimateDiagramEditorUtil.getActiveDiagramEditor();
		IDiagramModel diagramModel = my_diagramEditor.getModel().getDiagramModel();

		// dmo.setArchimateElement((IArchimateElement) existingElement);
		List<IArchimateConcept> conceptsToFind = new ArrayList<IArchimateConcept>();
		conceptsToFind.add(concept);

		List<IDiagramModelArchimateObject> matchingObjects = DiagramObjectFinder
				.findMatchingDiagramObjects(diagramModel, conceptsToFind);

		return matchingObjects;

	}

	public IDiagramModelObject create_visualDiagramModel(IArchimateModel model, IArchimateConcept concept)
			throws ArcEventParseException {

		IDiagramModelArchimateObject dmo = ArchimateDiagramModelFactory
				.createDiagramModelArchimateObject((IArchimateElement) concept);

		return dmo;

	}

	public class DiagramObjectFinder {
		/**
		 * Retourne une liste d'objets IDiagramModelArchimateObject présents dans les
		 * enfants d'un IDiagramModel, qui correspondent à au moins un des
		 * IArchimateConcept fournis (par ID, nom ou type).
		 *
		 * @param diagramModel   Le modèle de diagramme à parcourir.
		 * @param conceptsToFind La liste des IArchimateConcept à rechercher.
		 * @return Une liste d'IDiagramModelArchimateObject correspondants.
		 */
		public static List<IDiagramModelArchimateObject> findMatchingDiagramObjects(IDiagramModel diagramModel,
				List<IArchimateConcept> conceptsToFind) {

			List<IDiagramModelArchimateObject> result = new ArrayList<>();

			// Parcourir récursivement les enfants du diagramme
			for (Object child : diagramModel.getChildren()) {
				if (child instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
					IArchimateConcept concept = diagramObject.getArchimateConcept();

					// Vérifier si l'objet correspond à l'un des concepts recherchés
					if (matchesAnyConcept(concept, conceptsToFind)) {
						result.add(diagramObject);
					}
				}
			}

			return result;
		}

		/**
		 * Vérifie si un IArchimateConcept correspond à l'un des concepts recherchés
		 * (par ID, nom ou type).
		 */
		private static boolean matchesAnyConcept(IArchimateConcept concept, List<IArchimateConcept> conceptsToFind) {

			if (concept == null || conceptsToFind == null || conceptsToFind.isEmpty()) {
				return false;
			}

			for (IArchimateConcept targetConcept : conceptsToFind) {
				if (concept.getId().equals(targetConcept.getId()) || concept.getName().equals(targetConcept.getName())
						|| concept.eClass().equals(targetConcept.eClass())) {
					return true;
				}
			}

			return false;
		}
	}
}
