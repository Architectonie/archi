package org.artec.editor.actions;

import com.archimatetool.editor.actions.Messages;
import com.archimatetool.editor.actions.NewArchimateModelAction;
import com.archimatetool.editor.ui.IArchiImages;

/**
 * New ArchiMate Model Action
 * 
 * @author Phillip Beauvoir
 * @author vince
 */
public class ArcNewArchimateModelAction extends NewArchimateModelAction {



    public ArcNewArchimateModelAction() {
        setImageDescriptor(IArchiImages.ImageFactory.getImageDescriptor(IArchiImages.ICON_NEW_FILE));
        setText("New Empty Arc Model");
        setToolTipText(Messages.NewArchimateModelAction_1);
        setId("org.artec.editor.actions.newModel"); //$NON-NLS-1$
        setActionDefinitionId(getId()); // register key binding
    }
    
	
	@Override
	public void run() {
		// TODO Auto-generated method stub
		super.run();
	}
}
