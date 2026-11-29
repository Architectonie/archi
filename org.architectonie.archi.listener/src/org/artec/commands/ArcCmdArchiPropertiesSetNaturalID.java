package org.artec.commands;

import org.artec.doma.arcon.abs.ArcNaming;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ArchimateFactory;

public class ArcCmdArchiPropertiesSetNaturalID extends ArcCmdSetUniqueCustomProperty {

	public ArcCmdArchiPropertiesSetNaturalID(IProperties model, String newValue) {
		super(model, ArcNaming.NATURAL_ID, newValue);
	}

	@Override
	public void execute() {
		IProperty retrieved = ArcArchiProperties.findPropertyByKey(model, ArcNaming.NATURAL_ID);
		if (retrieved != null) {
			retrieved.setValue(value);
		} else {
			retrieved = ArchimateFactory.eINSTANCE.createProperty(ArcNaming.NATURAL_ID, value);
			model.getProperties().add(retrieved);
		}

	}

}
