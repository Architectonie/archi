package org.artec.commands;

import org.artec.doma.arcon.abs.ArcNaming;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ArchimateFactory;

public class ArcCmdArchiPropertiesSetNaturalNamespace extends ArcCmdSetUniqueCustomProperty {

	public ArcCmdArchiPropertiesSetNaturalNamespace(IProperties model, String newValue) {
		super(model, ArcNaming.NATURAL_Namespace, newValue);
	}

	@Override
	public void execute() {
		IProperty retrieved = ArcArchiProperties.findPropertyByKey(model, ArcNaming.NATURAL_Namespace);
		if (retrieved != null) {
			retrieved.setValue(value);
		} else {
			retrieved = ArchimateFactory.eINSTANCE.createProperty(ArcNaming.NATURAL_Namespace, value);
			model.getProperties().add(retrieved);
		}

	}

}
