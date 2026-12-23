package org.artec.doma.arcon.impl;

import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.IArcFactory;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.entities.ArcFeature;
import org.artec.doma.arcon.impl.profile.ProfileChangeHandler;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.EcoreFactory;
import org.eclipse.emf.ecore.impl.EPackageImpl;
import org.eclipse.emf.ecore.util.EContentAdapter;

import com.archimatetool.canvas.model.ICanvasPackage;
import com.archimatetool.canvas.model.impl.CanvasPackage;
import com.archimatetool.model.IApplicationFunction;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IArtifact;
import com.archimatetool.model.IImplementationEvent;
import com.archimatetool.model.ITechnologyProcess;
import com.archimatetool.model.IWorkPackage;
import com.archimatetool.model.impl.ArchimatePackage;

public class ArcPackageImpl extends EPackageImpl implements IArcPackage {

	/**
	 * Creates an instance of the model <b>Package</b>, registered with
	 * {@link org.eclipse.emf.ecore.EPackage.Registry EPackage.Registry} by the
	 * package package URI value.
	 * <p>
	 * Note: the correct way to create the package is via the static factory method
	 * {@link #init init()}, which also performs initialization of the package, or
	 * returns the registered package, if one already exists. <!-- begin-user-doc
	 * --> <!-- end-user-doc -->
	 * 
	 * @see org.eclipse.emf.ecore.EPackage.Registry
	 * @see com.archimatetool.canvas.model.ICanvasPackage#eNS_URI
	 * @see #init()
	 * @generated
	 */
	protected ArcPackageImpl() {
		super(eNS_URI, IArcFactory.eINSTANCE);
	}

	/**
	 * <!-- begin-user-doc --> <!-- end-user-doc -->
	 * 
	 * @generated
	 */
	private static boolean isInited = false;

	/**
	 * Creates, registers, and initializes the <b>Package</b> for this model, and
	 * for any others upon which it depends.
	 *
	 * <p>
	 * This method is used to initialize {@link ICanvasPackage#eINSTANCE} when that
	 * field is accessed. Clients should not invoke it directly. Instead, they
	 * should simply access that field to obtain the package. <!-- begin-user-doc
	 * --> <!-- end-user-doc -->
	 * 
	 * @see #eNS_URI
	 * @see #createPackageContents()
	 * @see #initializePackageContents()
	 * @generated
	 */
	public static IArcPackage init() {
		if (isInited)
			return (IArcPackage) EPackage.Registry.INSTANCE.getEPackage(IArcPackage.eNS_URI);

		if (eINSTANCE.isInitialized()) {
			return eINSTANCE;
		}
		// Obtain or create and register package
		Object registeredCanvasPackage = EPackage.Registry.INSTANCE.get(eNS_URI);
		eINSTANCE = registeredCanvasPackage instanceof CanvasPackage ? (ArcPackageImpl) registeredCanvasPackage
				: new ArcPackageImpl();

		// Initialize simple dependencies
		// IArcPackage.eINSTANCE.eClass();

		// Initialisation du package
		eINSTANCE.setName("arcon");
		eINSTANCE.setNsPrefix("arcon");
		eINSTANCE.setNsURI(IArcPackage.eNS_URI);

		// Initialisation de la EClass pour ArcJiraEvent
		eINSTANCE.initializePackageContents();

		// Initialize created meta-data
		eINSTANCE.initializePackageContents();

		// Mark meta-data to indicate it can't be changed
		eINSTANCE.freeze();
		isInited = true;
		// Update the registry and return the package
		EPackage.Registry.INSTANCE.put(IArcPackage.eNS_URI, eINSTANCE);
		return eINSTANCE;
	}

	// Instance unique
	private static ArcPackageImpl eINSTANCE = new ArcPackageImpl();

	// EClass pour ArcJiraEvent
	private EClass arcAgileFeatureEClass = null;
	private EClass arcJiraEventEClass = null;
	private EClass arcTaskEventEClass = null;
	private EClass arcProjectEClass = null;
	private EClass arcFileArtefact = null;
	private EClass archimateModelEClass = null;
	private EClass arcSimplObservedFileArtefact = null;
	private EClass arcSimplePeriObservedArtefact = null;
	private EClass arcTechnicalProcessCmdEClass = null;

