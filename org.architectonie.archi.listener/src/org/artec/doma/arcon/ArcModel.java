package org.artec.doma.arcon;

import org.artec.doma.ArcArchiProfileUtils;
import org.artec.doma.arcon.base.ArcLightArcOnArchimateModel;
import org.artec.doma.arcon.base.abs.IArcImages;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.impl.ArchimatePackage;

public class ArcModel extends ArcLightArcOnArchimateModel {

	public static final String ARC_TYPE = "ArcModel";
	public static final int ARC_TYPE__ID = ArchimatePackage.ARCHIMATE_MODEL; // Utilisez l'ID approprié pour un modèle

	
	public static final String PROPERTY_NAME = "arc.name";
	public static final String PROPERTY_DESCRIPTION = "arc.description";

	public static final String ARC_PROPERTY_AROBASE_NAME = "@arc.name";
	
	public static String ICON_ARC = IArcImages.IMGPATH + "new_model_design_vector_78426.32.png";
	public static String ICON_ARC_2X = IArcImages.IMGPATH + "new_model_design_vector_78426.32.png";

	public static String MSG_CREATE_TOOLTIPS = org.artec.doma.Messages.Create_NewModel;
	public static String MSG_CREATE_DESCRIPTION = org.artec.doma.Messages.Create_NewModel;

	/**
	 * 
	 * @param model
	 */
	public ArcModel(IArchimateModel model) {
		super(model);
		ArcArchiProfileUtils.attributProfilesOnModel(getArchimateModel()); // le ArcModel du listener n'est pas celui du module : on attribue sur le IArchimateModel sous-jacent
		this.synchronizeAllProperties();
	}

}