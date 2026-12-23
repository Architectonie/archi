package org.architectonie.archi.listener;


import org.apache.commons.logging.Log;
import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import org.architectonie.archi.proprio.commander.MyPropertySheetListener;
import org.architectonie.archi.views.IArtecViewPart;
import org.architectonie.archi.views.listen.MyManageViewsMenuListener;
import org.artec.activators.ArcIWindowListenerImpl;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.ArcArchiProfileUtils;
import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.activators.ArcViewPartRegister.ArcPartListener;
import org.artec.features.time.AddJourneyAndMonthAndYearOnTimeLineAction;
import org.artec.features.time.AddJourneyOnTimeLineAction;
import org.artec.features.time.AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction;
import org.artec.features.time.AddNowAndAttachedGroupOnTimeLineAction;
import org.artec.features.time.AddNowOnTimeLineAction;
import org.eclipse.core.runtime.IConfigurationElement;
import org.eclipse.core.runtime.IExtension;
import org.eclipse.core.runtime.IExtensionDelta;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.IRegistryChangeEvent;
import org.eclipse.core.runtime.IRegistryChangeListener;
import org.eclipse.core.runtime.Platform;
import org.eclipse.gef.ui.palette.PaletteViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.IStartup;
import org.eclipse.ui.IWindowListener;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.IWorkbenchListener;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.actions.ActionFactory.IWorkbenchAction;
import org.eclipse.ui.internal.WorkbenchPlugin;
import org.eclipse.ui.internal.WorkbenchWindow;

import com.archimatetool.editor.Logger;

/**
 * Nous continuons notre Plugin 'Archi-Coop' sur
 * https://github.com/archimatetool/archi Notre Plugin a pour point de départ
 * org.architectonie.archi.listener.Startup
 * 
 * Nous adoptons 3 stratégies:
 * 
 * 1. "Plugin Overloading" (Surcharge de Plugin): Mécanisme de remplacement de
 * classe via le point d’extension org.eclipse.core.runtime.adapters ou en
 * contribuant à la même extension que la section originale.
 * 
 * 
 * 2. L'ajout de Listener sur des Points Stratégiques d'écoute du RCP Ex: a:
 * IExtensionRegistry registry = Platform.getExtensionRegistry();
 * registry.addRegistryChangeListener(new IRegistryChangeListener()
 * 
 * 3. L'usage des APIs Public pour explorer les Objets enregistrées lorsque le
 * Listening est trop tardif (phase d'initialisation manquée) Les 'Registry'
 * Sinon, depuis WorkbenchPlugin plugin = WorkbenchPlugin.getDefault()
 * WorkbenchWindow window = (WorkbenchWindow)
 * PlatformUI.getWorkbench().getActiveWorkbenchWindow();
 * 
 * Runtime: - 1. L'Activator principal du plugin est d'abord démarré. - 2. Ce
 * Startup ensuite.
 * 
 */
public class Startup implements IStartup {

	static Log LOGGER = ArcPluginLogger.getLogger(Startup.class);
	
	public static final String ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS = "org.architectonie.archi.menu.myPreferredViews";
	public static final String ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS_MANAGED = ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS
			+ ".managed";

	public static final String ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION = "org.architectonie.archi.menu.myExtension";
	public static final String ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION_MANAGED = "org.architectonie.archi.menu.myExtension.managed";
	public static final String MENU_OPEN_EXTENSION_PRESPECTIVE = "org.architectonie.archi.menu.myExtension.openMyExtensionPerspective";

	// My Listener


