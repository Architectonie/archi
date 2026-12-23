package org.artec.doma.arcon.aspects.base.observable.base;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.ObservationEvent;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.commandable.ArcEnrichedPropertiesMap;
import org.artec.doma.arcon.aspects.commandable.ArcEnrichedProperty;
import org.artec.doma.arcon.aspects.base.commandable.ArcPropertyResolverForArchi;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.scrap.adapter.DatatrackerAdapter;
import org.artec.scrap.engine.JsonPipeline;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.ecore.util.EContentAdapter;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * FEAT_004 - Simple Observability (before Complex one)
 */
public class ArcSimplObservedFileArtefact extends ArcFileArterfact implements IArcResourceSimplObservable {

	static Log LOGGER = ArcPluginLogger.getLogger(ArcSimplObservedFileArtefact.class);
	protected static final String OBSERVED_FILEPATH_DEFAULT = "file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso/";
	public final static String ARC_TYPE = "ArcSimplObservedFileArtefact";
	private static final String ARC_PRIMARY_PROFILE_NAME = ARC_PREFIC_DOT + ARC_TYPE;
	public final static int ARC_TYPE__ID = IArchimatePackage.ARTIFACT; // 47 (* 1000 + 1; // 98001
	
	
	
	private static final String OBS_STATE__STATUS_ATTR = "status";

	private static final String STATUS_OFF = "off";
	private static final String STATUS_ON = "alive";
	private static final String STATUS_ON_ALTERN = "on";


	private static final long DEFAULT_PRESSURE_DELAY_MS = 1000; // 1 seconde par défaut
	




	private boolean m_isObservable = true;
	private boolean wantsObservation = true;
	protected ObservationEvent m_lastObservation = null;

	/**
	 * 
	 * @return
	 */
	public static String findTrueObservableURI_Marker(IArchimateConcept concept) {
		String val = ArcLightArcOnArchiElement.getProperty(concept, PROPERTY_OBSERVED_URI);
		if (val != null && (val.trim().length() > 5 || is_refering_arobased(val))) {
			return PROPERTY_OBSERVED_URI;
		}
		else {
			val = ArcLightArcOnArchiElement.getProperty(concept, PROPERTY_OTHERWISE_URI);
			if (val != null && val.trim().length() > 5) {
				return PROPERTY_OTHERWISE_URI;
			}
			else return null;
		}
		
	}

	/**
	 * 
	 * @param concept
	 * @return
	 */
	public String findTrueObservableURI_Marker() {
		return ArcSimplObservedFileArtefact.findTrueObservableURI_Marker(getArchimateConcept());
		
	}
	
	public static boolean isSimpleObservable(IArchimateConcept concept) {
		String trueProperty = findTrueObservableURI_Marker(concept);
		if (trueProperty==null) {
			return false;
		}
		else {
			// Lot R2 : une valeur arobée (ex. "@obs.uri" = "@uri") est une RÉFÉRENCE vers une autre
			// property. findTrueObservableURI_Marker l'accepte déjà comme marqueur ; il faut donc la
			// résoudre ici comme le fait l'exécution (getTrueObservableURI), sinon toute entité dont
			// l'URI observée est une référence (état produit par l'activation dynamique de l'aspect)
			// était détectée "non observable" et jamais routée vers l'observation au refresh.
			String val = ArcLightArcOnArchiElement.getProperty(concept, trueProperty);
			if (is_refering_arobased(val)) {
				val = ArcLightArcOnArchiElement.getProperty(concept, getOrEnforceArobaseName(val));
			}
			return val != null && val.trim().length() > 5;
		}
	}

	public String getTrueObservableURI() {
		return getTrueObservableURI(getArchimateConcept());
	}
	
