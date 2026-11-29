package org.artec.editor.diagram;

import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.requests.CreateRequest;

import com.archimatetool.editor.diagram.policies.ArchimateDiagramLayoutPolicy;

public class ArcArchimateDiagramLayoutPolicy extends ArchimateDiagramLayoutPolicy {

	@Override
	public Command getCreateCommand(CreateRequest request) {
		return super.getCreateCommand(request);
	}
	
	static public ArcArchimateDiagramLayoutPolicy getInstanceForCurrentEditor() {
		ArcArchimateDiagramLayoutPolicy policy = new ArcArchimateDiagramLayoutPolicy();
		EditPart editorCanvas = ArcArchimateDiagramEditorUtil.getActiveDiagramEditor().getGraphicalViewer().getRootEditPart().getContents();
		policy.setHost(editorCanvas);
		return policy;
	}

}
