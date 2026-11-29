package org.artec.doma.arcon.aspects.base.observable.base;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.base.abs.IArcImages;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;

/**
 * 
 */
public class ArcSimplePeriObservedFileArtefact extends ArcSimplObservedFileArtefact {


	public final static String ARC_TYPE = "ArcSimplePeriObservedFileArtefact";
	private static final String MY_ARC_PRIMARY_PROFILE_NAME = ARC_PREFIC_DOT + ARC_TYPE;
	
	public static String ICON_ARC = IArcImages.IMGPATH
			+ "folder_stpatrik_folde_13092.32.png"; //$NON-NLS-1$
	public static String ICON_ARC_2X = IArcImages.IMGPATH
			+ "folder_stpatrik_folde_13092.32.png"; //$NON-NLS-1$
	
	public static final String PROPERTY_PERIOD = "Obs.period";
	
	public ArcSimplePeriObservedFileArtefact() {
		super();

	}

	public ArcSimplePeriObservedFileArtefact(IArchimateElement archimateElement) {
		super(archimateElement);

	}
	
	
	@Override
	public IProfile createArcOnPrimaryProfile() {
		IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
		profile.setName(MY_ARC_PRIMARY_PROFILE_NAME);
		String conceptType1 = IArchimatePackage.eINSTANCE.getArtifact().getName();
		profile.setConceptType(conceptType1);
		return profile;
	}
	
	
	public static ArcSimplePeriObservedFileArtefact createArcon(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplePeriObservedFileArtefact(archiElement);

		init_or_reint_uri(lightArcon);
		
		dmo.setFillColor("#98BD82");
		dmo.setLineColor("#3A7844");
		dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmo.setLineWidth(3);

		lightArcon.feedback_on__execute_one_observation(dmo);

		return (ArcSimplePeriObservedFileArtefact)lightArcon;
	}
	
	public static ArcLightArcOnArchiElement createArconGeneric(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		return ArcSimplePeriObservedFileArtefact.createArcon(archiElement,dmo);
	}
}
