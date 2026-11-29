package org.architectonie.archi.proprio.commander;

import java.util.Collections;
import org.apache.commons.logging.Log;
import org.architectonie.archi.listener.ui.MyIArchiImages;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.emf.common.util.EList;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CompoundCommand;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.action.ToolBarManager;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.tm.terminal.view.core.interfaces.ITerminalService;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchPartSite;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.commands.ICommandService;
import org.eclipse.ui.handlers.IHandlerService;
import org.eclipse.ui.internal.WorkbenchWindow;
import org.eclipse.ui.views.properties.IPropertySource;
import org.eclipse.ui.views.properties.tabbed.TabbedPropertySheetPage;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.util.tracker.ServiceTracker;

import com.archimatetool.editor.Logger;
import com.archimatetool.editor.model.commands.EObjectNonNotifyingCompoundCommand;
import com.archimatetool.editor.propertysections.UserPropertiesSection;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;

/**
 * Loaded (integrated) by plugin.
 * FEAT_ANTE_001 - Custom Properties Management - Emit Data
 */
public class MyCustomUserPropertiesSection extends UserPropertiesSection {

	private static final String ORG_ECLIPSE_TM_TERMINAL_VIEW_UI_TERMINALS_VIEW = "org.eclipse.tm.terminal.view.ui.TerminalsView";
	private static final String MENU_ANCHOR_PROPERTY_POPUP_MENU = "#PropertiesPopupMenu";
	private static Log logger = ArcPluginLogger.getLogger(MyCustomUserPropertiesSection.class);

	private String selectedPropertiesText = ""; // Variable pour stocker le texte des propriétés

	
	@Override
	public void createControls(Composite parent, TabbedPropertySheetPage aTabbedPropertySheetPage) {
	    super.createControls(parent, aTabbedPropertySheetPage);

	    logger.info(" Adding submenus anchors...");

	    // Ajouter un menu contextuel personnalisé
	    
	    
//		MenuManager customMenuManager = new MenuManager("Mon Menu Personnalisé", MENU_ANCHOR_PROPERTY_POPUP_MENU);
//		customMenuManager.add(new Separator());
//		customMenuManager.add(new Action("Mon Action Personnalisée") {
//			@Override
//			public void run() {
//				System.out.println("Action personnalisée exécutée !");
//			}
//		});
//		Menu customMenu = customMenuManager.createContextMenu(parent);
//		parent.setMenu(customMenu);

	    
        // Hook into the context menu
	    
		WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		
		logger.info("My RCP Registry add Menu for Popup menu extension");
		
		@SuppressWarnings("restriction")
		MenuManager my_static_anchor_myExtension = (MenuManager) window.getMenuManager()
				.findMenuUsingPath(MENU_ANCHOR_PROPERTY_POPUP_MENU);
		
//	
//		try {
//			my_static_anchor_myExtension.addMenuListener(manager -> {
//			    manager.add(new Separator());
//			    manager.add(new Action("Mon Action Personnalisée") {
//			        @Override
//			        public void run() {
//			            System.out.println("Action personnalisée exécutée !");
//			        }
//			    });
//			});
//		} catch (Exception e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
	    
	    // Ajouter une toolbar personnalisée
	    ToolBarManager toolBarManager = new ToolBarManager(SWT.SMOOTH);
	    // @Feature(FEAT_ANTE_001 - Be Able to Add a Button on Toolbar for properties)
	    toolBarManager.add(new EmitPropertiesAction());
	    //toolBarManager.add(new EmitPropertiesAction());
//	    toolBarManager.add(new Action("Executer", Action.AS_PUSH_BUTTON) {
//	        @Override
//	        public void run() {
//	            // Get the Value of the Current Selected Property in the MyCustomUserPropertiesSection extends UserPropertiesSection 
//	            // Récupérer la valeur de la propriété sélectionnée
//	            String propertyValue = getSelectedPropertyValue();
//	            if (propertyValue != null) {
//	            	// Envoyer le texte des propriétés au terminal
//		            Logger.logWarning("Bouton de la toolbar cliqué ! << " + propertyValue);
//	            	sendTextToTerminal(propertyValue);
//	            }
//	        }
//	    });
	    ToolBar toolBar = toolBarManager.createControl(parent);
	  
	    //GridData gridData = new GridData(SWT.FILL, SWT.TOP, true, false);
	    //toolBar.setLayoutData(gridData);
	    toolBar.setBackground(Display.getDefault().getSystemColor(SWT.COLOR_CYAN));
	}
	
	
    /**
     * Remove properties Action
     */
    private class EmitPropertiesAction extends Action {
        private EmitPropertiesAction() {
        	super("Emit >> ", Action.AS_PUSH_BUTTON); // super(Messages.UserPropertiesSection_4);
            setToolTipText(Messages.UserPropertiesSection_1);
            setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
            setEnabled(true);
        }

