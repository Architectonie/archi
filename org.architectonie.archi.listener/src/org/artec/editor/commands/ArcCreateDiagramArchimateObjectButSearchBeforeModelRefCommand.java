package org.artec.editor.commands;

import org.artec.activators.ArcPluginLogger;
import org.eclipse.draw2d.geometry.Rectangle;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.requests.CreateRequest;

import com.archimatetool.editor.diagram.commands.CreateDiagramArchimateObjectCommand;


/**
 * @FEAT_0013_2 
 * Surcharge and prevent to REaffect the Model to another Default Parent Folder.
 */
public class ArcCreateDiagramArchimateObjectButSearchBeforeModelRefCommand extends CreateDiagramArchimateObjectCommand {

	public ArcCreateDiagramArchimateObjectButSearchBeforeModelRefCommand(EditPart parentEditPart, CreateRequest request,
			Rectangle bounds) {
		super(parentEditPart, request, bounds);

	}
	
	
    @Override
    public void redo() {
        // This first
    	try {
    		super.redo();
    	}
    	catch (IllegalArgumentException ex) {
    		ArcPluginLogger.getLogger(getClass()).warn("Silencio : Search before ReCreate - without Parent Folder reaffectation required or possible !");
    	}
        
        subCommand.redo();
    }
}
