package org.artec.doma.view;

import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.artec.doma.arcon.IArcPackage;
import org.artec.editor.commands.ArcCmdNewArcModelViewableCommand;
import org.artec.editor.commands.ArcCmdNewArchimateEmptyModelViewableCommand;

import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.editor.ui.services.EditorManager;
import com.archimatetool.editor.ui.services.UIRequestManager;
import com.archimatetool.editor.views.tree.TreeEditElementRequest;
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

	/** Crée un ArcModel avec ses marqueurs, puis ouvre son diagramme par défaut. */
	public static void createANewModel_andUI_it() {
		if (createArcModel_but_Vieweable_via_Command() instanceof IArchimateModel model) {
			EditorManager.openDiagramEditor(model.getDefaultDiagramModel(), false);
			UIRequestManager.INSTANCE.fireRequestAsync(
					new TreeEditElementRequest(ArcArchimateViewUtils.class, model));
		}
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
