package org.architectonie.archi.proprio.commander;

import org.artec.features.time.AddNowOnTimeLineAction;
import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;


public class AddNowOnTimeLineHandler extends AbstractHandler {

    private AddNowOnTimeLineAction action;

    public AddNowOnTimeLineHandler() {
		

    }

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
    	IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindow(event);
    	
        this.action = (AddNowOnTimeLineAction) AddNowOnTimeLineAction.INSTANCE;
        // this.action.setWorkbenchWindow(window);
        action.executeAction();
        return null;
    }
}