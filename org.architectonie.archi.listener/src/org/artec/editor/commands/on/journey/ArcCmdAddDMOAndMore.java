package org.artec.editor.commands.on.journey;

import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.artec.editor.commands.ArcAbstractCmdAndMore;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateObject;

public class ArcCmdAddDMOAndMore extends ArcAbstractCmdAndMore {
	IDiagramModelArchimateObject dmo = null; 
	IArchimateElement archiElement = null;
	
	public ArcCmdAddDMOAndMore(IDiagramModelArchimateObject dmo, IArchimateElement archiElement) {
		this.dmo = dmo;
		this.archiElement = archiElement;
	}

	@Override
	public void execute() {
		super.execute();
		result = ArcControllerOfJourney.createDMOOnArcon(dmo, archiElement);
	}
	
	public IArcLightOn getResult() {
		return result;
	}
	
}