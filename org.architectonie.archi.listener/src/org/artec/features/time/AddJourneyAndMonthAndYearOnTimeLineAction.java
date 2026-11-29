package org.artec.features.time;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.architectonie.archi.listener.Startup;
import org.architectonie.archi.listener.ui.MyIArchiImages;
import org.artec.editor.actions.AbsSpecialFeatureAction;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.internal.WorkbenchWindow;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.editor.Logger;
import com.archimatetool.editor.model.IEditorModelManager;

/**
 * Human integration :-)
 * 
 */
public class AddJourneyAndMonthAndYearOnTimeLineAction extends AbsSpecialFeatureAction {

	public static String FEAT_0019_1_1 = "[#FEAT_0019_1_1]";
	private static String SPECIAL_COMMAND_ID = AddNowOnTimeLineAction.MENU_TIMELINE +".journey";
	private static final String SPECIAL_ACTION_ID = "timeline_journey_model";
	private static final String MENU_ACTION__ADD_JOURNEY_AND_TIMELINE = AddJourneyOnTimeLineAction.MENU_ACTION__ADD_JOURNEY + " + Month and Year " + FEAT_0019_1_1;
	private static final String TOOL_TIP__ADD_JOURNEY_AND_TIMELINE = AddJourneyOnTimeLineAction.TOOL_TIP__ADD_YOUR_JOURNEY + " then Month and Year";



	public static AddJourneyAndMonthAndYearOnTimeLineAction INSTANCE = null;
	
	/**
	 * Used in startup
	 */
	public static void add_and_attach_menu() {
		Display.getDefault().asyncExec(() -> {
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			Logger.info("My RCP Registry" + " add Menu for AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction");

			@SuppressWarnings("restriction")
			MenuManager my_static_anchor_Timeline = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(Startup.ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION + "/" + AddNowOnTimeLineAction.MENU_TIMELINE);


			
		    IWorkbenchAction fActionCreateNowAngGrouping = AddJourneyAndMonthAndYearOnTimeLineAction.TIMELINE_NOW_AND_GROUPING_MODEL.create(window);
		    

			my_static_anchor_Timeline.add(fActionCreateNowAngGrouping);

			// Mettre à jour la barre de menu
			window.getMenuBarManager().update(true);
		});
		
	}
	
	
	
    /**
     * A Retargetable Action to Save Model
     */
    public static final ActionFactory TIMELINE_NOW_AND_GROUPING_MODEL = new ActionFactory(SPECIAL_ACTION_ID, //$NON-NLS-1$
    		SPECIAL_COMMAND_ID) {
        
        @Override
        public IWorkbenchAction create(IWorkbenchWindow window) {
            if (window == null) {
                throw new IllegalArgumentException();
            }
            IWorkbenchAction action = new AddJourneyAndMonthAndYearOnTimeLineAction(window);
            action.setId(getId());
            INSTANCE = (AddJourneyAndMonthAndYearOnTimeLineAction) action;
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

	private AddJourneyAndMonthAndYearOnTimeLineAction(IWorkbenchWindow window) {

		super(MENU_ACTION__ADD_JOURNEY_AND_TIMELINE, window); // (Messages.SaveAction_0, window);

	}


	@Override
	protected
	void post_init() {
		// setActionDefinitionId(IWorkbenchCommandConstants.FILE_SAVE);
		setId(AddNowOnTimeLineAction.ORG_ARCHITECTONIE_ARCHI_FEATURES +"." + AddNowOnTimeLineAction.FEATURE_TAG__TIMELINE + "." + this.getClass().getSimpleName());

		setText(MENU_ACTION__ADD_JOURNEY_AND_TIMELINE);
		setToolTipText(TOOL_TIP__ADD_JOURNEY_AND_TIMELINE);
		setEnabled(true);
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
		setDisabledImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_HOME_NAV_DISABLED));
	}



	@Override
	protected void executeAction_actionToExecute(IArchimateModel model) {
		ArchiEntityManager.INSTANCE.find_or_create_then_show_Unique_Journey_then_MonthYear(model,0,0, ArchiEntityManager.NO_LABEL);
	}



    
    


}
