package org.artec.doma.view;

import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.artec.doma.arcon.IArcPackage;
import org.artec.editor.actions.ArcNewArchimateModelAction;
import org.artec.editor.commands.ArcCmdNewArcModelViewableCommand;
import org.artec.editor.commands.ArcCmdNewArchimateEmptyModelViewableCommand;

import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.model.IArchimateModel;

public class ArcArchimateViewUtils {

	/**
	 * @return
	 */
	public static final Object createArcModel_but_Vieweable_via_Command() {
		Object fromArchi;
		// Case of Arch model !
		fromArchi = IArcPackage.eINSTANCE.getArchimateModel();
	
		ArcCmdNewArcModelViewableCommand cmd = new ArcCmdNewArcModelViewableCommand();
		cmd.execute();
	
		ArcCmdNewArchimateEmptyModelViewableCommand subCmd = (ArcCmdNewArchimateEmptyModelViewableCommand) cmd
				.getCommands().get(0);
		IArchimateModel model = ((ArcCmdNewArchimateEmptyModelViewableCommand) subCmd).getModel();
	
		fromArchi = model;
		return fromArchi;
	}

	public static void createANewModel_andUI_it() {
		ArcNewArchimateModelAction action = new ArcNewArchimateModelAction();
		action.run();
	}

	public static IArchimateModel getActiveModel() {
		ArchimateDiagramEditor activeEditor = ArcArchimateDiagramEditorUtil.getActiveDiagramEditor();
		// null-safe : au partOpened, l'éditeur peut exister avec getModel() encore null
		if (activeEditor != null && activeEditor.getModel() != null) {
			return activeEditor.getModel().getArchimateModel();
		}
		return null;
	}

}
