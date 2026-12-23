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

	/**
	 * Applique une décoration visuelle à un DMO en fonction de son profil.
	 * 
	 * @param dmo     Le DMO à décorer.
	 * @param concept L'élément Archimate associé au DMO.
	 */
	public static void applyDecoration(IDiagramModelArchimateComponent dmao, IArchimateConcept concept) {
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
				ArcLightArcOnArchiElement newArcon = ArcSimplObservedFileArtefact.createArcon(concept, (IDiagramModelArchimateObject)dmao);
	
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
					ArcSimplObservedFileArtefact observer = ArcSimplObservedFileArtefact.updateArconView(concept, dmao);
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