        @Override
        // @Feature(FEAT_999 - Emit EMF Property Action Mechanism Endowment)
        public void run() {
            CompoundCommand cmd = isMultiSelection() ? new CompoundCommand() : new EObjectNonNotifyingCompoundCommand(getFirstSelectedElement());
            
            for(Object o : ((IStructuredSelection)getfTableViewer().getSelection()).toList()) {
                IProperty property = (IProperty)o;
                
                for(IProperties propertiesElement : getfPropertiesElements()) {
                    if(isAlive(propertiesElement)) {
                        if(isMultiSelection()) {
                            property = getFirstMatchingProperty(propertiesElement.getProperties(), property);
                        }
                        if(property != null) {
                            cmd.add(new EmitPropertyCommand(propertiesElement.getProperties(), property));
                        }
                    }
                }
            }
            
            executeCommand(cmd);
        }
    }
    
    
    /**
     * Emit Property Command
     */
    private static class EmitPropertyCommand extends Command {
        private EList<IProperty> properties;
        private IProperty property;
        private int index;

        EmitPropertyCommand(EList<IProperty> properties, IProperty property) {
            this.properties = properties;
            this.property = property;
            setLabel(Messages.UserPropertiesSection_1);
        }

        @Override
        public void execute() {
            // Ensure index is stored just before execute because if this is part of a composite action
            // then the index positions will have changed

        	index = properties.indexOf(property); 
            if(index != -1) {
                // properties.remove(property);
            	Logger.logWarning("  .Command is emitting... : " + property.getValue());
            	sendTextToTerminal(property.getValue());
            }
        }

        @Override
        public void undo() {
            if(index != -1) {
                // properties.add(index, property);
            }
        }

        @Override
        public void dispose() {
            properties = null;
            property = null;
        }
    }
	
    @Override
    public void setInput(IWorkbenchPart part, ISelection selection) {
        super.setInput(part, selection);
        // Récupérer les propriétés sélectionnées et les convertir en texte
        if (selection instanceof IStructuredSelection) {
            IStructuredSelection structuredSelection = (IStructuredSelection) selection;
            Object selectedObject = structuredSelection.getFirstElement();
            if (selectedObject != null) {
                // Exemple : Récupérer le texte des propriétés (adaptez selon votre modèle)
                selectedPropertiesText = selectedObject.toString();
                // Ou utilisez une méthode spécifique pour extraire les propriétés
                // selectedPropertiesText = extractProperties(selectedObject);
            }
        }
    }

    // Méthode pour récupérer la valeur de la propriété sélectionnée
    private String getSelectedPropertyValue() {
        IArchimateModelObject l_first_object = this.getFirstSelectedObject();
        ISelection sel = this.getSelection();
        Logger.info("--- selected value");
        return "Ok";
    }