	public static String getTrueObservableURI(IArchimateConcept concept) {
		String trueProperty = findTrueObservableURI_Marker(concept);
		if (trueProperty == null) {
			return null;
		}
		else {

			// ...
			Map<String, String> contextualProperties = new HashMap<String, String>();
			contextualProperties.put("$name$", concept.getName());
			
			ArcEnrichedPropertiesMap enrichedMap = ArcPropertyResolverForArchi
					.resolveVariablesToEnrichedMap(concept, contextualProperties);
			
			String val = ArcLightArcOnArchiElement.getProperty(concept, trueProperty);
			// Lot R2 : le test de référence porte sur la VALEUR (ex. "@uri"), pas sur la clé du
			// marqueur. Avant, is_refering_arobased(trueProperty) était toujours vrai pour
			// "@obs.uri" (la clé contient "@"), donc même un chemin LITTÉRAL rangé dans @obs.uri
			// était traité comme une référence et cassait l'exécution. Désormais seul un valeur
			// arobée est résolue ; un littéral est retourné tel quel.
			if (is_refering_arobased(val)) {
				String refKey = getOrEnforceArobaseName(val);
				val = ArcLightArcOnArchiElement.getProperty(concept, refKey);
				// Lot R2 : la recherche enrichie porte sur la clé de la RÉFÉRENCE (refKey), pas sur
				// la valeur résolue ; et elle est protégée contre un val null (property référencée
				// absente) qui faisait planter getOrEnforceArobaseName.
				ArcEnrichedProperty propertyResolved = (val != null) ? enrichedMap.get(refKey) : null;
				if (propertyResolved!=null) {
					val = propertyResolved.getResolvedValue();
				}
				else {
					LOGGER.info("No ArcEnrichedProperty retreaved...");
				}
			}
			

			
			if (val != null && val.trim().length() > 5) {
				return val;
			}
			else throw new IllegalStateException("PROPERTY_URI is not set or invalid. (null or too short since less than 5)");
		}
		
	}
	
	@Override
	public IProfile createArcOnPrimaryProfile() {
		IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
		profile.setName(ARC_PRIMARY_PROFILE_NAME);
		String conceptType1 = IArchimatePackage.eINSTANCE.getArtifact().getName();
		profile.setConceptType(conceptType1);
		return profile;
	}
	
	public ArcSimplObservedFileArtefact() {
		super();
	}

	public ArcSimplObservedFileArtefact(IArchimateConcept archiConcept) {
		super(archiConcept);
		this.synchronizeAllProperties();

		// Charge la dernière date d'observation depuis la propriété
		String lastObservationDateStr = this.getArobasedPropertyOrAsIsAndMigratePossibly(PROPERTY_LAST_OBSERVATION_DATE);
		if (lastObservationDateStr != null && !lastObservationDateStr.isEmpty()) {
			try {
				Instant lastObservationDate = Instant.parse(lastObservationDateStr);
				// Crée un ObservationEvent factice pour stocker la date
				// (on pourrait aussi stocker directement l'Instant, mais on garde la cohérence
				// avec le type ObservationEvent)
				m_lastObservation = new ObservationEvent("loaded", "loaded", lastObservationDate, new HashMap<>());
			} catch (Exception e) {
				// Si la date est invalide, on ignore
				System.err.println("Invalid last observation date: " + lastObservationDateStr);
			}
		}

		// Lot R4.2 — attachement DÉDUPLIQUÉ du déclencheur @uri : un seul adapter par
		// élément (corrige la fuite d'adapteurs tracée au backlog R3 — avant, chaque
		// construction en ajoutait un nouveau, jamais retiré, d'où des ré-observations
		// en cascade à chaque SET de @uri).
		for (org.eclipse.emf.common.notify.Adapter a : new java.util.ArrayList<>(archimateElement.eAdapters())) {
			if (a instanceof UriChangeTriggerAdapter) {
				archimateElement.eAdapters().remove(a);
			}
		}
		archimateElement.eAdapters().add(propertyListener); // Ajoute l'écouteur

	}

	@Override
	public boolean wantsToBeObserved() {
		return wantsObservation;
	}

	// Getter/Setter pour PROPERTY_PERIOD
	public long getPressureDelayMs() {
		String periodStr = this.getProperty(PROPERTY_OPTIONAL_PRESSURE_DELAY);
		if (periodStr != null && !periodStr.isEmpty()) {
			try {
				return Long.parseLong(periodStr);
			} catch (NumberFormatException e) {
				return DEFAULT_PRESSURE_DELAY_MS;
			}
		}
		return DEFAULT_PRESSURE_DELAY_MS;
	}

	// Getter/Setter pour PROPERTY_LAST_OBSERVATION_DATE
	public Instant getLastObservationDate() {
		return m_lastObservation != null ? m_lastObservation.getTimestamp() : null;
	}

	public void setLastObservationDate(Instant date) {
		if (date != null) {
			this.setArobasedProperty(PROPERTY_LAST_OBSERVATION_DATE, date.toString());
		} else {
			this.setArobasedProperty(PROPERTY_LAST_OBSERVATION_DATE, null);
		}
	}

	public void setPressureDelayMs(long delayMs) {
		this.setArobasedProperty(PROPERTY_OPTIONAL_PRESSURE_DELAY, String.valueOf(delayMs));
	}

