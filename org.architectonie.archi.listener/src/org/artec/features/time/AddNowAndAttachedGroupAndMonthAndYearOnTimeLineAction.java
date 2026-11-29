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
 * Gen.0
 * Sur l'implémentation que voici de ArchiEntityManager, creer une classe dans
 * le meme package et de manière aussi organisée (et trié), qui prépare
 * l'intégration au Menu "Vince Extension" d'un sous-menu "TimeLine" qui
 * contient un sous-menu "Add Now..." et qui invoquera en definitve via une
 * Action AddNowOnTimeLine (de manière asynchrone) la méthode
 * find_or_create_Unique_ImplementationEvent_NowEvent
 * 
 */
public class AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction extends AbsSpecialFeatureAction {

	// FEAT_0018_1
	public static String FEAT_0019_1 = "[#FEAT_0019_1]";
	private static String SPECIAL_COMMAND_ID = AddNowOnTimeLineAction.MENU_TIMELINE +".now_and_grouping";

	private static final String MENU_ACTION__ADD_NOW_AND_GROUPING = AddNowAndAttachedGroupOnTimeLineAction.MENU_ACTION__ADD_NOW_AND_GROUPING + " + Month and Year " + FEAT_0019_1;
	private static final String TOOL_TIP__ADD_A_NEW_NOW_EVENT_AND_IT_S_USER_GROUPING = AddNowAndAttachedGroupOnTimeLineAction.TOOL_TIP__ADD_A_NEW_NOW_EVENT_AND_IT_S_USER_GROUPING + " then Month and Year";



	public static AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction INSTANCE = null;
	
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


			
		    IWorkbenchAction fActionCreateNowAngGrouping = AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction.TIMELINE_NOW_AND_GROUPING_MODEL.create(window);
		    

			my_static_anchor_Timeline.add(fActionCreateNowAngGrouping);

			// Mettre à jour la barre de menu
			window.getMenuBarManager().update(true);
		});
		
	}
	
	
	
    /**
     * A Retargetable Action to Save Model
     */
    public static final ActionFactory TIMELINE_NOW_AND_GROUPING_MODEL = new ActionFactory(AddNowAndAttachedGroupOnTimeLineAction.SPECIAL_ACTION_ID, //$NON-NLS-1$
    		SPECIAL_COMMAND_ID) {
        
        @Override
        public IWorkbenchAction create(IWorkbenchWindow window) {
            if (window == null) {
                throw new IllegalArgumentException();
            }
            IWorkbenchAction action = new AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction(window);
            action.setId(getId());
            INSTANCE = (AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction) action;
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

	private AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction(IWorkbenchWindow window) {

		super(MENU_ACTION__ADD_NOW_AND_GROUPING, window); // (Messages.SaveAction_0, window);

	}


	@Override
	protected
	void post_init() {
		// setActionDefinitionId(IWorkbenchCommandConstants.FILE_SAVE);
		setId(AddNowOnTimeLineAction.ORG_ARCHITECTONIE_ARCHI_FEATURES +"." + AddNowOnTimeLineAction.FEATURE_TAG__TIMELINE + "." + this.getClass().getSimpleName());

		setText(MENU_ACTION__ADD_NOW_AND_GROUPING);
		setToolTipText(TOOL_TIP__ADD_A_NEW_NOW_EVENT_AND_IT_S_USER_GROUPING);
		setEnabled(true);
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
		setDisabledImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_HOME_NAV_DISABLED));
	}



	@Override
	protected void executeAction_actionToExecute(IArchimateModel model) {
		ArchiEntityManager.INSTANCE.find_or_create_then_show_Unique_Now_ImplementationEvent_and_personal_Grouping_then_MonthYear(model,0,0, ArchiEntityManager.NO_LABEL);
	}



    


}
