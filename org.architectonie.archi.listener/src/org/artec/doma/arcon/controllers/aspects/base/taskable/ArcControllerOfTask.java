package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.util.NoSuchElementException;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.eclipse.jface.action.Action;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.impl.ArchimateConcept;

public class ArcControllerOfTask {

	// Constantes pour les propriétés mappées sur ITask
	static Log LOGGER = ArcPluginLogger.getLogger(ArcControllerOfTask.class);

	/**
	 * 
	 * @param archiElement
	 * @param dmo
	 * @return
	 */
	public static ArcTask createArcon(IArchimateElement archiElement, IDiagramModelArchimateObject dmo) {
		ArcTask lightArcon = updateArconView(archiElement, dmo);
	
		lightArcon.setArobasedProperty(ArcTask.PROPERTY_TASK_WORK_POINTS, "30");
		lightArcon.setArobasedProperty(ArcTask.PROPERTY_TASK_IMPACT_POINTS, "30");
	
		ArcTask.forceLabelExpression(dmo);
	
		return (ArcTask) lightArcon;
	}

	/**
	 * FEAT_0016_2 - Toutes Entités (Features... ...) aussi potentiellement des
	 * Taches - Aspectualisation
	 * 
	 * @param concept
	 * @param dmao
	 * @return
	 */
	public static ArcTask updateArconView(IArchimateConcept concept, IDiagramModelArchimateComponent dmac) {
		ArcTask lightArcon = new ArcTask(concept);
		if (lightArcon.getProperty(ArcTask.PROPERTY_TASK_LABEL) == null
				|| lightArcon.getProperty(ArcTask.PROPERTY_TASK_LABEL).isEmpty()) {
			lightArcon.setArobasedProperty(ArcTask.PROPERTY_TASK_LABEL, concept.getName());
		}
	
		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			// dmao.setFillColor("#16BB2B");
			ArcTask.forceLabelExpression(dmao);
			// dmao.setFillColor("#A55BF0");
			dmao.setLineColor("#441A6E");
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(3);
	
			// feedback_on__execute_one_observation(dmao, lightArcon);
		}
		return lightArcon;
	}
	
	// --- Action pour rafraîchir UNIQUEMENT le DMO sélectionné ---
	static public class CompletingTaskAction extends Action {
		IDiagramModelArchimateComponent selectedComponent;

		public CompletingTaskAction(IDiagramModelArchimateComponent selected) {
			setText("Completing Selected Task");
			selectedComponent = selected;

		}

		@Override
		public void run() {
			if (selectedComponent != null) {
				LOGGER.info("Auto-Completion of " + selectedComponent.getName());
				ArcTask.setArobasedProperty(selectedComponent.getArchimateConcept(), ArcTask.PROPERTY_TASK_COMPLETED, "100%");
				ArcControllerOfTask.updateArconView(selectedComponent.getArchimateConcept(), selectedComponent);
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour le rafraîchissement");
			}
		}
	}


	/**
	 * Search a ArcTask from Name (date + user id) in the model, then use the
	 * Journey
	 * 
	 * @FEAT_0013_2 - Recherche avant Creation de la 'Journey' Courante
	 * 
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcTask search_find_or_createArcon(IArchimateModel currentModel, String name_but_also_identity,
			IArchimateElement archiElement, IDiagramModelArchimateObject dmo) {
	
		ArchimateConcept archConcept;
		try {
			archConcept = ArcArchimateModelUtils.find_unique_ArchiConcept_ByName(currentModel, name_but_also_identity);
		} catch (NoSuchElementException ex) {
			archConcept = null;
		}
	
		if (archConcept != null) {
			org.artec.doma.arcon.aspects.base.taskable.ArcTask lightArcon = updateArconView((IArchimateElement) archConcept, dmo);
			return lightArcon;
	
		} else
			return createArcon(archiElement, dmo);
	
	}

}
