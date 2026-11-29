package org.artec.editor.commands.on.journey;

import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.artec.editor.commands.ArcAbstractCmdAndMore;

import com.archimatetool.model.IArchimateModel;

public class ArcCmdSearchOrCreate extends ArcAbstractCmdAndMore {

	IArchimateModel currentModel;
	String name_but_also_identity;
	
	public ArcCmdSearchOrCreate(IArchimateModel currentModel, String name_but_also_identity) {
		super();
		this.currentModel = currentModel;
		this.name_but_also_identity = name_but_also_identity;
	}

	@Override
	public void execute() {
		super.execute();
		try {
			result = ArcControllerOfJourney.search_find_or_createArcon(currentModel, name_but_also_identity);
		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
	
	public IArcLightOn getResult() {
		return result;
	}
	
}
