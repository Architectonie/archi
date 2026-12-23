package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.util.NoSuchElementException;

import org.artec.archi.model.abs.IArcArchimateCst;
import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.base.TemporalUtil;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.editor.commands.on.journey.ArcCmdAddDMOAndMore;
import org.artec.editor.commands.on.journey.ArcCmdSearchOrCreate;
import org.artec.editor.diagram.ArcArchiDiagramModelFactory;
import org.artec.features.time.ArchiEntityManager;
import org.eclipse.gef.commands.CommandStack;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IImplementationEvent;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

public class ArcControllerOfJourney {

	
    static public IArcLightOn createDMOOnArcon(IDiagramModelArchimateObject dmo, IArchimateElement archiElement) {
		try {
			// L1 (R2) : dédup ROBUSTE — depuis E4, new ArcJourney(el) ne renomme plus les
			// legacy : une Journey du jour existante mais non normalisée doit être réutilisée
			// (profil arc.ArcJourney + date du jour) au lieu de créer un DOUBLON.
			IArchimateElement existingJourney = findExistingJourneyOfDay(ArcArchimateViewUtils.getActiveModel());
			if (existingJourney != null) {
				dmo.setArchimateConcept(existingJourney);
				return updateArconView(existingJourney, dmo);
			}

			boolean mustBlockDefaultFolderAttribution = false;
			IArcLightOn newArcon = ArcControllerOfJourney.search_find_or_createArcon(ArcArchimateViewUtils.getActiveModel(), ArcJourney.give_ActualNameOfJourney(), archiElement, dmo, mustBlockDefaultFolderAttribution);
			
			// Otherwise Create one.,,
			if (newArcon!=null) {
				dmo.setArchimateConcept(((ArcJourney)newArcon).getArchimateConcept());
			}
			else {
				newArcon = ArcControllerOfJourney.createArcon(archiElement, dmo);
			}
			return newArcon;
	
		} catch (IllegalStateException e) {
			// Revue L1 R-b : une ambiguïté de dédup (R2) ne doit PAS être avalée en null
			// silencieux — elle doit remonter à l'appelant (le chemin _Cmd relance déjà explicitement).
			throw e;
		} catch (Throwable e) {
			e.printStackTrace();
			return null;
		}

	}
    static public IArcLightOn createDMOOnArcon_Cmd(IDiagramModelArchimateObject dmo, IArchimateElement archiElement) {
    	
    	// Revue M1 (réserve 1) — gating FEAT_0013 également sur le chemin commande.
    	requireJourneyFeatureActive();
    	
    	ArcCmdAddDMOAndMore cmd = new ArcCmdAddDMOAndMore(dmo,archiElement);
    	CommandStack cmdStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
    	cmdStack.execute(cmd);
    	IArcLightOn value = cmd.getResult();
    	
    	if (value==null) {
    		throw new IllegalStateException("Was Unable To Create an Arcon's DMO");
    	}
    	else return value;
    	
	}
    

