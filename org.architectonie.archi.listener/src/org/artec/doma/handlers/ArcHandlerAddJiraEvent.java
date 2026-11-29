package org.artec.doma.handlers;

import org.artec.commands.ArcCmdAddJiraEvent;
import org.artec.editor.commands.ArcAbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.gef.commands.CommandStack;

public class ArcHandlerAddJiraEvent extends ArcAbstractHandler {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		// @TODO FEAT_005 : Execute a Task Event
		CommandStack commandStack = null; // getAdapter(CommandAStack.class).
		if (commandStack != null) {
			ArcCmdAddJiraEvent cmd = new ArcCmdAddJiraEvent();
			commandStack.execute(cmd);
		}
		return null;
	}
}