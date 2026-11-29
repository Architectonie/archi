package org.artec.editor.commands;

import org.artec.commands.ArcCmdArchiPropertiesSetNaturalNamespace;
import org.artec.doma.arcon.abs.ArcNaming;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.commands.State;

import com.archimatetool.model.IArchimateModel;;

public class ArcHandlerSetNaturalNamespace extends ArcAbstractHandlerWithState {

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {

		IArchimateModel model = ArcArchimateViewUtils.getActiveModel();

		ArcAbstractCommand action = new ArcCmdArchiPropertiesSetNaturalNamespace(model, ArcNaming.DEFAULT_NAMESPACE);
		if (action.canExecute()) {
			action.execute();
		}
		return action;

	}

	@Override
	public void handleStateChange(State state, Object oldValue) {

	}

}