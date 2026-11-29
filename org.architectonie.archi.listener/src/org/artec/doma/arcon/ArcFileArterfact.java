package org.artec.doma.arcon;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.base.abs.IArcImages;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IProfile;

/**
 * 
 */
public class ArcFileArterfact extends ArcLightArcOnArchiElement {

	
	  
	public final static String ARC_TYPE = "ArcFileArterfact";
	private static final String ARC_PRIMARY_PROFILE_NAME = ARC_PREFIC_DOT + ARC_TYPE;
	
	public final static int ARC_TYPE__ID = IArchimatePackage.ARTIFACT; // 47 (* 1000 + 1; // 98001
	   
	
    public static final String PROPERTY_URI = "uri";
    

	   
	public static String ICON_ARC = IArcImages.IMGPATH
			+ "file_simple_artefact_file_77925.32.png"; //$NON-NLS-1$
	public static String ICON_ARC_2X = IArcImages.IMGPATH
			+ "file_simple_artefact_file_77925.64.png"; //$NON-NLS-1$

	/**
	 * Required for Profil Management
	 */
    protected ArcFileArterfact() {
        super();

    }
    
	public ArcFileArterfact(IArchimateConcept archimateConcept) {
		super(archimateConcept);
		this.synchronizeAllProperties();
	}
	
    @Override
	public IProfile createArcOnPrimaryProfile() {
	    IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
	    profile.setName(ARC_PRIMARY_PROFILE_NAME);
        String conceptType1 = IArchimatePackage.eINSTANCE.getImplementationEvent().getName();
	    profile.setConceptType(conceptType1);
	    return profile;
	}

}