	@Override
	public void earlyStartup() {

		IWorkbench workbench = PlatformUI.getWorkbench();
		workbench.getDisplay().asyncExec(() -> {
			IWorkbenchWindow window = workbench.getActiveWorkbenchWindow();
			if (window != null) {
				IWorkbenchPage page = window.getActivePage();
				if (page != null) {
					page.addPartListener(new ArcPartListener());
					// Vues restaurées au démarrage : leur partOpened a précédé l'enregistrement
					// du listener -> on décore aussi les éditeurs déjà ouverts (avec retries bornés)
					org.artec.activators.ArcViewPartRegister.decorateOpenDiagramEditorsWithRetry(window);

				}
			}
		});

		// ____________________________________________________________________
		// Plumber

		// extension_plumber(workbench);

		// ____________________________________________________________________
		// Profils Artec "externes" (entités propres au plugin Architectonie) :
		// enregistrés dans le module artec-archi via le hook ArcArchiProfileUtils.registerExtraProfile
		// pour être attribués à chaque nouveau modèle, sans dupliquer la classe utilitaire.
		registerExtraArtecProfiles();

		// À l'ouverture de chaque modèle (créé ou ouvert), s'assurer que les profils Artec
		// (stereotypes + icônes) y sont déclarés — les manquants sont ajoutés une seule fois.
		// Couvre aussi les modèles déjà ouverts au démarrage de la session.
		Display.getDefault().asyncExec(() -> {
			IEditorModelManager modelManager = IEditorModelManager.INSTANCE;
			modelManager.addPropertyChangeListener(new ArchiModelPropertyListener());
			for (IArchimateModel m : modelManager.getModels()) {
				if (m != null) {
					ArcArchiProfileUtils.ensureProfilesOnModel(m);
				}
			}
		});

		// ____________________________________________________________________
		// Porcelain
		plugin_introspection();

		registry_declare_menu_anchors();

		registry_listening();

		user_properties_listening();

		extension_timeliner();

		

		// ((WorkbenchWindow)window).get.register(fActionSave);

		// earlyStartup_workbench_listening();

		// extracted(workbench);

		// Attendre que le workbench soit prêt
		// IWorkbench workbench = PlatformUI.getWorkbench();

	}

	private void extension_plumber(IWorkbench workbench) {
		// Ajouter un écouteur de fenêtre
		workbench.addWindowListener(new WindowOpenListener());

		// Ajouter un écouteur de plateforme
		workbench.addWorkbenchListener(new WorkbenchListener());

		// Ajouter un écouteur de partie
		IWorkbenchWindow window = workbench.getActiveWorkbenchWindow();
		if (window != null) {
			window.getPartService().addPartListener(new ArcPartListener());
			// Ajouter un écouteur de sélection
			window.getSelectionService().addSelectionListener(new SelectionListener());
		}
	}

	protected void plugin_introspection() {
		String l_app_name = WorkbenchPlugin.getDefault().getAppName();
		Logger.info(MyPluginHelper.MY_RCP_LISTENER + MyPluginHelper._BAR__);
		Logger.info(MyPluginHelper.MY_RCP_LISTENER + "AppName = " + l_app_name);
		String l_symbolic_name = WorkbenchPlugin.getDefault().getBundle().getSymbolicName();
		Logger.info(MyPluginHelper.MY_RCP_LISTENER + "SymbolicName = " + l_symbolic_name);
		Logger.info(MyPluginHelper.MY_RCP_LISTENER + MyPluginHelper._BAR__);

	}

	protected void registry_listening() {
		IExtensionRegistry registry = Platform.getExtensionRegistry();
		registry.addRegistryChangeListener(new IRegistryChangeListener() {

			@Override
			public void registryChanged(IRegistryChangeEvent event) {
				IExtensionDelta[] deltas = event.getExtensionDeltas("org.eclipse.ui.views");
				for (IExtensionDelta delta : deltas) {
					if (delta.getKind() == IExtensionDelta.ADDED) {
						Logger.info(
								"My RCP Registry Event : new View to registered : " + delta.getExtension().getLabel());
					}
				}

			}
		}, "org.eclipse.ui.views");

		registry_stating(true);

	}