	public ArcSimplObservedFileArtefact setLastObservationStatus(ObservationEvent event) {
		String state = (String) event.getAttributes().get(OBS_STATE__STATUS_ATTR);
		this.setArobasedProperty(PROPERTY_LAST_OBSERVATION_STATUS, state);
		return this;
	}

	public ArcSimplObservedFileArtefact setLastObservationStatus(String status) {
		this.setArobasedProperty(PROPERTY_LAST_OBSERVATION_STATUS, status);
		return this;
	}

	public String getLastObservationStatus() {
		return this.getProperty(PROPERTY_LAST_OBSERVATION_STATUS);
	}

	
	// ___________________________________________________________
	// validation 
	
	
	public static boolean is_refering_uri(String uri_or_ref) {
		return uri_or_ref!=null && uri_or_ref.trim().equals(getOrEnforceArobaseName(PROPERTY_URI));
	}

	public static boolean is_refering_obs_uri(String uri_or_ref) {
		return uri_or_ref!=null && uri_or_ref.trim().equals(getOrEnforceArobaseName(PROPERTY_OBSERVED_URI));
	}

	public static boolean is_refering_arobased(String uri_or_ref) {
		return uri_or_ref!=null && uri_or_ref.contains("@");
	}
	
	/**
	 * 
	 * @param uri_or_ref
	 * @return true <=> le @uri est valide (non circular par @uri)
	 */
	public static boolean is_valid_uri(String uri_or_ref) {
		return uri_or_ref!=null && ((uri_or_ref.trim().length() > 5)  && !is_refering_uri(uri_or_ref));
	}
	

	



	/**
	 * FEAT_0016_3 - 
	 * @param lightArcon
	 */
	public static void init_or_reint_uri(ArcSimplObservedFileArtefact lightArcon) {
		// Lot R4 — neutralise le déclencheur @uri pendant la régularisation interne :
		// init_or_reint_uri écrit @uri/@obs.uri, ce qui déclencherait sinon une
		// ré-observation FORCÉE réentrante en plein milieu de l'initialisation.
		lightArcon.m_suppressUriTrigger = true;
		try {
			init_or_reint_uriInternal(lightArcon);
		} finally {
			lightArcon.m_suppressUriTrigger = false;
		}
	}

	private static void init_or_reint_uriInternal(ArcSimplObservedFileArtefact lightArcon) {
    	
		dealWith_invalidArchimateConcept(lightArcon.getArchimateConcept());

		// on old uri... transfert to new with an indirection....
		
		String uri = lightArcon.getProperty(PROPERTY_URI);
		String observed_uri = lightArcon.getProperty(PROPERTY_OBSERVED_URI);

		String EMPTY = "";
		// ___ cleaning self-cirularity by null
		if (is_refering_uri(uri)) {
			uri = EMPTY;
			lightArcon.setArobasedProperty(PROPERTY_URI, uri);
			
			
		}
		if (is_refering_obs_uri(observed_uri)) {
			observed_uri = EMPTY;
			lightArcon.setArobasedProperty(PROPERTY_OBSERVED_URI, observed_uri);
			
		}
				

		
		// ___ cleaning recipro-cirularity by  cleaning @uri  (to default one, by anticipation)	
		boolean uri_is_refering_observed_uri  = is_refering_obs_uri(uri);
		boolean observed_uri_is_refering_uri  = is_refering_uri(observed_uri);
		if (observed_uri_is_refering_uri && uri_is_refering_observed_uri) {
			uri = EMPTY;
			lightArcon.setArobasedProperty(PROPERTY_URI, uri);
		}
		
		
	
		boolean uri_is_refering_arobased  = is_refering_arobased(uri);
		boolean observed_uri_is_refering_arobased  = is_refering_arobased(observed_uri);
		if (uri_is_refering_arobased) {
			uri = EMPTY;
			lightArcon.setArobasedProperty(PROPERTY_URI, uri);
		}
		
		
		// ____________________________________-
		// uri is null or default_value but not arobased !
		// obs... can be arobased (it's allow)
		
		
		// is uri valid ??
		
		if (!is_valid_uri(uri)) {
			// uri NOT-valid 
			
			if (!is_valid_uri(observed_uri)) {
				// aucune valide -->  @uri est populée par defaut, et @obs.uri = @uri
				uri = OBSERVED_FILEPATH_DEFAULT;
				lightArcon.setArobasedProperty(PROPERTY_URI, uri);
				
				observed_uri = getOrEnforceArobaseName(PROPERTY_URI);
				lightArcon.setArobasedProperty(PROPERTY_OBSERVED_URI, observed_uri); 
			}
			else {
				// observed_uri est 'valide' , mais uri non...
				// mais pas de circualtité. 
				// => il faut régulariser @uri ... et l'utiliser pour l'autre
				uri = observed_uri.trim();
				lightArcon.setArobasedProperty(PROPERTY_URI, uri);
				
				observed_uri = getOrEnforceArobaseName(PROPERTY_URI);
				lightArcon.setArobasedProperty(PROPERTY_OBSERVED_URI, observed_uri); 						
			}
		}
		else { // uri is valid but... could be 
			if (!is_valid_uri(observed_uri) 
					&& (observed_uri!= null && !observed_uri.equals(getOrEnforceArobaseName(PROPERTY_URI)))) {
				// uri valid (et non circulaire) et obs invalid
				// => il faut régulariser : 
				observed_uri = getOrEnforceArobaseName(PROPERTY_URI);
				lightArcon.setArobasedProperty(PROPERTY_OBSERVED_URI, observed_uri);
				
			}
			else {
				// les 2 sont valides... aie:
				if (uri.trim().equals(observed_uri.trim())) {
					observed_uri = getOrEnforceArobaseName(PROPERTY_URI);
					lightArcon.setArobasedProperty(PROPERTY_OBSERVED_URI, observed_uri);
					uri = uri.trim();
					lightArcon.setArobasedProperty(PROPERTY_URI, uri ); 
				}
				// mais reste que observed_uri_is_refering_arobased est possible.
				if (is_refering_arobased(observed_uri)) {
					// il vaudrait mieux qu'alors il n'y ait pas de déépendance indirecte...

				}
				
			}
		}
		
	
    	
	}
	
