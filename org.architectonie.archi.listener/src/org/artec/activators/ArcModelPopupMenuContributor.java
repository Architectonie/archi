package org.artec.activators;

import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MenuAdapter;
import org.eclipse.swt.events.MenuEvent;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.e4.compatibility.CompatibilityPart;

import com.archimatetool.editor.views.tree.TreeModelView;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.doma.arcon.refactor.ArcMergeMenuActions;
import org.artec.doma.arcon.base.ArcModel;

/**
 * FEAT_023 - "(@@) Artec ..." : sous-menu du popup de la vue 'Models' (TreeModelView),
 * 100 % en code Java avec des API publiques uniquement (SWT / JFace / org.eclipse.ui) :
 * aucune classe e4 interne, aucune déclaration plugin.xml.
 *
 * Mécanisme : on localise la vue Models par son id
 * ({@code com.archimatetool.editor.treeModelView}), on unwrap le CompatibilityPart e4,
 * on récupère le {@link Menu} SWT posé par TreeModelView sur le contrôle de l'arbre,
 * et on y ajoute un {@link MenuAdapter} : à chaque ouverture (menuShown, exécuté APRÈS
 * le rebuild du MenuManager d'Archi), on ajoute notre entrée en cascade EN QUEUE
 * (append, sans index) => après "Close model" et les items standard.
 *
 * Le sous-menu réagit à la sélection (modèle avec l'aspect ArcModel, testé côté
 * artec-archi via {@link ArcModel#hasArcModelAspect}) ; le tout est débrayable par le
 * toggle {@link ArcFeatures#isActive}(FEAT_023_ARC_MENU) — point de décision unique.
 */
public final class ArcModelPopupMenuContributor {

	/**
	 * Lot « labels menus » 2026-12-22 (réserve rev-menu-labels2 n°1) : label de l'item
	 * « as Model » extrait en constante pour être verrouillé par le harnais
	 * {@code ArcAspectMenuLabelsCharacterization} (un MenuItem SWT n'est pas testable headless).
	 */
	static final String AS_MODEL_LABEL = "as Model (ArcModel)";

	private static final org.apache.commons.logging.Log LOGGER =
			ArcPluginLogger.getLogger(ArcModelPopupMenuContributor.class);

	/** Log WARN (visible dans la console/log Eclipse) + System.out. */
	private static void log(String msg) {
		LOGGER.warn(msg);
		System.out.println(msg);
	}

	/** Libellé du sous-menu, porté par la feature FEAT_023. */
	public static final String MENU_LABEL = ArcFeatureId.FEAT_023_ARC_MENU.title(); // "(@@) Artec ..."

	/** Id de la vue Models (plugin.xml com.archimatetool.editor). */
	public static final String MODELS_VIEW_ID = "com.archimatetool.editor.treeModelView";

	private static final java.util.Set<Menu> ATTACHED_MENUS =
			java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

	private ArcModelPopupMenuContributor() {
	}

