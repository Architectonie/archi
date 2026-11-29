package org.artec.features.time;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import org.architectonie.archi.proprio.commander.Messages;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.editor.actions.AbstractModelSelectionAction;
import com.archimatetool.editor.model.IEditorModelManager;

/**
 * Sur l'implémentation que voici de ArchiEntityManager, creer une classe dans
 * le meme package et de manière aussi organisée (et trié), qui prépare
 * l'intégration au Menu "Vince Extension" d'un sous-menu "TimeLine" qui
 * contient un sous-menu "Add Now..." et qui invoquera en definitve via une
 * Action AddNowOnTimeLine (de manière asynchrone) la méthode
 * find_or_create_Unique_ImplementationEvent_NowEvent
 * 
 */

public class AddNowOnTimeLineAction extends AbstractModelSelectionAction {


	protected static final String FEATURE_TAG__TIMELINE = "Timeline";
	protected static final String ORG_ARCHITECTONIE_ARCHI_FEATURES = "org.architectonie.archi.features";
	private static final String NENU_LABEL__ADD_NOW = "Add Now";
	public static AddNowOnTimeLineAction INSTANCE = null;
	protected static String MENU_TIMELINE = "org.architectonie.archi.menu.myExtension.timeline";
	private static String MENU_TIMELINE_NOW = MENU_TIMELINE + ".now";
	
	
    /**
     * A Retargetable Action to Save Model
     */
    public static final ActionFactory TIMELINE_NOW_MODEL = new ActionFactory("timeline_now_model", //$NON-NLS-1$
    		MENU_TIMELINE_NOW) {
        
        @Override
        public IWorkbenchAction create(IWorkbenchWindow window) {
            if (window == null) {
                throw new IllegalArgumentException();
            }
            IWorkbenchAction action = new AddNowOnTimeLineAction(window);
            action.setId(getId());
            INSTANCE = (AddNowOnTimeLineAction) action;
            return action;
        }
         
    };
    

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

	private AddNowOnTimeLineAction(IWorkbenchWindow window) {

		super(NENU_LABEL__ADD_NOW, window); // (Messages.SaveAction_0, window);

		// setActionDefinitionId(IWorkbenchCommandConstants.FILE_SAVE);
		setId(ORG_ARCHITECTONIE_ARCHI_FEATURES +"." + FEATURE_TAG__TIMELINE + "." + this.getClass().getSimpleName());

		setText(NENU_LABEL__ADD_NOW);
		setToolTipText("Add a new 'Now' event to the " + FEATURE_TAG__TIMELINE);
		setEnabled(true);
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		setImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_SAVE_EDIT));
		setDisabledImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_SAVE_EDIT_DISABLED));

		IEditorModelManager.INSTANCE.addPropertyChangeListener(commandStackListener);
		
		updateState();


	}

	@Override
    public void run() {
        executeAction();
    }

	public void executeAction() {
		Display.getDefault().asyncExec(() -> {
            try {
                IArchimateModel model = getActiveArchimateModel();
                if (model != null) {
                	ArchiEntityManager.INSTANCE.find_or_create_then_show_Unique_ImplementationEvent_NowEvent(model,0,0, ArchiEntityManager.NO_LABEL);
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
    
    

    
    @Override
    public void updateState() {
        IArchimateModel model = getActiveArchimateModel();
		setEnabled(model!=null);
    }
    
    @Override
    public void setEnabled(boolean enabled) {
        super.setEnabled(enabled);
        if(workbenchWindow != null) {
            Shell shell = workbenchWindow.getShell();
            if(shell != null && !shell.isDisposed()) {
                shell.setModified(enabled);
            }
        }
    }

    @Override
    public void dispose() {
        super.dispose();
        IEditorModelManager.INSTANCE.removePropertyChangeListener(commandStackListener);
    }
}
