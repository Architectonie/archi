package org.artec.doma.arcon.impl.profile;

import java.util.List;

import org.artec.doma.ArcArchiProfileUtils;
import org.artec.doma.arcon.ArcComputedWorkPoints;
import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.IArcComputedWorkPointable;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.artec.doma.arcon.aspects.commandable.ArcCommandEd;
import org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble;
import org.artec.doma.arcon.aspects.commandable.ArcCommandAbleViews;
import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfTask;
import org.artec.doma.arcon.entities.ArcFeature;
import org.artec.activators.ArcPluginLogger;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;

/**
 * 
 */
public class ArcProfileDecoratorUtils {

	/** Lot R1 — logger pour le traçage du refresh forcé (soumission Iridium). */
	static org.apache.commons.logging.Log LOGGER = ArcPluginLogger.getLogger(ArcProfileDecoratorUtils.class);

	/**
	 * Applique une décoration visuelle à un DMO en fonction de son profil.
	 * 
	 * @param dmo     Le DMO à décorer.
	 * @param concept L'élément Archimate associé au DMO.
	 */
	public static void applyDecoration(IDiagramModelArchimateComponent dmao, IArchimateConcept concept) {
		applyDecoration(dmao, concept, false);
	}

	/**
	 * Lot R1 (2026-12-23) — applyDecoration avec mode <b>forceObservable</b> : pour un
	 * Observable, l'observation est soumise au pool <b>Iridium</b> (manager global existant
	 * {@code ArcIridiumManager}, aucun nouveau thread manager) avec observation <b>forcée</b>
	 * (bypass du throttle de pression) ; le feedback DMO est ré-appliqué sur le thread UI
	 * via {@code Display.asyncExec}. Utilisé par « Refresh Selected DMO ».
	 */
	public static void applyDecoration(IDiagramModelArchimateComponent dmao, IArchimateConcept concept,
			boolean forceObservable) {
		if (concept == null || dmao == null) {
			return;
		}

		// Lot 4B2 : un legacy TaskEvent est rouvert/décoré, jamais initialisé par ce chemin.
		// Les constructeurs Task/Journey et pack() peuvent écrire nom, documentation,
		// identité et défauts ; ils sont réservés à une création explicite (lot 4E).
		// Par protection, ce retour anticipé suspend aussi les autres décorations
		// automatiques sur un multi-profil TaskEvent : elles pourraient réinitialiser
		// le concept via leurs propres createArcon/updateArconView. Ce veto visuel
		// temporaire devra être réévalué lors de la migration des factories (lot 4E).
		if (concept instanceof ArcTaskEvent
				|| IArcTaskAble.hasProfile(concept, IArcTaskAble.PROFILE_ARC_TASK_EVENT)) {
			decorateLegacyTaskEvent(concept, dmao);
			return;
		}

		// Récupérer les profils de l'élément
		List<IProfile> profiles = concept.getProfiles(); // ArcDiagramModelArchimateObjectUtils.getArchimateElement(dmao).getProfiles();
		boolean isTaskabled = false;
		boolean isObserved = false;
		boolean isComputedWork = false;
		boolean isCCommanded = false;
		
		if (profiles != null && !profiles.isEmpty()) {

			// Filtrer les profils correspondants à vos profils personnalisés (ARC_PROFILES)
			List<IProfile> matchingProfiles = ArcArchiProfileUtils.findMatchingProfiles(profiles,
					ArcArchiProfileUtils.ARC_PROFILES);
	
			if (matchingProfiles == null || matchingProfiles.isEmpty()) {
				// Si aucun profil ARC_PROFILES ne correspond, la détection Taskable
				// est tentée avant ce return, sans changer le comportement des autres
				// profils inconnus. Le veto TaskEvent ci-dessus reste prioritaire.
				ArcControllerOfTask.updateTaskableArconView(concept, dmao);
				return;
			}
	
			// Appliquer la décoration en fonction du profil
			IProfile mainProfile = matchingProfiles.get(0);
			String profileName = mainProfile.getName();
			if (profileName.equals(ArcArchiProfileUtils.ARC_PROFILE__FEATURE.getName())) {
				ArcLightArcOnArchiElement newArcon = ArcFeature.createArcon((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
			} else if (profileName.equals(org.architectonie.archi.listener.Startup.ARC_PROFILE__TECHNICAL_PROCESS.getName())) {
				// @FEAT_041 — lot M2 (2026-12-23) : décoration Technical Process gateée (défaut active).
				if (org.artec.archi.model.feature.ArcFeatures.isActive(
						org.artec.archi.model.feature.ArcFeatureId.FEAT_041_TECHNICAL_PROCESS)) {
					ArcLightArcOnArchiElement newArcon = ArcTechnicalProcess.createArcon((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
				}
			} else if (profileName.equals(org.architectonie.archi.listener.Startup.ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED.getName())) {
				isObserved = true;
				// Lot R1 — refresh manuel forcé : observation soumise au pool Iridium.
				if (forceObservable && dmao instanceof IDiagramModelArchimateObject dmo) {
					submitForcedObservation(dmo, concept);
				} else {
					ArcLightArcOnArchiElement newArcon = ArcSimplObservedFileArtefact.createArcon(concept, (IDiagramModelArchimateObject)dmao);
				}
	
			} else if (profileName.equals(org.architectonie.archi.listener.Startup.ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED.getName())) {
				isObserved = true;
				ArcSimplePeriObservedFileArtefact newArcon = ArcSimplePeriObservedFileArtefact.createArcon((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
			} else if (profileName.equals(org.architectonie.archi.listener.Startup.ARC_PROFILE__WP.getName())) {
				ArcProjectWorkPackage newWP = ArcProjectWorkPackage.createArcon((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
			}
			// @FEAT_0013 - Support des 'Journey'
			else if (profileName.equals(ArcArchiProfileUtils.ARC_PROFILE__JOURNEY.getName())) {
				isTaskabled = true;
				ArcJourney newJ = ArcControllerOfJourney.updateArconView((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
			}
			// @FEAT_0013 - Support des 'ArctTask'
			else if (profileName.equals(ArcArchiProfileUtils.ARC_PROFILE__TASK.getName())) {
				isTaskabled = true;
				ArcTask newTask = ArcControllerOfTask.updateArconView((IArchimateElement)concept, (IDiagramModelArchimateObject)dmao);
			}
		}

		// Entités "Controlled Archi Concept" (profils arc.ArcRisk, arc.ArcRiskMitigation,
		// arc.ArcRiskRealisedResponse) : PAS de createArcon legacy ici — initialisation
		// générique via la façade : identité naturelle + peuplement par aspect + strip
		// (seul l'attribut maître de chaque aspect reste persisté, ex. @risk.Status).
		//
		// L1 : pack() est une INITIALISATION (identité naturelle + défauts + strip) — une
		// action de création, pas une décoration. Il ne doit pas muter une réouverture
		// legacy : les profils dont le Refactor est désactivé pendant la migration
		// progressive (arc.ArcJourney et arc.ArcTaskEvent, cf.
		// ArcGenericArchifieds.REFACTOR_DISABLED_PROFILE_NAMES, arbitrage E4/E5) sont exclus
		// par isRefactorEnabled. Sans cette garde, une Journey legacy rouverte se voyait
		// poser @natural.Id et ses valeurs par défaut à la simple ouverture d'un diagramme.
		if (concept instanceof IArchimateElement el && ArcGenericArchifieds.isAdapted(el)
				&& ArcGenericArchifieds.isRefactorEnabled(el)) {
			ArcGenericArchifieds.wrap(el).edit().pack();
		}


		// @FEAT_0016_1 : Observability etendue à un observable
		if (!isObserved) {
			Class obs_subTypeClassHandler = IArcResourceSimplObservable.isAbleViaSubArcType(concept);
			if (obs_subTypeClassHandler != null) {
				if (obs_subTypeClassHandler == ArcSimplObservedFileArtefact.class) {
					// Lot R1 — refresh manuel forcé : observation soumise au pool Iridium.
					if (forceObservable && dmao instanceof IDiagramModelArchimateObject dmo) {
						submitForcedObservation(dmo, concept);
					} else {
						ArcSimplObservedFileArtefact observer = ArcSimplObservedFileArtefact.updateArconView(concept, dmao);
					}
				}
			}
		}
		if (!isTaskabled) {
			// 2.2 : dispatch commun Task / TaskEvent / Journey, également utilisé
			// par CompletingTaskAction pour préserver la présentation de chaque type.
			ArcControllerOfTask.updateTaskableArconView(concept, dmao);
		}
		if (!isComputedWork) {
			Class work_ClassHandler = IArcComputedWorkPointable.isAbleViaSubArcType(concept);
			if (work_ClassHandler != null) {
				if (work_ClassHandler == ArcComputedWorkPoints.class) {
					ArcComputedWorkPoints tasker = ArcComputedWorkPoints.updateArconView(concept, dmao);
				}
			}
		}
		if (!isCCommanded) {
			Class work_ClassHandler = ArcCommandAbleViews.isReallyCommandAble(concept);
			if (work_ClassHandler != null) {
				if (work_ClassHandler == ArcCommandEd.class) {
					ArcCommandEd tasker = ArcCommandAbleViews.updateArconView(concept, dmao);
				}
			}
		}

	}

	/**
	 * Lot R1 (2026-12-23) — soumet une observation <b>forcée</b> au pool <b>Iridium</b>
	 * (manager global existant {@code ArcIridiumManager} — aucun nouveau thread manager).
	 *
	 * <p>Lot R3 (2026-12-23) — correctif « Invalid thread access » (SWTException) :
	 * les écritures EMF faites depuis le pool ({@code init_or_reint_uri}, Obs.update,
	 * Obs.status) déclenchaient des notifications synchrones qui réveillaient les
	 * listeners Archi/GEF sur le mauvais thread. Désormais la chaîne est séparée en
	 * deux phases : <b>thread UI</b> = construction (attache un adapter EMF) +
	 * {@code init_or_reint_uri} + persistance des écritures différées
	 * ({@code persistIOResult}) + feedback DMO + logs ; <b>pool Iridium</b> =
	 * {@code executeOneObservationIO(true)} : lectures + I/O pure, AUCUNE écriture EMF.
	 * Les exceptions sont catchées et tracées au lieu de tuer silencieusement le refresh.
	 */
	private static void submitForcedObservation(IDiagramModelArchimateObject dmo, IArchimateConcept concept) {
		org.eclipse.swt.widgets.Display display = org.eclipse.swt.widgets.Display.getDefault();
		ArcPluginLogger.logToView("Refresh DMO",
				"# observation FORCÉE soumise au pool Iridium pour « " + concept.getName() + " »");
		// Phase UI n°1 (lot R3) : construction + init_or_reint_uri — écritures EMF et
		// attachement d'adapter sur le thread UI (syncExec si l'appelant n'y est pas).
		final ArcSimplObservedFileArtefact[] holder = new ArcSimplObservedFileArtefact[1];
		runOnUIThreadAndWait(display, () -> {
			holder[0] = new ArcSimplObservedFileArtefact(concept);
			ArcSimplObservedFileArtefact.init_or_reint_uri(holder[0]);
		});
		ArcSimplObservedFileArtefact arcon = holder[0];
		org.artec.hexa.iridium.ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
			try {
				// Phase pool (lot R3) : lectures + I/O pure, AUCUNE écriture EMF.
				ArcSimplObservedFileArtefact.ObservationIOResult io = arcon.executeOneObservationIO(true);
				display.asyncExec(() -> {
					try {
						// Phase UI n°2 (lot R3) : écritures EMF différées + feedback + logs.
						arcon.persistIOResult(io);
						arcon.applyObservationFeedback(dmo, io.event);
						ArcPluginLogger.logToView("Refresh DMO",
								"# observation forcée appliquée sur « " + concept.getName() + " » (statut "
										+ arcon.getLastObservationStatus() + ")");
					} catch (Exception e) {
						dmo.setIconColor(org.artec.doma.arcon.abs.IArcLightOn.FEEDBACK__COLOR_ERROR);
						ArcPluginLogger.logToView("Refresh DMO",
								"# ÉCHEC observation forcée sur « " + concept.getName() + " » : " + e.getMessage());
						LOGGER.warn("Refresh DMO forcé en échec sur " + concept.getName(), e);
					}
				});
			} catch (Exception e) {
				display.asyncExec(() -> {
					// Lot R3 : le statut FAILURE (avant écrit dans le catch d'execute_one_observation,
					// donc depuis le pool) est persisté ici, sur le thread UI.
					try {
						arcon.setLastObservationStatus(IArcResourceSimplObservable.STATUS_FAILURE);
					} catch (Exception persistError) {
						LOGGER.warn("Persistance du statut FAILURE impossible sur " + concept.getName(), persistError);
					}
					dmo.setIconColor(org.artec.doma.arcon.abs.IArcLightOn.FEEDBACK__COLOR_ERROR);
					ArcPluginLogger.logToView("Refresh DMO",
							"# ÉCHEC observation forcée sur « " + concept.getName() + " » : " + e.getMessage());
					LOGGER.warn("Refresh DMO forcé en échec sur " + concept.getName(), e);
				});
			}
		});
	}

	/**
	 * Lot R3 — exécute le runnable sur le thread UI : directement si l'appelant y est
	 * déjà, sinon via {@code Display.syncExec} (bloquant pour l'appelant, sans risque
	 * de deadlock ici car le thread UI n'attend jamais le pool dans cette chaîne).
	 */
	private static void runOnUIThreadAndWait(org.eclipse.swt.widgets.Display display, Runnable r) {
		if (display == null || display.isDisposed()) {
			r.run();
			return;
		}
		if (org.eclipse.swt.widgets.Display.getCurrent() == display) {
			r.run();
		} else {
			display.syncExec(r);
		}
	}

	/**
	 * Présente un legacy TaskEvent sans instancier de Control métier et sans écrire
	 * dans le concept. Journey reste prioritaire lorsqu'il coexiste avec TaskEvent.
	 */
	private static void decorateLegacyTaskEvent(IArchimateConcept concept,
			IDiagramModelArchimateComponent dmao) {
		if (!(dmao instanceof IDiagramModelArchimateObject dmo)) {
			return;
		}
		if (IArcTaskAble.hasProfile(concept, IArcTaskAble.PROFILE_ARC_JOURNEY)) {
			ArcTask.forceLabelExpression(dmo);
			dmo.setFillColor("#ffb7b7");
			dmo.setLineColor("#ad7c7c");
		} else {
			dmo.setFillColor("#A55BF0");
			dmo.setLineColor("#441A6E");
		}
		dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmo.setLineWidth(3);
	}
}