	@SuppressWarnings({ "restriction", "null" })
	private void registry_declare_menu_anchors() {
		// Ajouter ici la logique pour configurer vos menus
		Display.getDefault().asyncExec(() -> {

			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();

			Logger.info("My RCP Registry add Menu for Registred_View : adding submenus anchors...");

			// myViewManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());

			@SuppressWarnings("restriction")
			MenuManager my_static_anchor_myPreferedViews = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS);

			MenuManager myPreferredViewMenu = null;

			if (my_static_anchor_myPreferedViews != null) {
				myPreferredViewMenu = my_static_anchor_myPreferedViews;
			} else {
				myPreferredViewMenu = new MenuManager("My Preferred Views (dyn.)",
						ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS);
				window.getMenuManager().add(myPreferredViewMenu);
			}

			MenuManager managedViewsMenu = null;
			for (org.eclipse.jface.action.IContributionItem item : myPreferredViewMenu.getItems()) {
				if (item instanceof MenuManager candidate
						&& ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS_MANAGED.equals(candidate.getId())) {
					managedViewsMenu = candidate;
					break;
				}
			}
			if (managedViewsMenu == null) {
				managedViewsMenu = new MenuManager("Managed Views",
						ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS_MANAGED);
				myPreferredViewMenu.add(managedViewsMenu);
			}
			managedViewsMenu.addMenuListener(new MyManageViewsMenuListener());

			// ___________________________________________

			MenuManager my_static_anchor_myExtension = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION + "/"
							+ ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION_MANAGED);

			MenuManager vboMenu = new MenuManager("Vince Extension (dyn.)", ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION);
			MenuManager vboManageViewsMenu = new MenuManager("Manage my Views (dyn)",
					ORG_ARCHITECTONIE_ARCHI_MENU_MY_EXTENSION + ".manageViews");
			// vboManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
			vboMenu.add(vboManageViewsMenu);

			window.getMenuManager().add(vboMenu);

			// Mettre à jour la barre de menu
			window.getMenuManager().update(true);
			window.getMenuBarManager().update(true);
			Logger.info("My RCP Registry add Menu for Registred_View : added submenus anchors to "
					+ window.getMenuBarManager().getId());

		});
	}

	@SuppressWarnings("restriction")
	private void user_properties_listening() {
		Display.getDefault().asyncExec(() -> {
			Logger.info("My RCP Listener for UserProperties Extension");

			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();

			window.getPartService().addPartListener(new MyPropertySheetListener());

		});

	}

	private void extension_timeliner() {
		Display.getDefault().asyncExec(() -> {
			Logger.info("My RCP Listener - Extension - Timeliner.");
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			// Create Now
			IWorkbenchAction fActionCreateNow = AddNowOnTimeLineAction.TIMELINE_NOW_MODEL.create(window);
			
			// Create Now
			
			AddNowAndAttachedGroupOnTimeLineAction.add_and_attach_menu();
			AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction.add_and_attach_menu();
			AddJourneyOnTimeLineAction.add_and_attach_menu();
			AddJourneyAndMonthAndYearOnTimeLineAction.add_and_attach_menu();
			

		});

	}

	private void registry_stating(boolean pForceSupraRegistration) {

		Display.getDefault().asyncExec(() -> {

			IExtensionRegistry registry = Platform.getExtensionRegistry();
			IExtensionPoint viewsExtensionPoint = registry.getExtensionPoint("org.eclipse.ui.views");
			IExtension[] extensions = viewsExtensionPoint.getExtensions();

			for (IExtension extension : extensions) {
				Logger.info("My RCP Registry State: Extension : " + extension.getLabel());
				IConfigurationElement[] configElements = extension.getConfigurationElements();
				for (IConfigurationElement configElement : configElements) {
					String l_id_of_view = configElement.getAttribute("id");
					String l_name_of_view = configElement.getAttribute("name");
					Logger.info("My RCP Registry State: Registred_View : " + "           id=" + l_id_of_view + ", "
							+ "         name=" + l_name_of_view + ", " + "class=");
					if (pForceSupraRegistration && l_name_of_view != null
							&& (implementsInterface(l_id_of_view, IArtecViewPart.class)
									|| implementsInterface(l_id_of_view, PaletteViewer.class)
									|| l_id_of_view == "org.eclipse.gef.ui.palette_view"
					// || implementsInterface(l_id_of_view, ArchimateDiagramEditor.class)
					)) {
						// && (l_name_of_view.endsWith("Terminal") ||
						// l_name_of_view.startsWith("Propert"))) {
						// "org.architectonie.archi.views.CustomTerminalView" "Mon Terminal"
						// if (l_id_of_view.endsWith("propertiesView") ||
						// l_id_of_view.endsWith("TerminalsView")) {

						registry_add_menu_for_view(configElement);
						// }
					}
				}
			}
		});

	}

	/**
	 * Vérifie si une classe (dont le nom est passé en String) implémente une
	 * interface donnée.
	 * 
	 * @param className      Nom qualifié de la classe (ex: "java.util.ArrayList").
	 * @param interfaceClass Objet Class<?> de l'interface (ex: List.class).
	 * @return true si la classe implémente l'interface, false sinon.
	 */
	public static boolean implementsInterface(String className, Class<?> interfaceClass) {
		try {
			Class<?> clazz = Class.forName(className);
			return interfaceClass.isAssignableFrom(clazz);
		} catch (ClassNotFoundException e) {
			System.err.println("Classe introuvable : " + e.getMessage());
			return false;
		}
	}

	@SuppressWarnings("restriction")
	private void registry_add_menu_for_view(IConfigurationElement pConfigElement) {
		Logger.info("My RCP Registry add Menu for Registred_View : " + pConfigElement.getAttribute("name"));
		// Attendre que la fenêtre soit disponible

		IWorkbench workbench = PlatformUI.getWorkbench();

		Display.getDefault().asyncExec(() -> {
			@SuppressWarnings("restriction")
			WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			Logger.info("My RCP Registry add Menu for Registred_View : " + pConfigElement.getAttribute("name")
					+ " - add submenus anchors..");

			@SuppressWarnings("restriction")
			MenuManager my_static_anchor_view_managed = (MenuManager) window.getMenuManager()
					.findMenuUsingPath(ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS + "/"
							+ ORG_ARCHITECTONIE_ARCHI_MENU_MY_PREFERRED_VIEWS_MANAGED);

			MenuManager subMenu = new MenuManager(pConfigElement.getAttribute("name"),
					"mon.sous.menu.id." + pConfigElement.getAttribute("name"));
			subMenu.add(new Action("Open the View") {
				@SuppressWarnings("restriction")
				@Override
				public void run() {

					// _________________________________________________________________
					Display.getDefault().asyncExec(() -> {

						IWorkbenchPage page = window.getActivePage();
						if (page != null) {
							// Vérifier si la vue est déjà ouverte

							String[] attributs_names = pConfigElement.getAttributeNames();

							String l_view_name = pConfigElement.getAttribute("id");
							if (page.findView(l_view_name) == null) {
								try {
									// Ouvrir la vue dans la perspective active
									page.showView(l_view_name, null, IWorkbenchPage.VIEW_CREATE);
								} catch (Exception e) {
									e.printStackTrace();
								}
							}
						} else {
							MessageDialog.openInformation(window.getShell(), "Info",
									"View is already present on active Page/Prespective !");
						}
					});
				}
			});
			my_static_anchor_view_managed.add(subMenu);

			// Mettre à jour la barre de menu
			window.getMenuBarManager().update(true);
		});
		// Ajouter les menus à la barre de menu de la fenêtre

	}