	public static ArcSimplObservedFileArtefact createArcon(IArchimateConcept archiConcept,
			IDiagramModelArchimateObject dmao) {
		return createArcon(archiConcept, dmao, false);
	}

	/**
	 * Lot R1 — createArcon avec mode <b>force</b> propagé au feedback d'observation
	 * (refresh manuel « Refresh Selected DMO »).
	 */
	public static ArcSimplObservedFileArtefact createArcon(IArchimateConcept archiConcept,
			IDiagramModelArchimateObject dmao, boolean force) {
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplObservedFileArtefact(archiConcept);

		init_or_reint_uri(lightArcon);

		dmao.setFillColor("#16BB2B");
		dmao.setLineColor("#3A7844");
		dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmao.setLineWidth(3);

		lightArcon.feedback_on__execute_one_observation(dmao, force);

		return lightArcon;
	}
	
	/**
	 * FEAT_016_1.1 -  Toute entité est potentiellement en Observation sur un Element externe.
	 * @param archiConcept
	 * @param dmao
	 * @return
	 */
	public static ArcSimplObservedFileArtefact updateArconView(IArchimateConcept archiConcept,
			IDiagramModelArchimateComponent dmac) {
		return updateArconView(archiConcept, dmac, false);
	}

	/**
	 * Lot R1 — updateArconView avec mode <b>force</b> propagé au feedback d'observation
	 * (refresh manuel « Refresh Selected DMO »).
	 */
	public static ArcSimplObservedFileArtefact updateArconView(IArchimateConcept archiConcept,
			IDiagramModelArchimateComponent dmac, boolean force) {
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplObservedFileArtefact(archiConcept);

		init_or_reint_uri(lightArcon);

		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			// dmao.setFillColor("#16BB2B");
			dmao.setLineColor("#3A7844");
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(3);

			lightArcon.feedback_on__execute_one_observation(dmao, force);
		}