	/**
	 * Installe le sous-menu "(@@) Artec ..." en queue du popup de la vue Models.
	 * Appelé à l'init du plugin ; protégé par le toggle FEAT_023.
	 * Couvre aussi le cas où la vue Models est déjà ouverte (itération des vues existantes).
	 */
	public static boolean install() {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_023_ARC_MENU)) {
			log("[ModelMenu] FEAT_023 inactif -> pas de sous-menu '(@@) Artec ...'");
			return true; // fait (désactivé)
		}
		// Appelé depuis IWindowListener.windowOpened : le workbench existe ici.
		// Garde-fou quand même si appelé trop tôt.
		IWorkbenchWindow window;
		try {
			window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		} catch (IllegalStateException notYet) {
			log("[ModelMenu] workbench pas encore créé -> install() à replanifier");
			return false;
		}
		if (window == null || window.getActivePage() == null) {
			log("[ModelMenu] pas de fenêtre/page active à l'init -> install() à replanifier");
			return false;
		}
		IWorkbenchPage page = window.getActivePage();
		// 1) vue Models déjà ouverte
		attachToView(page.findView(MODELS_VIEW_ID));
		// 2) toutes les vues déjà ouvertes (filet)
		for (IViewPart v : page.getViews()) {
			attachToView(v);
		}
		// 3) filet absolu : filtre SWT.Show (API publique) qui détecte le popup Models
		//    par sa signature (1er item "Close model") et y attache directement,
		//    sans dépendre du partOpened.
		installShowFilter();
		// 4) attache différé : tant que la vue Models n'est pas trouvable ou que son menu
		//    SWT n'est pas posé, on réessaie périodiquement (modification dynamique "plus tard").
		installDeferredAttach(display());
		log("[ModelMenu] FEAT_023: install() terminé (vues ouvertes + filtre SWT.Show + retry différé)");
		return true;
	}

	private static org.eclipse.swt.widgets.Display display() {
		return org.eclipse.swt.widgets.Display.getDefault();
	}

	/** Réessaie d'attacher le sous-menu à la vue Models toutes les secondes (max ~2 min). */
	private static void installDeferredAttach(org.eclipse.swt.widgets.Display display) {
		final int[] attempt = {0};
		final int MAX = 120;
		Runnable[] task = new Runnable[1];
		task[0] = new Runnable() {
			@Override
			public void run() {
				if (!ArcFeatures.isActive(ArcFeatureId.FEAT_023_ARC_MENU)) {
					return; // toggle off : on arrête de réessayer
				}
				attempt[0]++;
				TreeModelView modelsView = findModelsView();
				if (modelsView != null) {
					attachToView(modelsView, 0); // retry interne si menu pas encore posé
					if (isAttachedTo(modelsView)) {
						log("[ModelMenu] FEAT_023: attache différé réussi (attempt=" + attempt[0] + ")");
						return; // stop
					}
				}
				if (attempt[0] < MAX) {
					display.timerExec(1000, task[0]);
				} else {
					log("[ModelMenu] FEAT_023: attache différé abandonné après " + MAX + " essais");
				}
			}
		};
		display.timerExec(1000, task[0]);
		log("[ModelMenu] FEAT_023: attache différé planifié (1s x " + 120 + ")");
	}

	/** @return true si le menu SWT de la vue Models est déjà dans ATTACHED_MENUS */
	private static boolean isAttachedTo(TreeModelView modelsView) {
		if (modelsView == null || modelsView.getViewer() == null) {
			return false;
		}
		Control control = modelsView.getViewer().getControl();
		Menu menu = control != null ? control.getMenu() : null;
		return menu != null && ATTACHED_MENUS.contains(menu);
	}

	/** Filtre global SWT.Show : à l'ouverture d'un menu, si c'est le popup Models, on y attache le sous-menu. */
	private static void installShowFilter() {
		org.eclipse.swt.widgets.Display display = org.eclipse.swt.widgets.Display.getDefault();
		display.addFilter(SWT.Show, event -> {
			if (!ArcFeatures.isActive(ArcFeatureId.FEAT_023_ARC_MENU)) {
				return;
			}
			if (event.widget instanceof Menu menu && isModelsTreePopup(menu, display)) {
				TreeModelView modelsView = findModelsView();
				Control control = modelsView != null && modelsView.getViewer() != null
						? modelsView.getViewer().getControl() : display.getCursorControl();
				if (attachTo(menu, modelsView, control)) {
					log("[ModelMenu] FEAT_023: popup Models détecté (filtre SWT.Show) -> sous-menu '" + MENU_LABEL + "' attaché");
				}
			}
		});
		log("[ModelMenu] FEAT_023: filtre SWT.Show installé");
	}

	/** @return true si le menu est le popup de la vue Models : 1er item "Close..." ou curseur sur l'arbre Models. */
	private static boolean isModelsTreePopup(Menu menu, org.eclipse.swt.widgets.Display display) {
		try {
			if (menu.getItemCount() > 0 && menu.getItem(0).getText() != null
					&& menu.getItem(0).getText().toLowerCase().startsWith("close")) {
				return true;
			}
		} catch (Exception ex) {
			// ignore
		}
		// au 1er show le menu peut être vide (rebuild après le filtre) : le curseur est sur l'arbre Models
		Control cursorControl = display.getCursorControl();
		if (cursorControl instanceof org.eclipse.swt.widgets.Tree) {
			TreeModelView modelsView = findModelsView();
			return modelsView != null && modelsView.getViewer() != null
					&& modelsView.getViewer().getControl() == cursorControl;
		}
		return false;
	}

	/** @return la vue Models de la page active (findView + unwrap), ou null */
	private static TreeModelView findModelsView() {
		try {
			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			if (window == null || window.getActivePage() == null) {
				return null;
			}
			IViewPart view = window.getActivePage().findView(MODELS_VIEW_ID);
			IWorkbenchPart real = view;
			if (view instanceof CompatibilityPart cp && cp.getPart() != null) {
				real = cp.getPart();
			}
			if (real instanceof TreeModelView modelsView) {
				return modelsView;
			}
		} catch (Exception ex) {
			// ignore
		}
		return null;
	}

	/**
	 * Attache le sous-menu si la part passée (éventuellement wrappée e4) est la vue Models.
	 * Appelé depuis le IPartListener à chaque partOpened ; protégé par le toggle FEAT_023.
	 */
	public static void attachIfModelsView(IWorkbenchPart part) {
		if (!ArcFeatures.isActive(ArcFeatureId.FEAT_023_ARC_MENU)) {
			return;
		}
		log("[ModelMenu] attachIfModelsView: part=" + (part == null ? "null" : part.getClass().getName())
				+ " siteId=" + (part != null && part.getSite() != null ? part.getSite().getId() : "?"));
		if (part instanceof CompatibilityPart cp && cp.getPart() != null) {
			part = cp.getPart();
			log("[ModelMenu]   après unwrap: " + part.getClass().getName());
		}
		if (part instanceof TreeModelView modelsView) {
			attachToView(modelsView, 0);
			return;
		}
		// filet : identification par id de site de la vue Models
		if (part != null && part.getSite() != null && MODELS_VIEW_ID.equals(part.getSite().getId())) {
			try {
				IViewPart view = part.getSite().getPage().findView(MODELS_VIEW_ID);
				attachToView(view);
			} catch (Exception ex) {
				log("[ModelMenu] attach by siteId: " + ex);
			}
		}
	}

	/** Stop du plugin : on lâche les références (les listeners SWT meurent avec les menus). */
	public static void uninstall() {
		ATTACHED_MENUS.clear();
	}

	/** Unwrap e4 + attache au menu de la vue si c'est la vue Models. */
	private static void attachToView(IViewPart view) {
		if (view == null) {
			return;
		}
		IWorkbenchPart real = view;
		if (view instanceof CompatibilityPart cp && cp.getPart() != null) {
			real = cp.getPart();
		}
		if (real instanceof TreeModelView modelsView) {
			attachToView(modelsView);
		}
	}

	private static void attachToView(TreeModelView modelsView) {
		attachToView(modelsView, 0);
	}

	/** Attache au menu de la vue Models ; retry différé (asyncExec) si le menu SWT n'est pas encore posé. */
	private static void attachToView(TreeModelView modelsView, int attempt) {
		if (modelsView == null || modelsView.getViewer() == null) {
			return;
		}
		Control control = modelsView.getViewer().getControl();
		Menu menu = control != null ? control.getMenu() : null;
		if (menu == null) {
			if (attempt < 10) {
				log("[ModelMenu] menu SWT pas encore posé (attempt=" + attempt + ") -> retry asyncExec");
				org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> attachToView(modelsView, attempt + 1));
			}
			return;
		}
		attachTo(menu, modelsView, control);
		log("[ModelMenu] FEAT_023: sous-menu '" + MENU_LABEL + "' attaché au popup Models (queue)");
	}

	/** Attache le listener d'insertion en queue au menu SWT (idempotent par menu). */
	private static boolean attachTo(Menu menu, TreeModelView modelsView, Control unused) {
		if (!ATTACHED_MENUS.add(menu)) {
			return false; // déjà attaché
		}
		final MenuItem[] holder = new MenuItem[1];
		final MenuItem[] refHolder = new MenuItem[1];
		menu.addMenuListener(new MenuAdapter() {
			@Override
			public void menuShown(MenuEvent e) {
				// Le MenuManager d'Archi a déjà reconstruit le menu (son listener est posé avant le nôtre) :
				// on ajoute notre entrée en cascade EN QUEUE (append, sans index).
				if (holder[0] != null && !holder[0].isDisposed()) {
					holder[0].dispose();
				}
				MenuItem item = new MenuItem(menu, SWT.CASCADE); // append = fin de menu
				item.setText(MENU_LABEL);
				// Un cascade exige un menu DROP_DOWN : new Menu(item), PAS un menu popup
				Menu submenu = new Menu(item);
				item.setMenu(submenu);
				holder[0] = item;
				fill(submenu, modelsView);

				// FEAT_029 : sous-menu « o Refatoe o » (merge) sur le popup de l'arbre Models,
				// NON GRISÉ quand 2 entités compatibles sont sélectionnées dans l'arbre.
				if (ArcFeatures.isActive(ArcFeatureId.FEAT_029_MERGE)) {
					if (refHolder[0] != null && !refHolder[0].isDisposed()) {
						refHolder[0].dispose();
					}
					java.util.List<Object> sel = new java.util.ArrayList<>();
					org.eclipse.jface.viewers.ISelection treeSel =
							modelsView.getViewer() != null ? modelsView.getViewer().getSelection() : null;
					if (treeSel instanceof org.eclipse.jface.viewers.IStructuredSelection ss) {
						sel.addAll(ss.toList());
					}
					MenuItem refItem = new MenuItem(menu, SWT.CASCADE);
					refItem.setText(org.artec.doma.arcon.ArcGenericArchifieds.REFACTOR_SUBMENU);
					Menu refMenu = new Menu(refItem);
					refItem.setMenu(refMenu);
					refHolder[0] = refItem;
					org.eclipse.jface.action.MenuManager refMm = new org.eclipse.jface.action.MenuManager(
							org.artec.doma.arcon.ArcGenericArchifieds.REFACTOR_SUBMENU,
							ArcRefactorMenu.REFACTOR_MENU_ID);
					ArcRefactorMenu.fillRefactorMenu(refMm, sel, false); // règle stricte : 2 Arcons compatibles
					refMm.updateAll(true);
					refMm.fill(refMenu, -1); // matérialise le sous-menu dans le cascade SWT
					log("[ModelMenu] FEAT_029: sous-menu refactor attaché au popup Models, sel=" + sel.size()
							+ " mergeEnabled=" + ArcMergeMenuActions.isMergeMenuEnabled(sel));
				}
			}
		});
		return true;
	}

	/** Remplit le sous-menu (drop-down) selon la sélection courante de la vue Models. */
	private static void fill(Menu submenu, TreeModelView modelsView) {
		for (MenuItem old : submenu.getItems()) {
			old.dispose();
		}
		IArchimateModel model = selectedModel(modelsView);
		boolean featOn = ArcFeatures.isActive(ArcFeatureId.FEAT_023_ARC_MENU);
		boolean aspect = ArcModel.hasArcModelAspect(model);
		log("[ModelMenu] fill() model=" + (model == null ? "null" : model.getName())
				+ " feat023=" + featOn + " aspectArcModel=" + aspect);
		MenuItem asModel = new MenuItem(submenu, SWT.PUSH);
		asModel.setText(AS_MODEL_LABEL);
		asModel.setEnabled(featOn && aspect);
		asModel.addSelectionListener(new org.eclipse.swt.events.SelectionAdapter() {
			@Override
			public void widgetSelected(org.eclipse.swt.events.SelectionEvent e) {
				log("[ModelMenu] run: as Model sur " + (model == null ? "null" : model.getName()));
			}
		});
	}




	/** @return le modèle sélectionné dans la vue Models, ou null */
	private static IArchimateModel selectedModel(TreeModelView modelsView) {
		try {
			if (modelsView == null || modelsView.getViewer() == null) {
				return null;
			}
			org.eclipse.jface.viewers.ISelection sel = modelsView.getViewer().getSelection();
			if (sel instanceof org.eclipse.jface.viewers.IStructuredSelection structured
					&& !structured.isEmpty()
					&& structured.getFirstElement() instanceof IArchimateModelObject amo) {
				Object root = org.eclipse.emf.ecore.util.EcoreUtil.getRootContainer(amo);
				if (root instanceof IArchimateModel model) {
					return model;
				}
			}
		} catch (Exception ex) {
			// ignore
		}
		return null;
	}
}