//	private void extracted(IWorkbench workbench) {
//		workbench.getDisplay().asyncExec(() -> {
//			// Ici, le workbench est prêt
//			IEditorModelManager modelManager = IEditorModelManager.INSTANCE; // IEditorModelManager.INSTANCE; // Obtenez
//																				// le manager de modèle
//
//			modelManager.addPropertyChangeListener(new ArchiModelPropertyListener());
//
//			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
//			if (window != null) {
//
//				// _________________________________________________________________
//				// Windows dynamic View
//				earlyStartup_views_listening();
//
//				earlyStartup_registration_of_Menu_Extensions();
//
//				// _________________________________________________________________
//
//				IWorkbenchPage page = window.getActivePage();
//				if (page != null) {
//					// Vérifier si la vue est déjà ouverte
//
//					if (page.findView(SimpleListenerView.class.getName()) == null) {
//						try {
//							// Ouvrir la vue dans la perspective active
//							page.showView(SimpleListenerView.class.getName(), null, IWorkbenchPage.VIEW_ACTIVATE);
//						} catch (Exception e) {
//							e.printStackTrace();
//						}
//					}
//
//					/*
//					 * // Vérifier si la vue est déjà ouverte if
//					 * (page.findView(CustomTerminalView.class.getName()) == null) { try { // Ouvrir
//					 * la vue dans la perspective active
//					 * page.showView(CustomTerminalView.class.getName(), null,
//					 * IWorkbenchPage.VIEW_ACTIVATE); } catch (Exception e) { e.printStackTrace(); }
//					 * }
//					 */
//				}
//			}
//		});
//	}

	// Profils d'entités propres au plugin Architectonie (WP, JIRA, artefacts observés,
	// TechnicalProcess) : créés une seule fois, enregistrés dans le module artec-archi via
	// ArcArchiProfileUtils.registerExtraProfile, et référencés par ArcProfileDecoratorUtils.
	public static final IProfile ARC_PROFILE__WP = new ArcProjectWorkPackage().createArcOnPrimaryProfile();
	public static final IProfile ARC_PROFILE__JIRA = new ArcJiraEvent().createArcOnPrimaryProfile();
	public static final IProfile ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED = new ArcSimplObservedFileArtefact().createArcOnPrimaryProfile();
	public static final IProfile ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED = new ArcSimplePeriObservedFileArtefact().createArcOnPrimaryProfile();
	public static final IProfile ARC_PROFILE__TECHNICAL_PROCESS = new ArcTechnicalProcess().createArcOnPrimaryProfile();

	/**
	 * Enregistre dans le module artec-archi les profils d'entités propres au plugin
	 * (WP, JIRA, artefacts observés, TechnicalProcess) : ils seront attribués à chaque
	 * nouveau modèle par ArcArchiProfileUtils.attributProfilesOnModel, une seule fois par modèle.
	 */
	private void registerExtraArtecProfiles() {
		ArcArchiProfileUtils.registerExtraProfile(ARC_PROFILE__WP);
		ArcArchiProfileUtils.registerExtraProfile(ARC_PROFILE__JIRA);
		ArcArchiProfileUtils.registerExtraProfile(ARC_PROFILE__ARTEFACT_SIMPLE_FILE_OBSERVED);
		ArcArchiProfileUtils.registerExtraProfile(ARC_PROFILE__ARTEFACT_SIMPLE_FILE_PERIODIC_OBSERVED);
		ArcArchiProfileUtils.registerExtraProfile(ARC_PROFILE__TECHNICAL_PROCESS);
	}

	/**
	 * To address dynamic View registration and Menu Consolidation
	 */
	public void earlyStartup_workbench_listening() {
		IWorkbench workbench = PlatformUI.getWorkbench();
		workbench.addWindowListener(new ArcIWindowListenerImpl());
	}

