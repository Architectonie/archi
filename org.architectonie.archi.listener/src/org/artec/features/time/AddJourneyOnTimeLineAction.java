package org.artec.features.time;

import org.architectonie.archi.listener.Startup;
import org.architectonie.archi.listener.ui.MyIArchiImages;
import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.editor.actions.AbsSpecialFeatureAction;
import org.artec.editor.diagram.ArcArchiDiagramModelFactory;
import org.artec.editor.diagram.ArcArchimateDiagramLayoutPolicy;
import org.artec.view.ArcArchiDisplayUtil;
import org.eclipse.draw2d.geometry.Point;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.gef.requests.CreateRequest;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISharedImages;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.internal.WorkbenchWindow;

import com.archimatetool.editor.Logger;
import com.archimatetool.editor.diagram.commands.CreateDiagramArchimateObjectCommand;
import com.archimatetool.editor.diagram.policies.ArchimateDiagramLayoutPolicy;
import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;

/**
 * 
 */

public class AddJourneyOnTimeLineAction extends AbsSpecialFeatureAction {

	private static final String TIMELINE_JOURNEY_MODEL2 = "timeline_journey_model";
	static String MENU_ACTION__ADD_JOURNEY = "Add Journey";
	static String TOOL_TIP__ADD_YOUR_JOURNEY = "Add 'your' unique Journey to the Timeline";

	private static String TIMELINE_JOURNEY = AddNowOnTimeLineAction.MENU_TIMELINE + ".your_journey";

	public static AddJourneyOnTimeLineAction INSTANCE = null;
	private static ActionFactory TIMELINE_JOURNEY_MODEL;

	static {
		TIMELINE_JOURNEY_MODEL = new ActionFactory(TIMELINE_JOURNEY_MODEL2, // $NON-NLS-1$
				TIMELINE_JOURNEY) {

			@Override
			public IWorkbenchAction create(IWorkbenchWindow window) {
				if (window == null) {
					throw new IllegalArgumentException();
				}
				IWorkbenchAction action = new AddJourneyOnTimeLineAction(window);
				action.setId(getId());
				INSTANCE = (AddJourneyOnTimeLineAction) action;
				return action;
			}

		};
	}

	public static void add_and_attach_menu() {
		Display.getDefault().asyncExec(() -> {
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			Logger.info("My RCP Registry" + " add Menu for AddNowAndAttachedGroupOnTimeLineAction");

			@SuppressWarnings("restriction")
			MenuManager my_static_anchor_Timeline = (MenuManager) window.getMenuManager().findMenuUsingPath(
					Startup.ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION + "/" + AddNowOnTimeLineAction.MENU_TIMELINE);

			IWorkbenchAction fActionCreateNowAngGrouping = AddJourneyOnTimeLineAction.TIMELINE_JOURNEY_MODEL
					.create(window);

			my_static_anchor_Timeline.add(fActionCreateNowAngGrouping);

			// Mettre à jour la barre de menu
			window.getMenuBarManager().update(true);
		});

	}

	private AddJourneyOnTimeLineAction(IWorkbenchWindow window) {

		super(MENU_ACTION__ADD_JOURNEY, window); // (Messages.SaveAction_0, window);

		// setActionDefinitionId(IWorkbenchCommandConstants.FILE_SAVE);
		setId(AddNowOnTimeLineAction.ORG_ARCHITECTONIE_ARCHI_FEATURES + "."
				+ AddNowOnTimeLineAction.FEATURE_TAG__TIMELINE + "." + this.getClass().getSimpleName());

		setText(MENU_ACTION__ADD_JOURNEY);
		setToolTipText(TOOL_TIP__ADD_YOUR_JOURNEY);
		setEnabled(true);
		ISharedImages sharedImages = PlatformUI.getWorkbench().getSharedImages();
		setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
		setDisabledImageDescriptor(sharedImages.getImageDescriptor(ISharedImages.IMG_ETOOL_HOME_NAV_DISABLED));

		IEditorModelManager.INSTANCE.addPropertyChangeListener(getCommandStackListener());

		updateState();

	}

	@Override
	protected
	void post_init() {
		// TODO Auto-generated method stub

	}

	@Override
	protected
	void executeAction_actionToExecute(IArchimateModel model) {
		
		EClass eClass = IArcPackage.eINSTANCE.getUniqueArcJourneyNow_EClass();
		
		create_Arcon_entity_DMO_yet_Concept_byStackCmd(eClass);

	}



}
