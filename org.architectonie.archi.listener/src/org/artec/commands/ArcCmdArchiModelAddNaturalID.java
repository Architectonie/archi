package org.artec.commands;

import org.artec.doma.arcon.abs.ArcNaming;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.impl.ArchimateFactory;

public class ArcCmdArchiModelAddNaturalID extends ArcCmdAddCustomProperty {

	public ArcCmdArchiModelAddNaturalID(IArchimateModel model) {
		super(model, ArchimateFactory.eINSTANCE.createProperty(ArcNaming.NATURAL_ID, model.getName()));
	}
}