//	/**
//	 * To address dynamic View registration and Menu Consolidation
//	 */
//	public void earlyStartup_views_listening() {
//		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
//		if (window != null) {
//			MenuManager vboManageViewsMenu = new MenuManager("Gérer les Vues",
//					"org.architectonie.archi.menu.vbo.manageViews");
//			vboManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//
//			MenuManager myViewManageViewsMenu = new MenuManager("Gérer les Vues",
//					"org.architectonie.archi.menu.myViews.manageViews");
//			myViewManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//		}
//	}

//	@SuppressWarnings("restriction")
//	public void earlyStartup_registration_of_Menu_Extensions() {
//		@SuppressWarnings("restriction")
//		WorkbenchWindow window = (WorkbenchWindow) PlatformUI.getWorkbench().getActiveWorkbenchWindow();
//		if (window != null) {
//			@SuppressWarnings("restriction")
//			IMenuManager menuService = window.getMenuBarManager();
//
//			// Ajouter le menu VBO
//			MenuManager vboMenu = new MenuManager("VBO", "org.architectonie.archi.menu.vbo");
//			MenuManager vboManageViewsMenu = new MenuManager("Gérer les Vues",
//					"org.architectonie.archi.menu.vbo.manageViews");
//			vboManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//			vboMenu.add(vboManageViewsMenu);
//			menuService.add(vboMenu);
//
//			// Ajouter le menu MyView
//			MenuManager myViewMenu = new MenuManager("MyView", "org.architectonie.archi.menu.myview");
//			MenuManager myViewManageViewsMenu = new MenuManager("Gérer les Vues",
//					"org.architectonie.archi.menu.myview.manageViews");
//			myViewManageViewsMenu.addMenuListener(new MyManageViewsMenuListener());
//			myViewMenu.add(myViewManageViewsMenu);
//			menuService.add(myViewMenu);
//
//			window.updateActionBars();
//		}
//	}

	private static class WindowOpenListener implements IWindowListener {
		@Override
		public void windowOpened(IWorkbenchWindow window) {
			System.out.println("Fenêtre ouverte : " + window.getShell().getText());
		}

		@Override
		public void windowClosed(IWorkbenchWindow window) {
			System.out.println("Fenêtre fermée : " + window.getShell().getText());
		}

		@Override
		public void windowActivated(IWorkbenchWindow window) {
			System.out.println("Fenêtre activée : " + window.getShell().getText());
		}

		@Override
		public void windowDeactivated(IWorkbenchWindow window) {
			System.out.println("Fenêtre désactivée : " + window.getShell().getText());
		}
	}

	private static class WorkbenchListener implements IWorkbenchListener {
		@Override
		public boolean preShutdown(IWorkbench workbench, boolean forced) {
			System.out.println("Arrêt de la plateforme en cours...");
			return true;
		}

		@Override
		public void postShutdown(IWorkbench workbench) {
			System.out.println("Plateforme arrêtée.");
		}
	}

	private static class SelectionListener implements ISelectionListener {
		@Override
		public void selectionChanged(IWorkbenchPart part, ISelection selection) {
			System.out.println("Sélection changée dans : " + part.getTitle());
		}

	}

}
