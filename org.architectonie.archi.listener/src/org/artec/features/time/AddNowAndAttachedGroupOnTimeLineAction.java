package org.artec.features.time;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.architectonie.archi.listener.Startup;
import org.architectonie.archi.listener.ui.MyIArchiImages;
import org.architectonie.archi.proprio.commander.Messages;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.internal.WorkbenchWindow;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.editor.Logger;
import com.archimatetool.editor.actions.AbstractModelSelectionAction;
import com.archimatetool.editor.model.IEditorModelManager;

/**
 * 
 */

public class AddNowAndAttachedGroupOnTimeLineAction extends AbstractModelSelectionAction {

	protected static final String SPECIAL_ACTION_ID = "timeline_now_and_group_model";
	static final String MENU_ACTION__ADD_NOW_AND_GROUPING = "Add Now + Your Grouping";
	static final String TOOL_TIP__ADD_A_NEW_NOW_EVENT_AND_IT_S_USER_GROUPING = "Add a new 'Now' event and it's @User Grouping to the Timeline";

	private static String TIMELINE_NOW_AND_GROUPING = AddNowOnTimeLineAction.MENU_TIMELINE +".now_and_grouping";

	public static AddNowAndAttachedGroupOnTimeLineAction INSTANCE = null;
	
	public static void add_and_attach_menu() {
		Display.getDefault().asyncExec(() -> {
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			Logger.info("My RCP Registry" + " add Menu for AddNowAndAttachedGroupOnTimeLineAction");

			@SuppressWarnings("restriction")
			MenuManager my_static_anchor_Timeline = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(Startup.ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION + "/" + AddNowOnTimeLineAction.MENU_TIMELINE);


			
		    IWorkbenchAction fActionCreateNowAngGrouping = AddNowAndAttachedGroupOnTimeLineAction.TIMELINE_NOW_AND_GROUPING_MODEL.create(window);
		    

			my_static_anchor_Timeline.add(fActionCreateNowAngGrouping);

			// Mettre à jour la barre de menu
			window.getMenuBarManager().update(true);
		});
		
	}
	
	
	
    /**
     * A Retargetable Action to Save Model
     */
    public static final ActionFactory TIMELINE_NOW_AND_GROUPING_MODEL = new ActionFactory(SPECIAL_ACTION_ID, //$NON-NLS-1$
    		TIMELINE_NOW_AND_GROUPING) {
        
        @Override
        public IWorkbenchAction create(IWorkbenchWindow window) {
            if (window == null) {
                throw new IllegalArgumentException();
            }
            IWorkbenchAction action = new AddNowAndAttachedGroupOnTimeLineAction(window);
            action.setId(getId());
            INSTANCE = (AddNowAndAttachedGroupOnTimeLineAction) action;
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

	private AddNowAndAttachedGroupOnTimeLineAction(IWorkbenchWindow window) {

		super(MENU_ACTION__ADD_NOW_AND_GROUPING, window); // (Messages.SaveAction_0, window);

		// setActionDefinitionId(IWorkbenchCommandConstants.FILE_SAVE);
		setId(AddNowOnTimeLineAction.ORG_ARCHITECTONIE_ARCHI_FEATURES +"." + AddNowOnTimeLineAction.FEATURE_TAG__TIMELINE + "." + this.getClass().getSimpleName());

		setText(MENU_ACTION__ADD_NOW_AND_GROUPING);
		setToolTipText(TOOL_TIP__ADD_A_NEW_NOW_EVENT_AND_IT_S_USER_GROUPING);
		setEnabled(true);
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
		setDisabledImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_HOME_NAV_DISABLED));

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
                	ArchiEntityManager.INSTANCE.find_or_create_then_show_Unique_Now_ImplementationEvent_and_personal_Grouping(model,0,0, ArchiEntityManager.NO_LABEL);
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
