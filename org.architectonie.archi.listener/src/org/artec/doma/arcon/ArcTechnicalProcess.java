package org.artec.doma.arcon;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.base.abs.IArcImages;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;

/**
 * FEAT_003_1 - Arcon de   Commande / Technical Process
 */
public class ArcTechnicalProcess extends ArcLightArcOnArchiElement {

	
	  
	public static final String LINE_GREEN_EXECUTABLE_22AA22 = "#22AA22";
	public static final String FILL_GREEN_EXECUTABLE_33CC33 = "#33CC33";
	public final static String ARC_TYPE = "ArcTechnicalProcess";
	private static final String ARC_PRIMARY_PROFILE_NAME = ARC_PREFIC_DOT + ARC_TYPE;
	
	public final static int ARC_TYPE__ID = IArchimatePackage.TECHNOLOGY_PROCESS; // 47 (* 1000 + 1; // 98001
	   
	
    public static final String PROPERTY_STATUT = "TechnicalProcess.Statut";
    

	   
	public static String ICON_ARC = IArcImages.IMGPATH
			+ "technical-process_technology-process@2x2.png"; //$NON-NLS-1$
	public static String ICON_ARC_2X = IArcImages.IMGPATH
			+ "technical-process_technology-process@2x2.png"; //$NON-NLS-1$

	
    public ArcTechnicalProcess() {
        super();

    }
    
	public ArcTechnicalProcess(IArchimateElement archimateElement) {
		super(archimateElement);
		this.synchronizeAllProperties();
	}
	
    @Override
	public IProfile createArcOnPrimaryProfile() {
	    IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
	    profile.setName(ARC_PRIMARY_PROFILE_NAME);
        String conceptType1 = IArchimatePackage.eINSTANCE.getTechnologyProcess().getName();
	    profile.setConceptType(conceptType1);
	    return profile;
	}
    
	public static ArcTechnicalProcess createArcon(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		ArcLightArcOnArchiElement lightArcon = new ArcTechnicalProcess(archiElement);
		if (lightArcon.getProperty(PROPERTY_STATUT)==null || lightArcon.getProperty(PROPERTY_STATUT).isEmpty()) {
			lightArcon.setArobasedProperty(ArcTechnicalProcess.PROPERTY_STATUT, "Backloged");
		}
		dmo.setFillColor(FILL_GREEN_EXECUTABLE_33CC33);
		dmo.setLineColor(LINE_GREEN_EXECUTABLE_22AA22);
		dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmo.setLineWidth(3);

		return (ArcTechnicalProcess)lightArcon;
	}

}
