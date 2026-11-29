package org.artec.editor.actions;



import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.architectonie.archi.proprio.commander.Messages;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.editor.diagram.ArcArchiDiagramModelFactory;
import org.artec.editor.diagram.ArcArchimateDiagramLayoutPolicy;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.gef.requests.CreateRequest;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.IWorkbenchWindow;

import com.archimatetool.editor.actions.AbstractModelSelectionAction;
import com.archimatetool.editor.diagram.commands.CreateDiagramArchimateObjectCommand;
import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;

public abstract class AbsSpecialFeatureAction extends AbstractModelSelectionAction {


	protected abstract void post_init();
	protected abstract void executeAction_actionToExecute(IArchimateModel model);
	
	/*
	 * Listen to Command Stack changes to update state
	 */
	private PropertyChangeListener commandStackListener = new PropertyChangeListener() {
		@Override
		public void propertyChange(PropertyChangeEvent evt) {
			String propertyName = evt.getPropertyName();
			if (propertyName == IEditorModelManager.COMMAND_STACK_CHANGED) {
				updateState();
			}
		}
	};

	
	protected AbsSpecialFeatureAction(String text, IWorkbenchWindow window) {
		super(text, window);
		post_init();

		IEditorModelManager.INSTANCE.addPropertyChangeListener(getCommandStackListener());
		
		updateState();
	}
	
	
	
	

	protected void executeAction() {
		Display.getDefault().asyncExec(() -> {
            try {
                IArchimateModel model = getActiveArchimateModel();
                if (model != null) {
                	executeAction_actionToExecute(model);
                }
                else {
                    MessageDialog.openError(workbenchWindow.getShell(),"Retry" , Messages.AddNowOnTimeline_NoSelectedModel);
                }

            } catch (Throwable e) {
                System.err.println("Erreur lors de la création de l'événement : " + e.getMessage());
                e.printStackTrace();
            }
        });
	}

	

	protected PropertyChangeListener getCommandStackListener() {
		return commandStackListener;
	}
    
	
	@Override
    public final void  run() {
        executeAction();
    }

    
    @Override
	public
    final void updateState() {
        IArchimateModel model = getActiveArchimateModel();
		setEnabled(model!=null);
    }
    
    @Override
    public final void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if(workbenchWindow != null) {
            Shell shell = workbenchWindow.getShell();
            if(shell != null && !shell.isDisposed()) {
                shell.setModified(enabled);
            }
        }
    }

    @Override
    public final void dispose() {
        super.dispose();
        IEditorModelManager.INSTANCE.removePropertyChangeListener(getCommandStackListener());
    }


    /**
     * this method allows 2.second point of cretation of Special Entity (1.Palette + 2.Menu)
     * @param eClass
     */
	protected void create_Arcon_entity_DMO_yet_Concept_byStackCmd(EClass eClass) {
		try {
			
			ArcArchimateDiagramLayoutPolicy policy = ArcArchimateDiagramLayoutPolicy.getInstanceForCurrentEditor();

			CreateRequest cr = new CreateRequest(); // default create
			cr.setFactory(new ArcArchiDiagramModelFactory(eClass));
			cr.setLocation(new Point( 100, 100));
			
			CreateDiagramArchimateObjectCommand cmd = (CreateDiagramArchimateObjectCommand) policy.getCreateCommand(cr);
			
	    	CommandStack cmdStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
	    	cmdStack.execute(cmd);
			

			//ArchiEntityManager.INSTANCE.find_or_create_then_show_Unique_Journey(model, 0, 0,
			//		ArchiEntityManager.NO_LABEL);
		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}
    
}