    static public IArcLightOn search_find_or_createArcon_Cmd(IArchimateModel currentModel, String name_but_also_identity) {
    	
    	// 
    	ArcCmdSearchOrCreate cmd = new ArcCmdSearchOrCreate(currentModel,name_but_also_identity);
    	CommandStack cmdStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
    	cmdStack.execute(cmd);
    	IArcLightOn value = cmd.getResult();
    	
    	if (value==null) {
    		throw new IllegalStateException("Was Unable To Create an Arcon's DMO");
    	}
    	else return value;
    	
	}
	// 
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney createArcon(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		// Revue M1 (réserve 1) — gating FEAT_0013 au point de creation contrôleur : couvre les
		// chaînes hors palette/factory (ex. TimeLine → ArchiEntityManager → ArcCmdSearchOrCreate).
		requireJourneyFeatureActive();
		org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = ArcControllerOfJourney.updateArconView(archiElement,dmo);

		// L1 (R1) : CRÉATION EXPLICITE — le nommage est une action délibérée, posée avec le
		// gabarit Journey (jamais le gabarit Task). Depuis E4, change_or_update_form_from_arcType()
		// est l'ancien set_default_values() d'ArcJourney, devenu action explicite : c'est ici,
		// sur le chemin de création, qu'il doit être invoqué.
		lightArcon.change_or_update_form_from_arcType();

		// Label persisté aligné sur le nom final (comportement historique de création,
		// autrefois posé par le wrap ArcTask dans updateArconView).
		lightArcon.setArobasedProperty(ArcJourney.PROPERTY_TASK_LABEL, archiElement.getName());

		lightArcon.setArobasedProperty(ArcJourney.PROPERTY_TASK_WORK_POINTS,
				"480");

		return (org.artec.doma.arcon.aspects.base.taskable.ArcJourney)lightArcon;
	}
	public static final IArchimateElement NO_DEFAULT_ARCHI_element = null;
	public static final IDiagramModelArchimateObject NO_DEFAULT_ARCHI_diagram_object = null;
	/**
	 * Search a ArcJourney from Name (date + user id) in the model, then use the Journey 
	 * @throws Throwable 
	 * @FEAT_0013_2 - Recherche avant Creation de la 'Journey' Courante
	 *  
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney search_find_or_createArcon(IArchimateModel currentModel, String name_but_also_identity) throws Throwable {
		boolean mustBlockDefaultFolderAttribution = false;
		return search_find_or_createArcon(currentModel,name_but_also_identity,NO_DEFAULT_ARCHI_element,NO_DEFAULT_ARCHI_diagram_object, mustBlockDefaultFolderAttribution);
	}
	/**
	 * Search a ArcJourney from Name (date + user id) in the model, then use the Journey 
	 * @throws Throwable 
	 * @FEAT_0013_2 - Recherche avant Creation de la 'Journey' Courante
	 *  
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney search_find_or_createArcon(IArchimateModel currentModel, String name_but_also_identity, IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo, boolean mustBlockDefaultFolderAttribution) throws Throwable {
		// Revue M1 (réserve 1) — gating FEAT_0013 : la recherche-création Journey passe par ici
		// quelle que soit la chaîne appelante (palette, factory, TimeLine, commandes).
		requireJourneyFeatureActive();
		
		IArchimateConcept archConcept = null;
		try {
			archConcept =  ArchiEntityManager.INSTANCE.find_or_create_unique_ArchiConcept_ByName(currentModel, name_but_also_identity,IArcArchimateCst.IMPLEMENTATION_EVENT,  NO_DEFAULT_ARCHI_element,NO_DEFAULT_ARCHI_element,null, mustBlockDefaultFolderAttribution);
		}
		catch (NoSuchElementException ex) {
			IDiagramModelArchimateObject tempDmo  =  (IDiagramModelArchimateObject) new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcJourneyCommand()).getNewObject();
			if (dmo==null)  {
				dmo = tempDmo;
				archConcept = tempDmo.getArchimateConcept();
			}
			else {
				throw new IllegalStateException("None IDiagramModelArchimateObject was defined... neither from Palette, neithier from Menu or from a Factory: id of entity should be : " + name_but_also_identity);
			}
		}
			
		if (dmo==null) {
			// Exceptional case from the Menu (and not from the Palette)
			dmo = ArcArchiDiagramModelFactory.createDiagramModelArchimateObject((IArchimateElement) archConcept);
		}
		
		if (archConcept != null) {
			org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = ArcControllerOfJourney.updateArconView((IArchimateElement) archConcept,dmo);
			return lightArcon;
			
		}
		else throw new IllegalStateException("None IArchimateConcept was defined... neither from Palette, neithier from Menu or from a Factory: id of entity should be : " + name_but_also_identity);
	
		
		
	}
	// 
	/**
	 * L1 (R1) — Mise à jour de la VUE d'une Journey, SANS aucune mutation du concept.
	 *
	 * <p><b>Réouverture legacy = aucune mutation</b> : depuis E4, {@code new ArcJourney(el)}
	 * est un wrap sans effet de bord (ne renomme plus, ne migre plus les clés). On ne délègue
	 * PLUS à {@code ArcControllerOfTask.updateArconView} : son {@code new ArcTask(concept)}
	 * appelle {@code synchronizeAllProperties()+set_default_values()} qui RENOMMAIT la Journey
	 * avec le gabarit Task (« {date.now}_{client.name} Task ») et migrait les clés legacy.
	 * Seule la présentation DMO propre à Journey est appliquée ici.</p>
	 *
	 * <p>Le nommage Journey n'a lieu que sur les chemins de CRÉATION explicite
	 * ({@link #createArcon} → {@code change_or_update_form_from_arcType()}).</p>
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney updateArconView(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = new org.artec.doma.arcon.aspects.base.taskable.ArcJourney(archiElement);

		// Présentation Journey (couleurs historiques + label Taskable conditionnel E5),
		// appliquée directement : aucune écriture sur le concept (nom, doc, clés, profils).
		ArcJourney.forceLabelExpression(dmo);
		dmo.setFillColor("#ffb7b7");
		dmo.setLineColor("#ad7c7c");
		dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmo.setLineWidth(3);

		return (org.artec.doma.arcon.aspects.base.taskable.ArcJourney)lightArcon;
	}

	// ________________________________________________________________________________-
	// L1 (R2) — Déduplication ROBUSTE de la Journey du jour (legacy non normalisés)

	/**
	 * L1 (réserve R2) — Recherche la Journey du jour dans le modèle, SANS la créer et
	 * SANS muter quoi que ce soit, y compris lorsqu'elle est legacy non normalisée.
	 *
	 * <p>Depuis E4, {@code new ArcJourney(el)} ne renomme plus automatiquement : une Journey
	 * existante dont le nom n'est pas au pattern normalisé (« {date}_XYZ Journey ») n'était
	 * plus trouvée par la recherche par nom exact, ce qui créait des DOUBLONS de Journey
	 * quotidienne. Cette recherche robuste reconnaît une Journey existante par priorité :</p>
	 * <ol>
	 *   <li>nom exact normalisé du jour ({@link ArcJourney#give_ActualNameOfJourney()}) ;</li>
	 *   <li>Journey candidate (profil {@code arc.ArcJourney}, ou nom contenant « Journey »
	 *       — restreint au type {@link IImplementationEvent}, revue L1 R-d) ET datée du jour —
	 *       date inline dans le nom ({@link ArcJourney#retrieve_first__inline_date__in(String)})
	 *       ou propriété {@code task.Date}/{@code @task.Date} ;</li>
	 *   <li>profil {@code arc.ArcJourney} sans AUCUNE information de date (legacy non daté :
	 *       avant E4, il aurait été renommé à la date du jour lors de sa réouverture).</li>
	 * </ol>
	 *
	 * @param model modèle à inspecter (null → null)
	 * @return l'élément Journey du jour trouvé, ou null si aucun (l'appelant crée alors)
	 * @throws IllegalStateException si plusieurs candidates ambiguës au même niveau de priorité
	 */
	public static IArchimateElement findExistingJourneyOfDay(IArchimateModel model) {
		if (model == null) {
			return null;
		}
		String today = TemporalUtil.build_Now_YYYYtMMtDD();
		String normalizedName = ArcJourney.give_ActualNameOfJourney();

		IArchimateElement exactName = null;
		int exactNameCount = 0;
		IArchimateElement dated = null;
		int datedCount = 0;
		IArchimateElement undatedProfiled = null;
		int undatedProfiledCount = 0;

		for (IArchimateElement element : ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements()) {
			if (normalizedName.equals(element.getName())) {
				exactName = element;
				exactNameCount++;
				continue;
			}
			// Revue L1 R-c : le "instanceof ArcJourney" est SUPPRIMÉ — toujours faux : les
			// éléments du modèle sont des objets EMF, ArcJourney est un wrapper Control
			// (n'implémente pas IArchimateElement). Source de confusion Control/modèle.
			boolean profiled = hasJourneyProfile(element);
			if (!profiled && !isNamedJourney(element)) {
				continue;
			}
			if (isDatedOfDay(element, today)) {
				dated = element;
				datedCount++;
			} else if (profiled && hasNoDateInformation(element)) {
				undatedProfiled = element;
				undatedProfiledCount++;
			}
		}

		if (exactNameCount > 1) {
			throw new IllegalStateException("Ambiguïté : " + exactNameCount
					+ " éléments portent le nom normalisé de la Journey du jour ('" + normalizedName + "').");
		}
		if (exactName != null) {
			return exactName;
		}
		if (datedCount > 1) {
			throw new IllegalStateException("Ambiguïté : " + datedCount
					+ " Journeys candidates datées du jour ('" + today + "') dans le modèle (attendu : 1).");
		}
		if (dated != null) {
			return dated;
		}
		if (undatedProfiledCount > 1) {
			throw new IllegalStateException("Ambiguïté : " + undatedProfiledCount
					+ " Journeys profilées sans date dans le modèle (attendu : 1).");
		}
		return undatedProfiled;
	}

