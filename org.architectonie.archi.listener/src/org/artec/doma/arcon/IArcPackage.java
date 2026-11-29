package org.artec.doma.arcon;

import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.impl.ArcAdaptationException;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimatePackage;

public interface IArcPackage extends EPackage {
    String eNS_URI = "http://www.artec.org/arcon/1.0";
    String eNAME_ARC_JIRA_EVENT = "ArcJiraEvent";


   
    
   IArcPackage eINSTANCE = org.artec.doma.arcon.impl.ArcPackageImpl.init();
   
   
   public final String DEFAULT_MARKER = "DEFAULT_MARKER";
   public final String ARC__ARCHI_OVER__NAMESPACE = "http://org.arc/archi_over";
   public final String ARC__ARCHI_OVER__MARKER_FIELD__TYPE = "overType";
   public final String ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME = "overName";
   
   /* The meta object id for the '{@link com.archimatetool.model.impl.ImplementationEvent <em>Implementation Event</em>}' class.
   * <!-- begin-user-doc -->
   * <!-- end-user-doc -->
   */
  

  
   public final String ARC_TYPE__JIRA_EVENT = "ArcJiraEvent";
   public final int ARC_TYPE__JIRA_EVENT_ID = IArchimatePackage.IMPLEMENTATION_EVENT; // 74;

   public static final String ARC_TYPE__JIRA_EVENT__DEFAULT_NAME = "JIRA - ";
   
   
   public final String ARC_TYPE__TASK_EVENT = "ArcTaskEvent";
   public final int ARC_TYPE__TASK_EVENT__ID = IArchimatePackage.IMPLEMENTATION_EVENT;

   
   public final String ARC_TYPE__PROJECT_WP = "ArcProjectWorkPackage";
   public final int ARC_TYPE__PROJECT_WP__ID = IArchimatePackage.WORK_PACKAGE; // (* 1000 + 1; // 98001
   
   

   EClass getArcAgileFeature();
   EClass getArcJiraEvent();
   EClass getArcProjectWorkPackage();
   EClass getArcTaskEvent();
   EClass getArcFileArtefact();
   EClass getArcSimplObservedFileArtefact();
   EClass getArcSimplePeriObservedFileArtefact();  
   EClass getArcTechnicalProcessCommand();

   // @FEAT_0013 - Support des 'Journey'
   // @FEAT_0013_1
   EClass getArcJourneyCommand();
   
   // @FEAT_0013_2
   EClass getUniqueArcJourneyNow_EClass();
   
   // @FEAT_0016_2
   EClass getArcTaskCommand();
   
   // Méthode pour créer un ArcModel
   public ArcModel createArcModel();
   public EClass getArchimateModel();   

   // Méthode pour trouver un ArcModel par son ID ou une propriété
   public ArcModel findArcModelById(IArchimateElement element, String id);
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
   public String getArcEClassMarker(EClass eClass, String key);
   
   public void markEObject(EClass template, EObject eObject, IArcLightOn arcon) throws ArcAdaptationException;
   public void markEClass(EClass eClass, String annotationURI, String key, String value);
   




	
   
}