package org.artec.editor.diagram.commands;

import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.requests.CreateRequest;

import com.archimatetool.editor.diagram.commands.CreateDiagramArchimateObjectCommand;


public class ArcArchiCreateDiagramArchimateObjectCommand extends CreateDiagramArchimateObjectCommand {

	public ArcArchiCreateDiagramArchimateObjectCommand(EditPart parentEditPart, CreateRequest request,
			Rectangle bounds) {
		super(parentEditPart, request, bounds);

	}

}
