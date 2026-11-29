package org.artec.doma;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.archi.model.io.ArchiModelXmlExporter;
import org.artec.doma.arcon.ArcComputedWorkPoints;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.ArcTechnicalProcess;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.entities.ArcADR;
import org.artec.doma.arcon.entities.ArcContainerProjector;
import org.artec.doma.arcon.entities.ArcFeature;
import org.artec.doma.arcon.entities.ArcRisk;
import org.artec.doma.arcon.entities.ArcRiskMitigation;
import org.artec.doma.arcon.entities.ArcRiskRealisedResponse;

import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;

/**
 * 
 * 
 */
public class ArcArchiProfileUtils {

	public static IProfile createProfile() {
		return IArchimateFactory.eINSTANCE.createProfile();
	}

	// @Feature(FEAT_003 - Feature as Arc Application Fonction)
	public static IProfile ARC_PROFILE__FEATURE = new ArcFeature().createArcOnPrimaryProfile();
	public static IProfile ARC_PROFILE__TECHNICAL_PROCESS = new ArcTechnicalProcess().createArcOnPrimaryProfile();
	public static IProfile ARC_PROFILE__WP = new ArcProjectWorkPackage().createArcOnPrimaryProfile();
	public static IProfile ARC_PROFILE__JIRA = new ArcJiraEvent().createArcOnPrimaryProfile();
	public static IProfile ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED = new ArcSimplObservedFileArtefact().createArcOnPrimaryProfile();
	public static IProfile ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED = new ArcSimplePeriObservedFileArtefact().createArcOnPrimaryProfile();

	//@FEAT_0013 - Support des 'Journey'
	public static IProfile ARC_PROFILE__JOURNEY = new ArcJourney().createArcOnPrimaryProfile();

	//@FEAT_0016_2 - Support des 'Task'
	public static IProfile ARC_PROFILE__TASK = new ArcTask().createArcOnPrimaryProfile();

	//@FEAT_0017_2 
	public static IProfile ARC_PROFILE__COMPUTED_W = new ArcComputedWorkPoints().createArcOnPrimaryProfile();
	
	
	// @Feature(FEAT_024 - Risk as Arc Constraint / Archi Constraint)
	public static IProfile ARC_PROFILE__RISK = new ArcRisk().createArcOnPrimaryProfile();
	// @Feature(Risk mitigation as Arc Constraint)
	public static IProfile ARC_PROFILE__RISK_MITIGATION = new ArcRiskMitigation().createArcOnPrimaryProfile();
	// @Feature(Risk realised response as Arc Constraint)
	public static IProfile ARC_PROFILE__RISK_REALISED_RESPONSE = new ArcRiskRealisedResponse().createArcOnPrimaryProfile();
	
	
	// @Feature(Container Projector as Arc Grouping — aspect projectionable IArcProjectionAble)
	public static IProfile ARC_PROFILE__CONTAINER_PROJECTOR = new ArcContainerProjector().createArcOnPrimaryProfile();

	// @Feature(FEAT_028 - ADR as Arc Outcome/Driver)
	public static IProfile ARC_PROFILE__ADR = new ArcADR().createArcOnPrimaryProfile();

	
	public static List<IProfile> ARC_PROFILES = new ArrayList<IProfile>();
	
	static {
		ARC_PROFILES.add(ARC_PROFILE__FEATURE);
		ARC_PROFILES.add(ARC_PROFILE__WP);
		ARC_PROFILES.add(ARC_PROFILE__JIRA);
		ARC_PROFILES.add(ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED);		
		ARC_PROFILES.add(ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED);	
		ARC_PROFILES.add(ARC_PROFILE__TECHNICAL_PROCESS);
		//@FEAT_0013 - Support des 'Journey'
		ARC_PROFILES.add(ARC_PROFILE__JOURNEY);
		ARC_PROFILES.add(ARC_PROFILE__TASK);
		//ARC_PROFILES.add(ARC_PROFILE__COMPUTED_W);
		
		ARC_PROFILES.add(ARC_PROFILE__RISK);
		ARC_PROFILES.add(ARC_PROFILE__RISK_MITIGATION);
		ARC_PROFILES.add(ARC_PROFILE__RISK_REALISED_RESPONSE);
		
		ARC_PROFILES.add(ARC_PROFILE__CONTAINER_PROJECTOR);

		ARC_PROFILES.add(ARC_PROFILE__ADR);
	}
	/**
	 * 
	 * @param arcModel
	 */
	public static void attributProfilesOnArcModel(ArcModel arcModel) {
		attributProfilesOnModel(arcModel.getArchimateModel());
	}