		return lightArcon;
	}
	
	public static ArcLightArcOnArchiElement createArconGeneric(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmao) {
		return ArcSimplObservedFileArtefact.createArcon(archiElement,dmao);
	}

	/**
	 * @param dmo
	 * @param lightArcon
	 */
	public void feedback_on__execute_one_observation(IDiagramModelArchimateObject dmo) {
		feedback_on__execute_one_observation(dmo, false);
	}

	/**
	 * Lot R1 — feedback avec mode <b>force</b> (refresh manuel « Refresh Selected DMO ») :
	 * l'observation est exécutée via {@link #execute_one_observation(boolean)}.
	 */
	public void feedback_on__execute_one_observation(IDiagramModelArchimateObject dmo, boolean force) {
		try {
			ObservationEvent obsEvent = this.execute_one_observation(force);
			applyObservationFeedback(dmo, obsEvent);
		} catch (Exception e) {
			// TODO Auto-generated catch block
			dmo.setIconColor(FEEDBACK__COLOR_ERROR);
			e.printStackTrace();
		}
	}

	/**
	 * Lot R1 — applique un {@link ObservationEvent} au DMO (couleur d'icône de feedback).
	 * Extraite pour permettre au pool Iridium d'exécuter l'observation (I/O) puis au
	 * thread UI d'appliquer le feedback (refresh manuel forcé, cf. ArcProfileDecoratorUtils).
	 */
	public void applyObservationFeedback(IDiagramModelArchimateObject dmo, ObservationEvent obsEvent) {
		if (obsEvent != null) {
			String state = (String) obsEvent.getAttributes().get(OBS_STATE__STATUS_ATTR);
			if (state!=null) {
				switch (state) {
					case STATUS_ON , STATUS_ON_ALTERN: {
						dmo.setIconColor(FEEDBACK__COLOR_OK);
						break;
					}
					case STATUS_OFF:
					{
						dmo.setIconColor(FEEDBACK__COLOR_ERROR);
						break;
					}
					default:
						dmo.setIconColor(FEEDBACK__COLOR_ERROR);
					}
				}
				else {
					dmo.setIconColor(FEEDBACK__COLOR_FAILURE);
				}
			} else {
				dmo.setIconColor(FEEDBACK__COLOR_FAILURE);
			}
	}

	/**
	 * @param dmo
	 * @param lightArcon
	 */
	public void feedback__on_observation(IDiagramModelArchimateObject dmo,
			ArcSimplObservedFileArtefact lightArcon) {
		try {
			String state = this.getLastObservationStatus();

			if (state != null && state == "ok") {
				dmo.setIconColor(FEEDBACK__COLOR_OK);
			} else {
				dmo.setIconColor(FEEDBACK__COLOR_ERROR);
			}

		} catch (Exception e) {
			// TODO Auto-generated catch block
			dmo.setIconColor(FEEDBACK__COLOR_ERROR);
			e.printStackTrace();
		}
	}


	/**
	 * Spec initiale - FEAT_004 - Simple Observability (before Complex one)
	 * @throws Exception 
	 * 
	 * @TODO Réalise une observation du File System de la resource pointée par
	 *       propriété PROPERTY_URI Empêche la trop grande frequence de solicitation
	 *       du file systeme en préservant le timestamp de dernière observation au
	 *       sein de l'objet via un protected attribut associé m_is_Observable
	 *       Stocke l'Observation dans l'Attribut dédié m_lastObservation qui est
	 *       mappöe sur la property PROPERTY_LAST_OBSERVATION_DATE (au travers de
	 *       ses getters et setters qu'il aura fallu ajouter si nécessaire -- ici on
	 *       illustre savament la difference entre 'si besoin' et 'si nécessaire')
	 */
	public ObservationEvent execute_one_observation() throws Exception {
		return execute_one_observation(false);
	}

	/**
	 * Lot R3 (2026-12-23) — Résultat de la phase <b>I/O pure</b> d'une observation :
	 * lectures + I/O (file/HTTP) SANS aucune écriture EMF, exécutable hors thread UI
	 * (pool Iridium). Les écritures EMF sont DIFFÉRÉES dans ce porte-résultats et
	 * appliquées sur le thread UI par {@link #persistIOResult(ObservationIOResult)}.
	 * C'est le correctif du « Invalid thread access » (SWTException) : quand les
	 * écritures Obs.* étaient faites depuis le pool, les notifications EMF synchrones
	 * réveillaient les listeners Archi/GEF sur le mauvais thread.
	 */
	public static final class ObservationIOResult {
		/** Valeur de retour de l'observation (l'event produit, ou le stub m_lastObservation). */
		public ObservationEvent event;
		/** Date à écrire dans Obs.update (null = pas d'écriture). */
		public Instant dateToWrite;
		/** Statut à écrire dans Obs.status (null = pas d'écriture). */
		public String statusToWrite;
		/** Properties supplémentaires différées (ex. « @value.rfc » du cas datatracker). */
		public final Map<String, String> extraProperties = new java.util.LinkedHashMap<>();
		/** Documentation différée (null = inchangée). */
		public String documentation;
	}

	/**
	 * Lot R3 — Phase <b>I/O pure</b> de {@link #execute_one_observation(boolean)} :
	 * même logique (gardes, throttle de pression, résolution d'URI, I/O file/HTTP)
	 * mais <b>sans aucune écriture EMF</b> — les écritures sont consignées dans le
	 * {@link ObservationIOResult} retourné. Les seuls effets de bord sont des
	 * affectations de champs en mémoire (m_lastObservation, m_isObservable).
	 *
	 * @param force true = demande explicite : ignore gardes et throttle (lot R1).
	 * @return le résultat brut, à persister sur le thread UI.
	 */
	public ObservationIOResult executeOneObservationIO(boolean force) throws Exception {
		ObservationIOResult r = new ObservationIOResult();

		// retourne la dernière observation tant que le délai absorbant la pression
		// n'est pas dépassé (SAUF demande explicite forcée, lot R1).
		if (!force && (!m_isObservable || !wantsObservation)) {
			r.event = m_lastObservation;
			return r;
		}

		// régulation de pression d'observation (SAUF demande explicite forcée, lot R1)
		if (!force) {
			long pressureDelayMs = getPressureDelayMs();
			if (m_lastObservation != null) {
				long lastObservationTime = m_lastObservation.getTimestamp().toEpochMilli();
				long currentTime = Instant.now().toEpochMilli();
				if (currentTime - lastObservationTime < pressureDelayMs) {
					r.event = m_lastObservation; // Délai non écoulé
					return r;
				}
			}
		}

		String uri = this.getTrueObservableURI();
		if (uri == null || uri.isEmpty()) {
			throw new IllegalStateException("PROPERTY_URI is not set or invalid.");
		}

		String scheme = detectUriType(uri);
		switch (scheme) {
		case "file": {
			Path path = convertUriToPath(uri);
			r.dateToWrite = Instant.now(); // différé (avant : setLastObservationDate(now))
			ObservationEvent newEvent = checkFileSystemAndCreateObservationEvent(path);
			if (newEvent != null) {
				r.dateToWrite = newEvent.getTimestamp();
				m_lastObservation = newEvent; // mémoire uniquement, pas d'EMF
				m_isObservable = false; // Désactive jusqu'à la prochaine demande
				r.statusToWrite = (String) newEvent.getAttributes().get(OBS_STATE__STATUS_ATTR);
			} else {
				r.statusToWrite = STATUS_OFF;
			}
			r.event = m_lastObservation;
			return r;
		}
		case "http", "https": {
			r.dateToWrite = Instant.now(); // différé
			ObservationEvent newEvent = checkHttpAndCreateObservationEvent(uri);
			if (newEvent != null) {
				r.dateToWrite = newEvent.getTimestamp();
				m_lastObservation = newEvent;
				m_isObservable = false;
				r.statusToWrite = (String) newEvent.getAttributes().get(OBS_STATE__STATUS_ATTR);
			} else {
				r.statusToWrite = STATUS_OFF;
			}

			// Add (cas datatracker) : le fetch reste en phase I/O, les ÉCRITURES sont différées.
			if (uri.startsWith("https://datatracker.ietf.org/doc/rfc")) {
				var adapter = new DatatrackerAdapter();
				var node = adapter.fetchAsJson(uri.replace("https://datatracker.ietf.org/doc/rfc", "").replace("/", ""));
				var data = new JsonPipeline().writePretty(node);
				System.out.println(data);
				r.extraProperties.put("@value.rfc", data);
				r.documentation = data;
			}
			r.event = m_lastObservation;
			return r;
		}
		default:
			throw new IllegalArgumentException("Unexpected value: " + scheme);
		}
	}

	/**
	 * Lot R3 — Phase <b>UI</b> : applique les écritures EMF différées par
	 * {@link #executeOneObservationIO(boolean)} (Obs.update, Obs.status, properties
	 * supplémentaires, documentation). <b>À appeler sur le thread UI</b> — c'est le
	 * cœur du correctif « Invalid thread access ».
	 */
	public void persistIOResult(ObservationIOResult r) {
		if (r == null) {
			return;
		}
		if (r.dateToWrite != null) {
			setLastObservationDate(r.dateToWrite);
		}
		if (r.statusToWrite != null) {
			setLastObservationStatus(r.statusToWrite);
		}
		r.extraProperties.forEach(this::setProperty);
		if (r.documentation != null) {
			getArchimateConcept().setDocumentation(r.documentation);
		}
	}

	/**
	 * Lot R1 (2026-12-23) — observation avec mode <b>force</b> : un refresh manuel
	 * (« Refresh Selected DMO ») est une demande EXPLICITE de l'utilisateur — il
	 * court-circuite les gardes (`m_isObservable`/`wantsObservation`) et la régulation
	 * de pression (le stub `m_lastObservation` rechargé depuis `Obs.update`), qui ne
	 * s'appliquent qu'aux observations automatiques (décorations). Sans ce mode, un
	 * refresh manuel ne ré-observait rien tant que le délai de pression n'était pas
	 * écoulé — d'où un « refresh » sans effet.
	 *
	 * <p>Lot R3 : recomposée comme {@link #executeOneObservationIO(boolean)} +
	 * {@link #persistIOResult(ObservationIOResult)} sur le <b>même thread</b> — les
	 * appelants historiques étant sur le thread UI, le comportement est inchangé.
	 *
	 * @param force true = demande explicite : ignore gardes et throttle de pression.
	 */
	public ObservationEvent execute_one_observation(boolean force) throws Exception {
		try {
			ObservationIOResult r = executeOneObservationIO(force);
			persistIOResult(r);
			return r.event;
		} catch (Exception ex) {
			this.setLastObservationStatus(STATUS_FAILURE);
			ex.printStackTrace();
			throw ex;
		}
	}
	
    public static String detectUriType(String uriString) {
        try {
            URI uri = new URI(uriString);
            return uri.getScheme(); // Retourne "file", "https", "http", "ssh", etc.
        } catch (URISyntaxException e) {
            throw new IllegalStateException(e); // ou null, ou une exception selon ton besoin
        }
    }

	/**
	 * Méthode dédiée pour toute interaction avec le filesystem.
	 * 
	 * @param path Le chemin à observer.
	 * @return Un ObservationEvent si un changement est détecté, null sinon.
	 * @throws IOException Si une erreur d'I/O survient.
	 */
	private ObservationEvent checkFileSystemAndCreateObservationEvent(Path path) throws IOException {

		String eventType;
		if (m_lastObservation == null) {
			eventType = "created";
		} else {
			eventType = "already";
		}

		if (!Files.exists(path)) {
			Map<String, Object> attributes = new HashMap<>();
			attributes.put(OBS_STATE__STATUS_ATTR, STATUS_OFF);

			return new ObservationEvent(eventType, path.toString(), Instant.now(), attributes);
		}
		if (!Files.isReadable(path)) {
			throw new SecurityException("No read permission for path: " + path);
		}

		if (m_lastObservation != null) {
			Instant lastModifiedTime = Files.getLastModifiedTime(path).toInstant();
			Instant lastObservedTime = m_lastObservation.getTimestamp();

			if (lastModifiedTime.isAfter(lastObservedTime)) {
				eventType = "changed";
			}
		}
		
		Map<String, Object> attributes = new HashMap<>();
		attributes.put("size", Files.size(path));
		attributes.put("isDirectory", Files.isDirectory(path));
		attributes.put(OBS_STATE__STATUS_ATTR, STATUS_ON);

		return new ObservationEvent(eventType, path.toString(), Instant.now(), attributes);
	}

	
	
	 /**
	 * FEAT_0016_1.1
     * Méthode dédiée pour observer passivement une URL HTTP/HTTPS.
     *
     * @param url L'URL à observer.
     * @return Un ObservationEvent si un changement est détecté, null sinon.
     * @throws IOException Si une erreur réseau survient.
     * @throws InterruptedException Si la requête est interrompue.
     */
    private ObservationEvent checkHttpAndCreateObservationEvent(String url) throws IOException, InterruptedException {
        String eventType;
        if (m_lastObservation == null) {
            eventType = "created";
        } else {
            eventType = "already";
        }

        HttpClient client = HttpClient.newHttpClient();
        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .method("HEAD", HttpRequest.BodyPublishers.noBody()) // Méthode HEAD pour une requête légère
                .build();

        try {
            HttpResponse<Void> response = client.send(request, HttpResponse.BodyHandlers.discarding());

            // Vérifie le code de statut HTTP
            int statusCode = response.statusCode();
            if (statusCode >= 400) {
                // Ressource inaccessible ou erreur
                Map<String, Object> attributes = new HashMap<>();
                attributes.put("statusCode", statusCode);
                attributes.put("status", STATUS_OFF);
                return new ObservationEvent(eventType, url, Instant.now(), attributes);
            }

            // Ressource accessible
            Map<String, Object> attributes = new HashMap<>();
            attributes.put("statusCode", statusCode);
            attributes.put("lastModified", response.headers().firstValue("Last-Modified").orElse(null));
            attributes.put("contentLength", response.headers().firstValue("Content-Length").orElse(null));
            attributes.put("status", STATUS_ON);

            // Si une observation précédente existe, vérifie si la ressource a changé
            if (m_lastObservation != null) {
                String lastModified = response.headers().firstValue("Last-Modified").orElse("");
                String previousLastModified = (String) m_lastObservation.getAttributes().get("lastModified");

                if (!lastModified.equals(previousLastModified)) {
                    eventType = "changed";
                }
            }

            return new ObservationEvent(eventType, url, Instant.now(), attributes);

        } catch (Exception e) {
            // En cas d'erreur (ex: URL invalide, timeout, etc.)
            Map<String, Object> attributes = new HashMap<>();
            attributes.put("error", e.getMessage());
            attributes.put("status", "ERROR");
            return new ObservationEvent(eventType, url, Instant.now(), attributes);
        }
    }
	
	/**
	 * Convertit une URI (ex: file:///chemin/vers/fichier) en Path.
	 * 
	 * @param uri L'URI à convertir.
	 * @return Le Path correspondant.
	 * @throws IllegalArgumentException Si l'URI est mal formée.
	 */
	private Path convertUriToPath(String uri) {
		try {
			// Si l'URI commence par "file://", on la convertit en URI puis en Path
			if (uri.startsWith("file://")) {
				// Remplace les slashes multiples après "file:"
				uri = uri.replaceFirst("file://+", "file:///");
				return Path.of(new URI(uri));
			} else {
				// Sinon, on suppose que c'est un chemin local
				return Paths.get(uri);
			}
		} catch (URISyntaxException | IllegalArgumentException e) {
			throw new IllegalArgumentException("Invalid URI or path: " + uri, e);
		}
	}

	/**
	 * Lot R4 (2026-12-23) — déclencheur de ré-observation au changement de {@code @uri}.
	 *
	 * <p>R4.1 : le test de clé est tolérant via {@code ArcArchiProperties.keysEquivalent}
	 * — accepte « uri » (legacy) ET « @uri » (canonique depuis U1). Avant, le test
	 * {@code "uri".equals(key)} ne matchait jamais les properties canonisées : aucun
	 * changement de @uri ne déclenchait de ré-observation et Obs.update restait figé.
	 *
	 * <p>R4.3 : la ré-observation est FORCÉE ({@code execute_one_observation(true)}) —
	 * arbitrage utilisateur : une édition de @uri est une demande explicite, elle
	 * court-circuite gardes et throttle comme « Refresh Selected DMO » (lot R1).
	 * L'I/O s'exécute sur le thread notifiant (UI pour une édition manuelle) — piste
	 * d'évolution : router via le pool Iridium comme submitForcedObservation.
	 *
	 * <p>Le drapeau {@link #m_suppressUriTrigger} neutralise le déclencheur pendant
	 * {@code init_or_reint_uri} (régularisation interne de @uri).
	 */
	private static class UriChangeTriggerAdapter extends EContentAdapter {
		private final ArcSimplObservedFileArtefact owner;

		UriChangeTriggerAdapter(ArcSimplObservedFileArtefact owner) {
			this.owner = owner;
		}

		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getNotifier() instanceof IProperty property
					&& notification.getEventType() == Notification.SET
					&& !owner.m_suppressUriTrigger
					&& isUriKey(property.getKey())) {
				System.out.println(
						"--------------------------------------------------- PROPERTY_URI updated to "
								+ property.getValue());
				try {
					owner.m_isObservable = true;
					owner.execute_one_observation(true); // Lot R4.3 : FORCÉ
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		}
	}

	/**
	 * Lot R4.1 — clé tolérante : « uri » (legacy) et « @uri » (canonique U1) matchent ;
	 * « @obs.uri », « Obs.update », « @obs.Update » ne matchent PAS.
	 * Visible package pour le harnais {@code ArcUriChangeTriggerCharacterization}.
	 */
	static boolean isUriKey(String key) {
		return org.artec.doma.base.ArcArchiProperties.keysEquivalent(key, ArcFileArterfact.PROPERTY_URI);
	}

	private final UriChangeTriggerAdapter propertyListener = new UriChangeTriggerAdapter(this);

	/** Lot R4 — neutralise le déclencheur @uri pendant les écritures internes (init_or_reint_uri). */
	private boolean m_suppressUriTrigger = false;

}