	/** Profil {@code arc.ArcJourney} porté par l'élément (détection par nom, profils homonymes inclus). */
	private static boolean hasJourneyProfile(IArchimateElement element) {
		if (element.getProfiles() == null) {
			return false;
		}
		for (IProfile profile : element.getProfiles()) {
			if (ArcJourney.PROFILE_NAME.equals(profile.getName())) {
				return true;
			}
		}
		return false;
	}

	/**
	 * Revue L1 R-d — Nom contenant le marqueur « Journey » (legacy non profilé mais nommé
	 * Journey), RESTREINT au type {@link IImplementationEvent} : sans ce contrôle de type,
	 * n'importe quel élément nommé « ... Journey ... » (ex. une note « Atelier Journey
	 * 2026-11-14 ») serait adopté comme Journey du jour et le DMO palette y serait re-pointé.
	 */
	private static boolean isNamedJourney(IArchimateElement element) {
		if (!(element instanceof IImplementationEvent)) {
			return false;
		}
		String name = element.getName();
		return name != null && name.contains("Journey");
	}

	/** Date du jour portée par le nom (inline) ou par la propriété {@code task.Date}/{@code @task.Date}. */
	private static boolean isDatedOfDay(IArchimateElement element, String today) {
		String name = element.getName();
		if (name != null && today.equals(ArcJourney.retrieve_first__inline_date__in(name))) {
			return true;
		}
		return today.equals(datePropertyValue(element));
	}

