package org.artec.doma.arcon.aaa.one;


import org.artec.doma.arcon.IArcAbstractOn;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.base.ArcArconUtils;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.impl.EClassImpl;
import org.soe.accroc.Date;
import org.soe.accroc.IAccrocheur;
import org.soe.accroc.IProject;
import org.soe.accroc.IntervalleDate;
import org.soe.accroc.PointsImpact;
import org.soe.accroc.PointsTravail;
import org.soe.tasking.ITask;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;

import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ImplementationEvent;

/**
 * FEAT_003_0.1 - Arcon de TaskEvent ArcTaskEvent
 * 
 * depuis: FEAT_003_0 - Pattern d'Heritage directe depuis le Model Archi
 * 
 */
public class ArcTaskEvent extends ImplementationEvent
		implements IArchimateElement, IArcAbstractOn, ITask, IArcLightOn, IArcTaskAble {

	// Constantes pour les propriétés mappées sur ITask

	public static final String PROPERTY_TASK_PROJECT = "task.Project";
	public static final String PROPERTY_TASK_SERVICE = "task.Service";
	public static final String PROPERTY_TASK_LABEL = "task.Label";
	public static final String PROPERTY_TASK_DETAILS = "task.Details";

	/**
	 * Synchronise les propriétés spécifiques à ITask entre une source et une cible.
	 *
	 * @param source L'objet source implémentant ITask.
	 * @param target L'objet cible sur lequel synchroniser les propriétés.
	 */
	public void registryAndSynchronizeProperties(IProperties concept) {
		ArcArconUtils.synchronizeProperties(this, concept);
	}

	// Classe EMF statique pour différencier ArcTaskEvent
	private static final EClass ARC_TASK_EVENT_ECLASS = new EClassImpl() {
		{
			setName("ArcTaskEvent");
		}
	};
	private static final String ARC_PRIMARY_PROFILE_NAME = "arc.ArcTaskEvent";

	// Attribut embarqué
	private ITask task;

	@Override
	protected EClass eStaticClass() {
		return ARC_TASK_EVENT_ECLASS;
	}

	public ArcTaskEvent() {
		super();
		initializeProperties();
	}

	// Méthode pour initialiser les propriétés
	private void initializeProperties() {
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_COMPLETED, "false");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_DATE, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_WORK_POINTS, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_IMPACT_POINTS, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_INTERVAL, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_PROJECT, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_SERVICE, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_LABEL, "");
		IArcAbstractOn.addProperty(this, PROPERTY_TASK_DETAILS, "");
	}

	// Getter/Setter pour l'attribut ITask embarqué
	public ITask getTask() {
		return this.task;
	}

	public void setTask(ITask task) {
		this.task = task;
		if (task != null) {
			// Mise à jour des propriétés Archi à partir de la tâche
			setTaskCompleted(task.isCompleted());
			setTaskDate(task.getDate() != null ? task.getDate().toString() : "");
			setTaskWorkPoints(task.getWorkPoints() != null ? task.getWorkPoints().toString() : "");
			setTaskImpactPoints(task.getImpactPoints() != null ? task.getImpactPoints().toString() : "");
			setTaskInterval(task.getIntervalleDate() != null ? task.getIntervalleDate().toString() : "");
			setTaskProject(task.getProjet() != null ? task.getProjet().getValeurCanonique() : "");
			setTaskService(task.getService());
			setTaskLabel(task.getLabel());
			setTaskDetails(task.getDetails());
		}
	}

	// Implémentation des méthodes de ITask
	@Override
	public boolean isCompleted() {
		return task != null ? task.isCompleted() : isTaskCompleted();
	}

	@Override
	public Date getDate() {
		return task != null ? task.getDate() : new Date(getTaskDate());
	}

	@Override
	public PointsTravail getWorkPoints() {
		return task != null ? task.getWorkPoints() : PointsTravail.fromString(getTaskWorkPoints());
	}

	@Override
	public PointsImpact getImpactPoints() {
		return task != null ? task.getImpactPoints() : (PointsImpact) IAccrocheur.fromString(getTaskImpactPoints());
	}

	@Override
	public IntervalleDate getIntervalleDate() {
		return task != null ? task.getIntervalleDate() : (IntervalleDate) IAccrocheur.fromString(getTaskInterval());
	}

	@Override
	public IProject getProjet() {
		return task != null ? task.getProjet() : (IProject) IAccrocheur.fromString(getTaskWorkPoints());
	}

	@Override
	public String getService() {
		return task != null ? task.getService() : getTaskService();
	}

	@Override
	public String getLabel() {
		return task != null ? task.getLabel() : getTaskLabel();
	}

	@Override
	public String getDetails() {
		return task != null ? task.getDetails() : getTaskDetails();
	}

	@Override
	public String toStringMD() {
		return task != null ? task.toStringMD() : "";
	}

	@Override
	public String toStringYAML() {
		return task != null ? task.toStringYAML() : "";
	}

	// Getters/Setters pour les propriétés Archi (mapping des attributs de ITask)
	public boolean isTaskCompleted() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_COMPLETED);
		return prop != null ? Boolean.parseBoolean(prop.getValue()) : false;
	}

	public void setTaskCompleted(boolean completed) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_COMPLETED);
		if (prop != null) {
			prop.setValue(Boolean.toString(completed));
		}
	}

	public String getTaskDate() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_DATE);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskDate(String date) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_DATE);
		if (prop != null) {
			prop.setValue(date);
		}
	}

	public String getTaskWorkPoints() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_WORK_POINTS);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskWorkPoints(String workPoints) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_WORK_POINTS);
		if (prop != null) {
			prop.setValue(workPoints);
		}
	}

	public String getTaskImpactPoints() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_IMPACT_POINTS);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskImpactPoints(String impactPoints) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_IMPACT_POINTS);
		if (prop != null) {
			prop.setValue(impactPoints);
		}
	}

	public String getTaskInterval() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_INTERVAL);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskInterval(String interval) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_INTERVAL);
		if (prop != null) {
			prop.setValue(interval);
		}
	}

	public String getTaskProject() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_PROJECT);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskProject(String project) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_PROJECT);
		if (prop != null) {
			prop.setValue(project);
		}
	}

	public String getTaskService() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_SERVICE);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskService(String service) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_SERVICE);
		if (prop != null) {
			prop.setValue(service);
		}
	}

	public String getTaskLabel() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_LABEL);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskLabel(String label) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_LABEL);
		if (prop != null) {
			prop.setValue(label);
		}
	}

	public String getTaskDetails() {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_DETAILS);
		return prop != null ? prop.getValue() : "";
	}

	public void setTaskDetails(String details) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_DETAILS);
		if (prop != null) {
			prop.setValue(details);
		}
	}

	@Override
	public String getName() {
		String name = super.getName();
		if (name == null || name.isEmpty()) {
			String label = getTaskLabel();
			return !label.isEmpty() ? "Task Event: " + label : "Task Event";
		}
		return name;
	}

	@Override
	public String getType() {
		return "ArcTaskEvent";
	}

	@Override
	public IProfile createArcOnPrimaryProfile() {
		IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
		profile.setName(ARC_PRIMARY_PROFILE_NAME);
		String conceptType1 = IArchimatePackage.eINSTANCE.getImplementationEvent().getName();
		profile.setConceptType(conceptType1);
		return profile;
	}

	@Override
	public void addProperty(String key, String defaultValue) {
		IArcAbstractOn.addProperty(this, key, defaultValue);

	}

	@Override
	public void setProperty(String propertyId, String propertyValue) {
		IArcAbstractOn.addProperty(this, propertyId, propertyValue);

	}

	public static String buildActivityInline() {
		return " - [{@Todo}] [{working}.w.pts] [{impact}.pts] - X ";
	}

}