	// @FEAT_0013 - Support des 'Journey'
	private EClass arcJourneyCmdEClass = null;

	// @FEAT_0013_2 - Support des 'Journey'
	private EClass arcUniqqeJourneyNowCmdEClass = null;

	private EClass arcTaskCmdEClass = null;

	/**
	 * 
	 * marquer la EClass elle-même avec un attribut ou une métadonnée que seul nous
	 * utiliserons, sans perturber le système existant. Ensuite, utiliser ce
	 * marqueur sur les instances (EObject) si nécessaire.
	 * 
	 * 
	 * 
	 */
	private void initializePackageContents() {

		if (arcAgileFeatureEClass == null) {
			arcAgileFeatureEClass = createArcEClass(ArcFeature.ARC_TYPE__ID, IApplicationFunction.class,
					ArcFeature.ARC_TYPE);
			arcAgileFeatureEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getApplicationElement());
			arcAgileFeatureEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getBehaviorElement());
			markEClass(arcAgileFeatureEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcFeature.ARC_TYPE);
			markEClass(arcAgileFeatureEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, "Agile Feature");

		}

		if (arcJiraEventEClass == null) {
			arcJiraEventEClass = createArcEClass(IArcPackage.ARC_TYPE__JIRA_EVENT_ID, IImplementationEvent.class,
					IArcPackage.ARC_TYPE__JIRA_EVENT);
			arcJiraEventEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			markEClass(arcJiraEventEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
					ARC_TYPE__JIRA_EVENT);
			markEClass(arcJiraEventEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME,
					ARC_TYPE__JIRA_EVENT__DEFAULT_NAME);
		}

		if (arcTaskEventEClass == null) {
			arcTaskEventEClass = createArcEClass(IArcPackage.ARC_TYPE__TASK_EVENT__ID, IImplementationEvent.class,
					IArcPackage.ARC_TYPE__TASK_EVENT);

			arcTaskEventEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			markEClass(arcTaskEventEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
					ARC_TYPE__TASK_EVENT);
			markEClass(arcJiraEventEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME,
					"[ ] [.wpts] @Todo");
		}

		if (arcProjectEClass == null) {
			// Récupère la EClass
			arcProjectEClass = createArcEClass(IArcPackage.ARC_TYPE__PROJECT_WP__ID, IWorkPackage.class,
					IArcPackage.ARC_TYPE__PROJECT_WP);

			arcProjectEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			arcProjectEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getBehaviorElement());
			markEClass(arcProjectEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
					ARC_TYPE__PROJECT_WP);
			markEClass(arcJiraEventEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME,
					"P_xxx - ");
		}

		if (arcFileArtefact == null) {
			// Récupère la EClass
			arcFileArtefact = createArcEClass(ArcFileArterfact.ARC_TYPE__ID, IArtifact.class,
					ArcFileArterfact.ARC_TYPE);

			arcFileArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getArtifact());
			arcFileArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getPhysicalElement());
			markEClass(arcFileArtefact, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
					ArcFileArterfact.ARC_TYPE);
			markEClass(arcFileArtefact, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME,
					"File");
		}

		if (arcSimplObservedFileArtefact == null) {
			arcSimplObservedFileArtefact = createArcEClass(ArcFileArterfact.ARC_TYPE__ID, IArtifact.class,
					ArcFileArterfact.ARC_TYPE);

			arcSimplObservedFileArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getArtifact());
			arcSimplObservedFileArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getPhysicalElement());
			markEClass(arcSimplObservedFileArtefact, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcSimplObservedFileArtefact.ARC_TYPE);
			markEClass(arcSimplObservedFileArtefact, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, "Observed File");

		}

		if (arcSimplePeriObservedArtefact == null) {
			arcSimplePeriObservedArtefact = createArcEClass(ArcFileArterfact.ARC_TYPE__ID, IArtifact.class,
					ArcFileArterfact.ARC_TYPE);

			arcSimplePeriObservedArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getArtifact());
			arcSimplePeriObservedArtefact.getESuperTypes().add(ArchimatePackage.eINSTANCE.getPhysicalElement());
			markEClass(arcSimplePeriObservedArtefact, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcSimplePeriObservedFileArtefact.ARC_TYPE);
			markEClass(arcSimplePeriObservedArtefact, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, "Periodic Observed File");

		}

		if (arcTechnicalProcessCmdEClass == null) {
			arcTechnicalProcessCmdEClass = createArcEClass(ArcTechnicalProcess.ARC_TYPE__ID, ITechnologyProcess.class,
					ArcTechnicalProcess.ARC_TYPE);

			arcTechnicalProcessCmdEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getTechnologyElement());
			arcTechnicalProcessCmdEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getBehaviorElement());
			markEClass(arcTechnicalProcessCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcTechnicalProcess.ARC_TYPE);
			markEClass(arcTechnicalProcessCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, "Technical Cmd");

		}

		// @FEAT_0013_1 - Support des 'Journey'
		if (arcJourneyCmdEClass == null) {
			arcJourneyCmdEClass = createArcEClass(ArcJourney.ARC_TYPE__ID, IImplementationEvent.class,
					ArcJourney.ARC_TYPE);

			arcJourneyCmdEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			
			
			markEClass(arcJourneyCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcJourney.ARC_TYPE);
			markEClass(arcJourneyCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, ArcJourney.DEFAULT_NAME);

		}
		
		// @FEAT_0013_2 - Support des 'Journey' Now !
		if (arcUniqqeJourneyNowCmdEClass == null) {
			arcUniqqeJourneyNowCmdEClass = createArcEClass(ArcJourney.ARC_TYPE__ID, IImplementationEvent.class,
					ArcJourney.ARC_SUBTYPE_UNIQ_DAILY_JOURNEY);

			arcUniqqeJourneyNowCmdEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			
			
			markEClass(arcUniqqeJourneyNowCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcJourney.ARC_SUBTYPE_UNIQ_DAILY_JOURNEY);
			markEClass(arcUniqqeJourneyNowCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, ArcJourney.DEFAULT_NAME);

		}
		
		// @FEAT_0016_2 - Support des 'Journey' Now !
		if (arcTaskCmdEClass == null) {
			arcTaskCmdEClass = createArcEClass(ArcTask.ARC_TYPE__ID, IImplementationEvent.class,
					ArcTask.ARC_TYPE);

			arcTaskCmdEClass.getESuperTypes().add(ArchimatePackage.eINSTANCE.getImplementationMigrationElement());
			
			
			markEClass(arcTaskCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, ArcTask.ARC_TYPE);
			markEClass(arcTaskCmdEClass, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME, ArcTask.DEFAULT_NAME);

		}
		
		ProfileChangeHandler.INSTANCE.startListening();

	}

	/**
	 * 
	 */
	public EClass createArcEClass(int id, Class<?> instanceClass, String name) {
		// Récupère la EClass

		EClass eClass = createEClass(id); // ArchimatePackage.eINSTANCE.getImplementationEvent();

		initEClass(eClass, instanceClass, name, !IS_ABSTRACT, // $NON-NLS-1$
				!IS_INTERFACE, IS_GENERATED_INSTANCE_CLASS);

		return eClass;
	}

