package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.util.NoSuchElementException;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.aspects.base.taskable.ArcTaskEventControl;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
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
		// E6 (pattern E4, calqué ArcControllerOfJourney.createArcon) : CRÉATION EXPLICITE.
		// Le constructeur ArcTask est désormais sans effet de bord ; le nommage
		// automatique est posé ici, délibérément, AVANT le label par défaut (qui doit
		// copier le nom final, comme historiquement où le renommage avait lieu dans
		// le constructeur au sein d'updateArconView).
		ArcTask lightArcon = new ArcTask(archiElement);
		lightArcon.change_or_update_form_from_arcType();
		applyTaskPresentation(lightArcon, archiElement, dmo);
	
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
		// E6 : réouverture SANS renommage — le constructeur ArcTask est sans effet de
		// bord (pattern E4) ; un wrap préserve désormais le renommage utilisateur fait
		// dans le panel Properties standard.
		ArcTask lightArcon = new ArcTask(concept);
		applyTaskPresentation(lightArcon, concept, dmac);
		return lightArcon;
	}

	/**
	 * E6 — Présentation Taskable commune (label par défaut + décor DMO), extraite pour
	 * être partagée entre {@link #createArcon} (après le nommage explicite) et
	 * {@link #updateArconView} (réouverture sans renommage).
	 */
	private static void applyTaskPresentation(ArcTask lightArcon, IArchimateConcept concept,
			IDiagramModelArchimateComponent dmac) {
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
	}

	/**
	 * Étape 2.2 : applique la présentation propre au sous-type Taskable détecté.
	 * Le même dispatch est utilisé par le décorateur de profil et par l'action de
	 * complétion, afin qu'une Journey ou un TaskEvent ne soit jamais repeint comme
	 * une ArcTask générique.
	 *
	 * @return true si un sous-type Taskable a été pris en charge
	 */
	public static boolean updateTaskableArconView(IArchimateConcept concept,
			IDiagramModelArchimateComponent dmac) {
		if (concept == null) {
			return false;
		}
		Class<?> taskHandler = IArcTaskAble.isAbleViaSubArcType(concept);
		if (taskHandler == null) {
			return false;
		}

		if (taskHandler == ArcJourney.class) {
			if (concept instanceof IArchimateElement element
					&& dmac instanceof IDiagramModelArchimateObject dmo) {
				ArcControllerOfJourney.updateArconView(element, dmo);
				return true;
			}
			return false;
		}

		// ArcTaskEvent n'a pas encore de contrôleur dédié (point 1.4) : sa
		// présentation historique est reprise de ArcArchiDiagramModelFactory.
		if (concept instanceof ArcTaskEvent
				|| IArcTaskAble.hasProfile(concept, IArcTaskAble.PROFILE_ARC_TASK_EVENT)) {
			if (dmac instanceof IDiagramModelArchimateObject dmo) {
				// Lot 4F : TaskEvent hérite du label Expression de Task (conditionnel dynamique).
				ArcTaskEventControl.forceLabelExpression(dmo);
				dmo.setFillColor("#A55BF0");
				dmo.setLineColor("#441A6E");
				dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
				dmo.setLineWidth(3);
			}
			return true;
		}

		if (taskHandler == ArcTask.class) {
			updateArconView(concept, dmac);
			return true;
		}
		return false;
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
				ArcControllerOfTask.updateTaskableArconView(selectedComponent.getArchimateConcept(), selectedComponent);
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
