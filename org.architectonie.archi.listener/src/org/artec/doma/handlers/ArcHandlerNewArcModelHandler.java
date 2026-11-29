package org.artec.doma.handlers;

import org.artec.doma.arcon.abs.ArcNaming;
import org.artec.editor.commands.ArcCmdNewArcModelCommand;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;

import com.archimatetool.model.impl.ArchimateFactory;;

public class ArcHandlerNewArcModelHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		ArcCmdNewArcModelCommand action = new ArcCmdNewArcModelCommand(
				ArchimateFactory.eINSTANCE.createProperty(ArcNaming.NATURAL_Origin, "CLI"));
		action.execute();
		return action;

	}

}