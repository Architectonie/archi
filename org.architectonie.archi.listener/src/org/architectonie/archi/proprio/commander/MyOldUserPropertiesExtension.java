package org.architectonie.archi.proprio.commander;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.emf.common.util.EList;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CompoundCommand;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.Separator;
import org.eclipse.jface.viewers.IStructuredSelection;

import org.eclipse.swt.widgets.Display;

import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.WorkbenchWindow;

import com.archimatetool.editor.Logger;
import com.archimatetool.editor.propertysections.Messages;
import com.archimatetool.editor.propertysections.UserPropertiesSection;
import com.archimatetool.editor.ui.IArchiImages;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;

public class MyOldUserPropertiesExtension {

	private static final String MENU_ANCHOR_PROPERTY_POPUP_MENU = "#PropertiesPopupMenu";
	private static Log logger = ArcPluginLogger.getLogger(MyOldUserPropertiesExtension.class);

	UserPropertiesSection containerSection = null;

	/**
     * Create actions, local toolbar and context menu
     */
    @SuppressWarnings("restriction")
	public void extends_createActionsAndToolbar(UserPropertiesSection pContainerSection) {


    	
		Display.getDefault().asyncExec(() -> {
			
	    	
			Logger.info("My RCP Registry add Menu for Registred_View : adding submenus anchors...");

			containerSection = pContainerSection;
	    	
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
	        
			ExcutePropertyAction fActionExecuteProperty = new ExcutePropertyAction();
	    	
			MenuManager my_static_menuMgr = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(MENU_ANCHOR_PROPERTY_POPUP_MENU);

			@SuppressWarnings("unused")
			MenuManager myViewMenu = null;
			if (my_static_menuMgr == null) {
				logger.error("No Extensino Menu Point called : " + MENU_ANCHOR_PROPERTY_POPUP_MENU);		
			}
			else {
				
		
			
		

        // Toolbar
//        ToolBar toolBar = new ToolBar(parent, SWT.FLAT | SWT.VERTICAL);
//        getWidgetFactory().adapt(toolBar);
//        GridDataFactory.fillDefaults().align(SWT.END, SWT.TOP).applyTo(toolBar);

//        ToolBarManager toolBarmanager = new ToolBarManager(toolBar);
//        toolBarmanager.add(fActionNewProperty);
//        toolBarmanager.add(fActionNewMultipleProperties);
//        toolBarmanager.add(fActionRemoveProperties);
//        toolBarmanager.add(fActionShowKeyEditor);
//        toolBarmanager.update(true);

        // Hook into the context menu
		        MenuManager menuMgr = new MenuManager("#PropertiesPopupMenu"); //$NON-NLS-1$
		        menuMgr.setRemoveAllWhenShown(true);
		        menuMgr.addMenuListener(manager -> {
		            manager.add(new Separator());
		            manager.add(fActionExecuteProperty);
		        });
		
	
			}
		});
	}
    
    /**
     * New Property Action
     */
    private class ExcutePropertyAction extends Action {
        private ExcutePropertyAction() {
            super(Messages.UserPropertiesSection_2);
            setToolTipText(Messages.UserPropertiesSection_2);
            setImageDescriptor(IArchiImages.ImageFactory.getImageDescriptor(IArchiImages.ICON_PLUS));
        }

        @Override
        public void run() {
            IProperty newProperty = null;
            
            if(containerSection.isMultiSelection()) {
                CompoundCommand cmd = new CompoundCommand();
                
                for(IProperties propertiesElement : containerSection.getfPropertiesElements()) {
                    if(containerSection.isAlive(propertiesElement)) {
                        IProperty property = IArchimateFactory.eINSTANCE.createProperty();
                        cmd.add(new RunPropertyCommand(propertiesElement.getProperties(), property, -1));
                    }
                }
                
                containerSection.executeCommand(cmd.unwrap());
                
                if(containerSection.getfTableViewer().getTable().getItemCount() > 0) {
                    newProperty = (IProperty)containerSection.getfTableViewer().getElementAt(containerSection.getfTableViewer().getTable().getItemCount() - 1);
                }
            }
            else if(containerSection.isAlive(containerSection.getFirstSelectedElement())) {
                newProperty = IArchimateFactory.eINSTANCE.createProperty();
                int index = -1;
                IProperty selected = (IProperty)((IStructuredSelection)containerSection.getfTableViewer().getSelection()).getFirstElement();
                if(selected != null) {
                    index = containerSection.getFirstSelectedElement().getProperties().indexOf(selected) + 1;
                }
                
                containerSection.executeCommand(new RunPropertyCommand(containerSection.getFirstSelectedElement().getProperties(), newProperty, index));
            }
            
            if(newProperty != null) {
            	containerSection.getfTableViewer().editElement(newProperty, 1);
            }
        }
    }
    
    /**
     * New Property Command
     */
    private static class RunPropertyCommand extends Command {
        private EList<IProperty> properties;
        private IProperty property;
        private int index;

        RunPropertyCommand(EList<IProperty> properties, IProperty property, int index) {
            this.properties = properties;
            this.property = property;
            this.index = index;
            setLabel(Messages.UserPropertiesSection_12);
        }

        @Override
        public void execute() {
            if(index < 0 || index > properties.size()) {
                properties.add(property);
            }
            else {
                properties.add(index, property);
            }
        }

        @Override
        public void undo() {
            properties.remove(property);
        }

        @Override
        public void dispose() {
            properties = null;
            property = null;
        }
    }
}