    // Méthode pour extraire les propriétés de l'objet sélectionné
    private String extractProperties(Object selectedObject) {
        // Exemple : Récupérer les propriétés de l'objet sélectionné
        // Adaptez cette méthode selon votre modèle de données
        if (selectedObject instanceof IAdaptable) {
            IAdaptable adaptable = (IAdaptable) selectedObject;
            // Exemple pour récupérer une propriété spécifique
            Object propertyValue = adaptable.getAdapter(IPropertySource.class);
            if (propertyValue instanceof IPropertySource) {
                IPropertySource propertySource = (IPropertySource) propertyValue;
                try {
                    // Récupérer une propriété spécifique
                    Object value = propertySource.getPropertyValue("propertyName");
                    if (value != null) {
                        return value.toString();
                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }
        }
        // Retourner une représentation textuelle de l'objet
        return selectedObject.toString();
    }
    

    public static void sendTextToTerminal(String text) {
        try {
            // Mettre le texte dans le presse-papiers
            setClipboardText(text);

            // Récupérer la vue du terminal
            IViewPart terminalViewPart = PlatformUI.getWorkbench()
                .getActiveWorkbenchWindow()
                .getActivePage()
                .findView(ORG_ECLIPSE_TM_TERMINAL_VIEW_UI_TERMINALS_VIEW);

            if (terminalViewPart != null) {
                // Récupérer le contrôle du terminal
                //  FAil: Control terminalControl = (Control) terminalViewPart.getAdapter(Control.class);

            	 IWorkbenchPartSite site = terminalViewPart.getSite();
            	 
                if (site != null) {
                    Control terminalControl = site.getShell().getChildren()[0]; // Approximatif, à ajuster
                    if (terminalControl != null && !terminalControl.isDisposed()) {
	                    // Simuler un événement Ctrl+V
	                    Display display = terminalControl.getDisplay();
	                    display.asyncExec(() -> {
	                        terminalControl.forceFocus();
	                        // Créer un événement de type KeyDown pour Ctrl+V
	                        Event event = new Event();
	                        event.widget = terminalControl;
	                        event.type = SWT.KeyDown;
	                        event.keyCode = 'v';
	                        event.stateMask = SWT.CTRL;
	                        event.character = 'v';
	                        event.doit = true;
	
	                        // Notifier les écouteurs de l'événement
	                        Logger.info("     .listerners are notifyed...");
	                        terminalControl.notifyListeners(SWT.KeyDown, event);

	                        // ET le TErminal Expliocitement
	                        terminalControl.getShell().setFullScreen(false);

	                        // ITerminalService terminalService = TerminalServiceFactory.getService();
	                        //terminalService.openConsole(null, null);
	                        Object data = terminalControl.getData();
	                        //ITerminalConnector terminalConnector = getTerminalConnector();
//	                        OutputStream terminalStream = terminalConnector.getTerminalToRemoteStream();
	                        String cmd = "exit" + System.lineSeparator();
	                        // terminalStream.write(cmd.getBytes());
	                        
	                    });
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void setClipboardText(String text) {
        Display display = Display.getDefault();
        Clipboard clipboard = new Clipboard(display);
        TextTransfer textTransfer = TextTransfer.getInstance();
        clipboard.setContents(new Object[]{text}, new TextTransfer[]{textTransfer});
        clipboard.dispose();
    }
    

    private ITerminalService getTerminalService() {
        BundleContext context = FrameworkUtil.getBundle(getClass()).getBundleContext();
        ServiceTracker<ITerminalService, ITerminalService> tracker =
            new ServiceTracker<>(context, ITerminalService.class, null);
        tracker.open();
        ITerminalService service = tracker.getService();
        tracker.close();
        return service;
    }
    
    
    private void sendTextToTerminal_2(String text) {
        try {
            IHandlerService handlerService = PlatformUI.getWorkbench().getService(IHandlerService.class);
            ICommandService commandService = PlatformUI.getWorkbench().getService(ICommandService.class);

            if (handlerService != null && commandService != null) {
                // Trouver la commande pour envoyer du texte au terminal
                org.eclipse.core.commands.Command command = commandService.getCommand("org.eclipse.tm.terminal.view.ui.commands.sendTextToTerminal");

                if (command != null && command.isEnabled()) {
                    // Créer un événement d'exécution avec le texte à envoyer
                    ExecutionEvent event = new ExecutionEvent(command, Collections.emptyMap(), null, null);

                    // Exécuter la commande
                   // Object result = handlerService.executeCommand(command# , event);
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