//	protected EClass createEClass(int id) {
//		EClassImpl c = (EClassImpl) ecoreFactory.createEClass();
//		c.setClassifierID(id);
//		getEClassifiers().add(c);
//		return c;
//	}
//
//	protected EClass initEClass(EClass c, Class<?> instanceClass, String name, boolean isAbstract, boolean isInterface,
//			boolean isGenerated) {
//		initEClassifier(c, ecorePackage.getEClass(), instanceClass, name, isGenerated);
//		c.setAbstract(isAbstract);
//		c.setInterface(isInterface);
//		return c;
//	}
//
//	private void initEClassifier(EClassifier o, EClass metaObject, Class<?> instanceClass, String name,
//			boolean isGenerated) {
//		o.setName(name);
//		if (instanceClass != null) {
//			o.setInstanceClass(instanceClass);
//		}
//		if (isGenerated) {
//			setGeneratedClassName(o);
//		}
//	}

	private boolean isInitialized() {
		return arcJiraEventEClass != null;
	}

	@Override
	public EClass getArcJiraEvent() {
		return arcJiraEventEClass;
	}

	@Override
	public EClass getArcTaskEvent() {

		return arcTaskEventEClass;
	}

	@Override
	public EClass getArcFileArtefact() {
		return arcFileArtefact;
	}

	@Override
	public EClass getArcProjectWorkPackage() {
		// Marquer la EClass (sans doublon)
		markEClass(arcProjectEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
				ARC_TYPE__PROJECT_WP);
		return arcProjectEClass;
	}

	/**
	 * Ajoute une EAnnotation à une EClass si elle n'existe pas déjà.
	 * 
	 * @param eClass        La EClass à marquer.
	 * @param annotationURI L'URI unique de l'annotation (ex:
	 *                      "http://mon.domaine/marqueur").
	 * @param key           La clé de la paire clé-valeur (ex: "value").
	 * @param value         La valeur associée à la clé (ex: "DEFAULT_MARKER").
	 */
	public void markEClass(EClass eClass, String annotationURI, String key, String value) {
		// Vérifier si l'annotation existe déjà
		EAnnotation existingAnnotation = eClass.getEAnnotation(annotationURI);

		if (existingAnnotation == null) {
			// Créer une nouvelle annotation
			EAnnotation markerAnnotation = EcoreFactory.eINSTANCE.createEAnnotation();
			markerAnnotation.setSource(annotationURI);
			markerAnnotation.getDetails().put(key, value);

			// Ajouter l'annotation à la EClass
			eClass.getEAnnotations().add(markerAnnotation);
		} else {
			// Mettre à jour la valeur si nécessaire
			existingAnnotation.getDetails().put(key, value);
		}
	}

	/**
	 * Récupère la valeur d'une annotation sur une EClass.
	 * 
	 * @param eClass        La EClass à inspecter.
	 * @param annotationURI L'URI de l'annotation (ex:
	 *                      "http://mon.domaine/marqueur").
	 * @param key           La clé de la paire clé-valeur (ex: "value").
	 * @return La valeur associée à la clé, ou null si l'annotation ou la clé
	 *         n'existe pas.
	 */
	public static String getEClassMarker(EClass eClass, String annotationURI, String key) {
		EAnnotation annotation = eClass.getEAnnotation(annotationURI);
		if (annotation != null) {
			return annotation.getDetails().get(key);
		}
		return null;
	}

	/**
	 * Récupère la valeur d'une Arc annotation sur une EClass.
	 * 
	 * @param eClass        La EClass à inspecter.
	 * @param annotationURI L'URI de l'annotation (ex:
	 *                      "http://mon.domaine/marqueur").
	 * @param key           La clé de la paire clé-valeur (ex: "value").
	 * @return La valeur associée à la clé, ou null si l'annotation ou la clé
	 *         n'existe pas.
	 */
	public String getArcEClassMarker(EClass eClass, String key) {
		EAnnotation annotation = eClass.getEAnnotation(IArcPackage.ARC__ARCHI_OVER__NAMESPACE);
		if (annotation != null) {
			return annotation.getDetails().get(key);
		}
		return null;
	}

	public void markEObject(EClass template, EObject eObject, IArcLightOn arcon) throws ArcAdaptationException {
		// 3. Lire le marqueur de la EClass depuis l'instance
		String defaultMarker = getEClassMarker(template, IArcPackage.ARC__ARCHI_OVER__NAMESPACE,
				IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE);

		// 4. Attacher un Adapter à l'instance pour stocker une valeur spécifique
		// (optionnel)
		if (defaultMarker != null) {
			MarkerAdapter adapter = new ArcArchiEntityAdapter(defaultMarker, arcon);
			markEObject(eObject, adapter);
		}
	}

	public void markEObject(EObject eObject, MarkerAdapter arcon) throws ArcAdaptationException {
		if (arcon != null) {
			eObject.eAdapters().add(arcon);
		} else
			throw new ArcAdaptationException();
	}

	/**
	 * @deprected
	 */
	public class MarkerEContentAdapter extends EContentAdapter {
		private EClass targetEClass;
		private String annotationURI;
		private String markerKey;

		public MarkerEContentAdapter(EClass targetEClass, String annotationURI, String markerKey) {
			this.targetEClass = targetEClass;
			this.annotationURI = annotationURI;
			this.markerKey = markerKey;
		}

		@Override
		public void notifyChanged(Notification notification) {
			super.notifyChanged(notification);

			// Vérifier si l'événement est une création d'objet
			if (notification.getEventType() == Notification.ADD) {
				Object newObject = notification.getNewValue();
				if (newObject instanceof EObject) {
					EObject eObject = (EObject) newObject;

					// Vérifier si l'objet est une instance de la EClass cible
					if (targetEClass.isInstance(eObject)) {
						// Lire le marqueur depuis la EClass
						String markerValue = getEClassMarker(eObject.eClass(), annotationURI, markerKey);

						// Si un marqueur est défini, attacher un MarkerAdapter
						if (markerValue != null) {
							MarkerAdapter adapter = new MarkerAdapter(markerValue);
							eObject.eAdapters().add(adapter);
						}
					}
				}
			}
		}
	}

	public EClass getArchimateModel() {
		if (archimateModelEClass == null) {
			archimateModelEClass = createEClass(ArcModel.ARC_TYPE__ID);
			createEAttribute(archimateModelEClass, IArchimatePackage.ARCHIMATE_MODEL__PURPOSE);
			createEAttribute(archimateModelEClass, IArchimatePackage.ARCHIMATE_MODEL__FILE);
			createEAttribute(archimateModelEClass, IArchimatePackage.ARCHIMATE_MODEL__VERSION);
			createEReference(archimateModelEClass, IArchimatePackage.ARCHIMATE_MODEL__METADATA);
			createEReference(archimateModelEClass, IArchimatePackage.ARCHIMATE_MODEL__PROFILES);
			archimateModelEClass.getESuperTypes().add(IArchimatePackage.eINSTANCE.getFolderContainer());
			archimateModelEClass.getESuperTypes().add(IArchimatePackage.eINSTANCE.getArchimateModelObject());
			archimateModelEClass.getESuperTypes().add(IArchimatePackage.eINSTANCE.getProperties());

			markEClass(archimateModelEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
					ArcModel.ARC_TYPE);
			markEClass(archimateModelEClass, ARC__ARCHI_OVER__NAMESPACE, ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME,
					"new Arc Model");
		}
		return archimateModelEClass;

	}

	public ArcModel createArcModel() {
		return (ArcModel) getArchimateModel();
	}

	public ArcModel findArcModelById(com.archimatetool.model.IArchimateElement element, String id) {
		// Logique pour trouver un modèle par ID
		return createArcModel();
	}

	@Override
	public EClass getArcSimplObservedFileArtefact() {
		return arcSimplObservedFileArtefact;
	}

	@Override
	public EClass getArcSimplePeriObservedFileArtefact() {
		return arcSimplePeriObservedArtefact;
	}

	@Override
	public EClass getArcAgileFeature() {
		return arcAgileFeatureEClass;
	}

	@Override
	public EClass getArcTechnicalProcessCommand() {
		return arcTechnicalProcessCmdEClass;
	}

	@Override
	// @FEAT_0013 - Support des 'Journey'
	public EClass getArcJourneyCommand() {
		return arcJourneyCmdEClass;
	}
	

	@Override
	public EClass getUniqueArcJourneyNow_EClass() {
		return arcUniqqeJourneyNowCmdEClass;
	}
	
	
    // @FEAT_0016_2 
	public EClass getArcTaskCommand() {
		return arcTaskCmdEClass ;
	}
	
}