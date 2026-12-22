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
			String val = ArcLightArcOnArchiElement.getProperty(concept, trueProperty);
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
			if (is_refering_arobased(trueProperty)) {
				val = ArcLightArcOnArchiElement.getProperty(concept, getOrEnforceArobaseName(val));
				ArcEnrichedProperty propertyResolved = enrichedMap.get(getOrEnforceArobaseName(val));
				if (propertyResolved!=null) {
					val = enrichedMap.get(getOrEnforceArobaseName(val)).getResolvedValue();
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
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplObservedFileArtefact(archiConcept);
		
		init_or_reint_uri(lightArcon);
		
		dmao.setFillColor("#16BB2B");
		dmao.setLineColor("#3A7844");
		dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmao.setLineWidth(3);

		lightArcon.feedback_on__execute_one_observation(dmao);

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
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplObservedFileArtefact(archiConcept);
		
		init_or_reint_uri(lightArcon);
		
		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			// dmao.setFillColor("#16BB2B");
			dmao.setLineColor("#3A7844");
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(3);
	
			lightArcon.feedback_on__execute_one_observation(dmao);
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
		try {
			ObservationEvent obsEvent = this.execute_one_observation();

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

		} catch (Exception e) {
			// TODO Auto-generated catch block
			dmo.setIconColor(FEEDBACK__COLOR_ERROR);
			e.printStackTrace();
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

		try {
			// retourne la dernière observation tant que le délai absorbant la pression
			// n'est pas dépassé.
			if (!m_isObservable || !wantsObservation) {
				return m_lastObservation;
			}

			// régulation de pression d'observation

			long pressureDelayMs = getPressureDelayMs();
			if (m_lastObservation != null) {
				long lastObservationTime = m_lastObservation.getTimestamp().toEpochMilli();
				long currentTime = Instant.now().toEpochMilli();
				if (currentTime - lastObservationTime < pressureDelayMs) {
					return m_lastObservation; // Délai non écoulé
				}
			}

			String uri = this.getTrueObservableURI();
			if (uri == null || uri.isEmpty()) {
				throw new IllegalStateException("PROPERTY_URI is not set or invalid.");
			}
			else {
				String scheme = detectUriType(uri);
				ObservationEvent newEvent;
				switch (scheme) {
				case "file":

					Path path = convertUriToPath(uri);
	
					setLastObservationDate(Instant.now()); // Met à jour la propriété
					newEvent = checkFileSystemAndCreateObservationEvent(path);
					if (newEvent != null) {
						setLastObservationDate(newEvent.getTimestamp()); // Met à jour la propriété
						m_lastObservation = newEvent;
						m_isObservable = false; // Désactive jusqu'à la prochaine demande
						this.setLastObservationStatus(newEvent);
					} else {
						this.setLastObservationStatus(STATUS_OFF);
					}
					return m_lastObservation;

				case "http", "https":
					setLastObservationDate(Instant.now()); // Met à jour la propriété
					newEvent = checkHttpAndCreateObservationEvent(uri);
					if (newEvent != null) {
						setLastObservationDate(newEvent.getTimestamp()); // Met à jour la propriété
						m_lastObservation = newEvent;
						m_isObservable = false; // Désactive jusqu'à la prochaine demande
						this.setLastObservationStatus(newEvent);
					} else {
						this.setLastObservationStatus(STATUS_OFF);
					}
					
					// Add 
					if (uri.startsWith("https://datatracker.ietf.org/doc/rfc")) {
				        var adapter = new DatatrackerAdapter();
				        var node = adapter.fetchAsJson(uri.replace("https://datatracker.ietf.org/doc/rfc", "").replace("/",""));
				        var data = new JsonPipeline().writePretty(node);
				        System.out.println(data);
				        this.setProperty("@value.rfc", data);
				        this.getArchimateConcept().setDocumentation(data);
					}
					
					return m_lastObservation;
				default:
					throw new IllegalArgumentException("Unexpected value: " + scheme);
				}
			}
			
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
	 * FEAT_004 - Simple Observability (before Complex one)
	 * Model and View Splitted
	 */
	private EContentAdapter propertyListener = new EContentAdapter() {
		@Override
		public void notifyChanged(Notification notification) {
			if (notification.getNotifier() instanceof IProperty) {
				// Vérifie si c'est une modification de propriété (SET)
				if (notification.getEventType() == Notification.SET) {
					// Vérifier si la propriété modifiée est PROPERTY_URI
					IProperty property = (IProperty) notification.getNotifier();
					if (ArcFileArterfact.PROPERTY_URI.equals(property.getKey())) {
						System.out.println(
								"--------------------------------------------------- PROPERTY_URI updated to "
										+ property.getValue());
						try {
							m_isObservable = true;
							execute_one_observation();
						} catch (Exception e) {
							e.printStackTrace();
						}
					}
				}
			}
		}
	};

}