	/** Legacy sans aucune date : ni inline dans le nom, ni propriété {@code task.Date}. */
	private static boolean hasNoDateInformation(IArchimateElement element) {
		String name = element.getName();
		if (name != null && ArcJourney.retrieve_first__inline_date__in(name) != null) {
			return false;
		}
		return datePropertyValue(element) == null;
	}

	/**
	 * @return la valeur de {@code task.Date}/{@code @task.Date} tronquée à la date ISO
	 *         (10 premiers caractères), ou null si absente.
	 */
	private static String datePropertyValue(IArchimateElement element) {
		String canonical = ArcJourney.PROPERTY_DATE; // "@task.Date"
		String legacy = canonical.startsWith("@") ? canonical.substring(1) : canonical;
		for (IProperty property : element.getProperties()) {
			String key = property.getKey();
			if ((canonical.equals(key) || legacy.equals(key)) && property.getValue() != null) {
				String value = property.getValue();
				return value.length() >= 10 ? value.substring(0, 10) : value;
			}
		}
		return null;
	}

	/**
	 * Revue M1 (réserve 1) — garde de feature FEAT_0013 sur les chemins de CRÉATION Journey
	 * (createArcon, search_find_or_createArcon, createDMOOnArcon_Cmd) : couvre les chaînes
	 * hors palette/factory (TimeLine → ArchiEntityManager → commandes). Lève
	 * {@link IllegalStateException} si la feature est désactivée — cohérent avec les gardes
	 * métier déjà présentes dans ce contrôleur. Ne bloque PAS la simple réutilisation d'une
	 * Journey existante (findExistingJourneyOfDay / updateArconView, sans création).
	 */
	private static void requireJourneyFeatureActive() {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
			throw new IllegalStateException(
					"FEAT_0013 (Task/Journey) désactivée : création/recherche-création Journey refusée");
		}
	}

}
