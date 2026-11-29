package org.artec.editor.commands;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;;

/**
 * @Action : new Arc Model 
 * #FEAT_022.1.1. - Arc Model .new
 */
public class ArcHandlerNewArcModelViewableHandler extends AbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {

		ArcCmdNewArcModelViewableCommand action = new ArcCmdNewArcModelViewableCommand();
		action.execute();
		return action;

	}

}