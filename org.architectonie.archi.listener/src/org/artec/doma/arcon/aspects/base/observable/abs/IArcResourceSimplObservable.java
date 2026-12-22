package org.artec.doma.arcon.aspects.base.observable.abs;




import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IDiagramModelArchimateObject;

public interface IArcResourceSimplObservable extends IArcResourceAble {

    /** Nom court de l'aspect, porté par l'interface, utilisé pour le menu activateur "as Observable ...". */
    public static final String  ASPECT_NAME = "Observable";

    /** Libellé du menu d'actions de l'aspect, porté par l'interface : "as @ Observable @". */
    public static final String  ASPECT_SIMPLE_OBSERVABLE = "as @ Observable @";

    /** Préfixe des clés de properties de l'aspect (marqueur "@obs", ex. "@obs.uri"). */
    public static final String  ASPECT_OBS_PREFIX = "@obs";
	
    public static final String PROPERTY_LAST_OBSERVATION_DATE = "Obs.update";    
	public static final String PROPERTY_OPTIONAL_PRESSURE_DELAY = "Obs.pressure.delay";
	public static final String PROPERTY_LAST_OBSERVATION_STATUS = "Obs.status";
	
    public static final String PROPERTY_OBSERVED_URI = "@obs.uri";   
    public static final String PROPERTY_OTHERWISE_URI = "uri";

	public static final String DEFAULT_OBSERVATION_URI = "@uri";  
    
    /**
     * Indique si cet artefact souhaite être observé.
     */
    boolean wantsToBeObserved();
    
	public static Class isAbleViaSubArcType(Object entity) {
		return isObservableViaSubArcType(entity);
	}
	
    /**
     * FEAT_016_1.1 -  Toute entité est potentiellement en Observation sur un Element externe.
     * @param entity
     * @return null if no class can handle the Obesrbaility
     */
    @SuppressWarnings("rawtypes")
	public static Class isObservableViaSubArcType(Object entity) {
    	if (entity==null) {
    		throw new IllegalStateException("Arc - Attempt to test  Observability on a Null entity...");
    	}
    	else {
    		if (entity instanceof IArcResourceSimplObservable obs) {
    			if (obs.wantsToBeObserved()) {
    				return IArcResourceSimplObservable.class;
    			}
    			else return null;
    		}
    		else if (entity instanceof IArchimateConcept concept) {
    			boolean isSimplyObservable = ArcSimplObservedFileArtefact.isSimpleObservable(concept);
    			if (isSimplyObservable) {
    				return ArcSimplObservedFileArtefact.class;
    				// ArcSimplObservedFileArtefact simple = ArcSimplObservedFileArtefact.createArcon(concept,dmo);
    			}
    			else return null;
    		}
    		else if (entity instanceof IDiagramModelArchimateObject dmo) {
    			IArchimateConcept concept = dmo.getArchimateConcept();
    			boolean isSimplyObservable = ArcSimplObservedFileArtefact.isSimpleObservable(concept);
    			if (isSimplyObservable) {
    				return ArcSimplObservedFileArtefact.class;
    				// ArcSimplObservedFileArtefact simple = ArcSimplObservedFileArtefact.createArcon(concept,dmo);
    			}
    			else return null;
    			
    		}
    		else return null;
    	}
    }
}