	/**
	 * 
	 * @param model not null
	 */
	public static void attributProfilesOnModel(IArchimateModel model) {
		registryProfileOnModel(model, ARC_PROFILE__FEATURE);
		registryProfileOnModel(model, ARC_PROFILE__WP);
		registryProfileOnModel(model, ARC_PROFILE__JIRA);
		registryProfileOnModel(model, ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED);
		registryProfileOnModel(model, ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED);
		registryProfileOnModel(model, ARC_PROFILE__TECHNICAL_PROCESS);
		//@FEAT_0013 - Support des 'Journey'
		registryProfileOnModel(model, ARC_PROFILE__JOURNEY);
		registryProfileOnModel(model, ARC_PROFILE__TASK);
		// registryProfileOnModel(model, ARC_PROFILE__COMPUTED_W);
		
		registryProfileOnModel(model, ARC_PROFILE__RISK);
		registryProfileOnModel(model, ARC_PROFILE__RISK_MITIGATION);
		registryProfileOnModel(model, ARC_PROFILE__RISK_REALISED_RESPONSE);
		
		registryProfileOnModel(model, ARC_PROFILE__CONTAINER_PROJECTOR);
		if (ArcFeatures.isActive(ArcFeatureId.FEAT_028_ADR)) {
			registryProfileOnModel(model, ARC_PROFILE__ADR);
		}
	}
	
	public static void registryProfileOnModel(IArchimateModel model, IProfile profile) {
		model.getProfiles().add(profile);

		// Pose l'imagePath sur le profil (IProfile étend IDiagramModelImageProvider) :
		// déduit de la classe d'entité associée au nom du profil (ex. arc.ArcRisk → ArcRisk.ICON_ARC),
		// converti de "img/..." vers "images/..." pour la convention des archives .archimate.
		if (profile.getImagePath() == null || profile.getImagePath().isEmpty()) {
			String imagePath = ArchiModelXmlExporter.getProfileImagePath(profile.getName());
			if (imagePath != null && !imagePath.isEmpty()) {
				profile.setImagePath(imagePath);
			}
		}
		
		// Charge les octets de l'image dans l'ArchiveManager du modèle (y compris sur un modèle
		// créé en mémoire) pour que ProfilesManagerDialog puisse afficher la preview du profil
		// via IArchiveManager.createImage(imagePath).
		ArchiModelUtils.loadImageIntoArchiveManager(model, profile.getImagePath());
	}
	
	/**
     * Vérifie si un profil avec le nom et le type de concept donnés existe dans une liste de profils.
     *
     * @param profiles La liste des profils à parcourir.
     * @param profileName Le nom du profil à rechercher.
     * @param conceptType Le type de concept du profil à rechercher.
     * @return true si le profil est trouvé, false sinon.
     */
    public static boolean containsProfile(List<IProfile> profiles, String profileName, String conceptType) {
        if (profiles == null || profileName == null || conceptType == null) {
            return false;
        }

        return profiles.stream()
                .anyMatch(profile ->
                    profileName.equals(profile.getName()) &&
                    conceptType.equals(profile.getConceptType())
                );
        
       
    }
    
    /**
     * Retourne la liste des profils de 'profilesToFind' qui existent dans 'allProfiles'.
     * @param allProfiles Liste de tous les profils disponibles.
     * @param profilesToFind Liste des profils à rechercher.
     * @return Liste des profils correspondants (intersection).
     */
    public static List<IProfile> findMatchingProfiles(List<IProfile> allProfiles, List<IProfile> profilesToFind) {
        if (allProfiles == null || profilesToFind == null) {
            return List.of(); // Retourne une liste vide si l'une des listes est null
        }

        return profilesToFind.stream()
                .filter(profileToFind ->
                    containsProfile(allProfiles, profileToFind.getName(), profileToFind.getConceptType())
                )
                .collect(Collectors.toList());
    }
    
    
    
}
