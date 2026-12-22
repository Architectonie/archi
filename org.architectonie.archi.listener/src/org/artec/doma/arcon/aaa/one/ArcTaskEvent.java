package org.artec.doma.arcon.aaa.one;


import org.artec.doma.arcon.IArcAbstractOn;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.taskable.ArcTaskEventControl;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.base.ArcArconUtils;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.impl.EClassImpl;
import org.soe.tasking.ITask;
import org.soe.tasking.ITaskEvent;
import org.soe.tasking.Task;
import org.soe.tasking.TaskEvent;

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
		implements IArchimateElement, IArcAbstractOn, ITaskEvent, IArcLightOn, IArcTaskAble {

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

	// Objet historique conservé pour getTask/setTask(ITask), et sa vue spécialisée stable.
	private ITask task;
	private ITaskEvent taskEvent;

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
		this.taskEvent = adaptTaskEvent(task);
		if (task != null) {
			// Mise à jour des propriétés Archi à partir de la tâche
			// (contrat ITask à getters String — adapté au plan Task T1/T2, 2026-12-19)
			setTaskCompleted(task.isCompleted());
			setTaskDate(task.getDate() != null ? task.getDate() : "");
			setTaskWorkPoints(task.getWorkPoints() != null ? task.getWorkPoints() : "");
			setTaskImpactPoints(task.getImpactPoints() != null ? task.getImpactPoints() : "");
			setTaskInterval(task.getInterval() != null ? task.getInterval() : "");
			setTaskProject(task.getProject() != null ? task.getProject() : "");
			setTaskService(task.getService());
			setTaskLabel(task.getLabel());
			setTaskDetails(task.getDetails());
		}
	}

	/**
	 * Vue {@link ITaskEvent} de cet élément Archi. Avec une task embarquée, la
	 * vue est stable et délègue à cette source : directement si elle est déjà une
	 * {@code ITaskEvent}, via un adaptateur sinon. Sans task embarquée, chaque
	 * appel retourne un nouvel instantané {@link TaskEvent} detached construit
	 * depuis les propriétés ; sa mutation n'est pas propagée et son identité ne
	 * doit pas servir de clé de cache. Le type concret varie selon la source :
	 * les appelants doivent utiliser le contrat {@code ITaskEvent}, sans cast
	 * vers {@code TaskEvent}.
	 *
	 * <p>Comme dans le comportement historique, les setters de propriétés ne
	 * remplacent pas une task embarquée : tant que {@code task != null}, les
	 * getters {@link ITask} lisent cette task. Utiliser {@link #setTask(ITask)} ou
	 * {@link #setTaskEvent(ITaskEvent)} pour changer de source.
	 */
	public ITaskEvent getTaskEvent() {
		return taskEvent != null ? taskEvent : taskFromProperties();
	}

	/** Embarque un TaskEvent et synchronise les propriétés Archi comme setTask. */
	public void setTaskEvent(ITaskEvent taskEvent) {
		setTask(taskEvent);
	}

	@Override
	public boolean hasCadrage() {
		return getTaskEvent().hasCadrage();
	}

	/* Adapte sans copie les anciens appelants ITask, en préservant leur polymorphisme. */
	private static ITaskEvent adaptTaskEvent(ITask source) {
		if (source == null) {
			return null;
		}
		if (source instanceof ITaskEvent) {
			return (ITaskEvent) source;
		}
		return new ITaskEvent() {
			@Override
			public String getLabel() {
				return source.getLabel();
			}

			@Override
			public String getDate() {
				return source.getDate();
			}

			@Override
			public String getCompletion() {
				return source.getCompletion();
			}

			@Override
			public String getWorkPoints() {
				return source.getWorkPoints();
			}

			@Override
			public String getImpactPoints() {
				return source.getImpactPoints();
			}

			@Override
			public String getInterval() {
				return source.getInterval();
			}

			@Override
			public String getProject() {
				return source.getProject();
			}

			@Override
			public String getService() {
				return source.getService();
			}

			@Override
			public String getDetails() {
				return source.getDetails();
			}

			@Override
			public boolean isCompleted() {
				return source.isCompleted();
			}

			@Override
			public String toStringMD() {
				return source.toStringMD();
			}

			@Override
			public String toStringYAML() {
				return source.toStringYAML();
			}

			@Override
			public boolean hasCadrage() {
				String interval = source.getInterval();
				return interval != null && !interval.isBlank();
			}
		};
	}

	// Implémentation des méthodes de ITask (contrat à getters String)
	@Override
	public boolean isCompleted() {
		return taskEvent != null ? taskEvent.isCompleted() : isTaskCompleted();
	}

	@Override
	public String getDate() {
		return taskEvent != null ? taskEvent.getDate() : getTaskDate();
	}

	@Override
	public String getCompletion() {
		return taskEvent != null ? taskEvent.getCompletion() : readCompletionProperty();
	}

	@Override
	public String getWorkPoints() {
		return taskEvent != null ? taskEvent.getWorkPoints() : getTaskWorkPoints();
	}

	@Override
	public String getImpactPoints() {
		return taskEvent != null ? taskEvent.getImpactPoints() : getTaskImpactPoints();
	}

	@Override
	public String getInterval() {
		return taskEvent != null ? taskEvent.getInterval() : getTaskInterval();
	}

	@Override
	public String getProject() {
		// Note : l'ancienne version lisait par erreur getTaskWorkPoints() ici (bug corrigé).
		return taskEvent != null ? taskEvent.getProject() : getTaskProject();
	}

	@Override
	public String getService() {
		return taskEvent != null ? taskEvent.getService() : getTaskService();
	}

	@Override
	public String getLabel() {
		return taskEvent != null ? taskEvent.getLabel() : getTaskLabel();
	}

	@Override
	public String getDetails() {
		return taskEvent != null ? taskEvent.getDetails() : getTaskDetails();
	}

	@Override
	public String toStringMD() {
		return taskEvent != null ? taskEvent.toStringMD() : taskFromProperties().toStringMD();
	}

	@Override
	public String toStringYAML() {
		return taskEvent != null ? taskEvent.toStringYAML() : taskFromProperties().toStringYAML();
	}

	// Lecture canonical/legacy : les clés exactes sont lues sans arobase-enforcement.
	private IProperty findExactProperty(String key) {
		for (IProperty property : getProperties()) {
			if (key.equals(property.getKey())) {
				return property;
			}
		}
		return null;
	}

	private static boolean hasValue(IProperty property) {
		return property != null && property.getValue() != null && !property.getValue().isEmpty();
	}

	/** Une valeur canonique non vide gagne ; sinon la forme non arobée est lue. */
	private String readTaskProperty(String key) {
		IProperty canonical = findExactProperty(
				ArcLightArcOnArchiElement.getOrEnforceArobaseName(key));
		if (hasValue(canonical)) {
			return canonical.getValue();
		}
		IProperty legacy = findExactProperty(key);
		if (hasValue(legacy)) {
			return legacy.getValue();
		}
		if (canonical != null && canonical.getValue() != null) {
			return canonical.getValue();
		}
		if (legacy != null && legacy.getValue() != null) {
			return legacy.getValue();
		}
		return "";
	}

	/**
	 * Le constructeur initialise @task.Completion à "false" : cette valeur par
	 * défaut ne doit pas masquer une complétion legacy. Toute autre valeur
	 * canonique non vide, y compris partielle ("80%"), reste prioritaire.
	 */
	private String readCompletionProperty() {
		IProperty canonical = findExactProperty(
				ArcLightArcOnArchiElement.getOrEnforceArobaseName(PROPERTY_TASK_COMPLETED));
		if (hasValue(canonical) && !"false".equalsIgnoreCase(canonical.getValue().trim())) {
			return canonical.getValue();
		}
		String legacy = readLegacyCompletionValue();
		if (legacy != null) {
			return legacy;
		}
		return canonical != null && canonical.getValue() != null ? canonical.getValue() : "";
	}

	private String readLegacyCompletionValue() {
		String[] legacyKeys = { PROPERTY_TASK_COMPLETED, Task.PROPERTY_COMPLETION_LEGACY, "task.Completed" };
		for (String key : legacyKeys) {
			IProperty property = findExactProperty(key);
			if (hasValue(property)) {
				return property.getValue();
			}
		}
		return null;
	}

	/** Instantané de rendu créé à chaque appel : les propriétés restent la source. */
	private TaskEvent taskFromProperties() {
		TaskEvent snapshot = new TaskEvent();
		snapshot.setLabel(getTaskLabel());
		snapshot.setDate(getTaskDate());
		snapshot.setCompletion(readCompletionProperty());
		snapshot.setWorkPoints(getTaskWorkPoints());
		snapshot.setImpactPoints(getTaskImpactPoints());
		snapshot.setInterval(getTaskInterval());
		snapshot.setProject(getTaskProject());
		snapshot.setService(getTaskService());
		snapshot.setDetails(getTaskDetails());
		return snapshot;
	}

	// Getters/Setters pour les propriétés Archi (mapping des attributs de ITask)
	public boolean isTaskCompleted() {
		return Task.isCompletedValue(readCompletionProperty());
	}

	public void setTaskCompleted(boolean completed) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_COMPLETED);
		if (prop != null) {
			prop.setValue(Boolean.toString(completed));
		}
	}

	public String getTaskDate() {
		return readTaskProperty(PROPERTY_TASK_DATE);
	}

	public void setTaskDate(String date) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_DATE);
		if (prop != null) {
			prop.setValue(date);
		}
	}

	public String getTaskWorkPoints() {
		return readTaskProperty(PROPERTY_TASK_WORK_POINTS);
	}

	public void setTaskWorkPoints(String workPoints) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_WORK_POINTS);
		if (prop != null) {
			prop.setValue(workPoints);
		}
	}

	public String getTaskImpactPoints() {
		return readTaskProperty(PROPERTY_TASK_IMPACT_POINTS);
	}

	public void setTaskImpactPoints(String impactPoints) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_IMPACT_POINTS);
		if (prop != null) {
			prop.setValue(impactPoints);
		}
	}

	public String getTaskInterval() {
		return readTaskProperty(PROPERTY_TASK_INTERVAL);
	}

	public void setTaskInterval(String interval) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_INTERVAL);
		if (prop != null) {
			prop.setValue(interval);
		}
	}

	public String getTaskProject() {
		return readTaskProperty(PROPERTY_TASK_PROJECT);
	}

	public void setTaskProject(String project) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_PROJECT);
		if (prop != null) {
			prop.setValue(project);
		}
	}

	public String getTaskService() {
		return readTaskProperty(PROPERTY_TASK_SERVICE);
	}

	public void setTaskService(String service) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_SERVICE);
		if (prop != null) {
			prop.setValue(service);
		}
	}

	public String getTaskLabel() {
		return readTaskProperty(PROPERTY_TASK_LABEL);
	}

	public void setTaskLabel(String label) {
		IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_TASK_LABEL);
		if (prop != null) {
			prop.setValue(label);
		}
	}

	public String getTaskDetails() {
		return readTaskProperty(PROPERTY_TASK_DETAILS);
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
		// Lot 4D2 : l'ancienne factory palette reste active jusqu'en 4E ; elle doit
		// déjà déclarer la même icône 16×16 que le nouveau Control.
		profile.setImagePath(ArcTaskEventControl.ICON_ARC_PROFILE.startsWith("img/")
				? "images/" + ArcTaskEventControl.ICON_ARC_PROFILE.substring(4)
				: ArcTaskEventControl.ICON_ARC_PROFILE);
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