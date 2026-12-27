package org.artec.activators;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.apache.commons.logging.Log;
import org.artec.archanet.archi.constraints.ArchimateRelationClassType;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.RelationConstraintType;
import org.artec.archanet.archi.constraints.TransitivityLimitConstraint;
import org.artec.archanet.jgraph.ArchiGraphBuilder;
import org.artec.archanet.jgraph.results.ResultiveProjection;
import org.artec.archanet.jgraph.spaces.ArcArchiInitialSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateProjectionSpace;
import org.artec.doma.ArcArchimateDiagramModel_theViewUtils;
import org.artec.doma.ArcDiagramModelArchimateObjectUtils;
import org.artec.doma.ArcProfileGroupingHierarchy;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.artec.doma.arcon.aspects.commandable.ArcCommandEd;
import org.artec.doma.arcon.aspects.commandable.ArcCommandEd.ExecutingTaskAction;
import org.artec.doma.arcon.aspects.commandable.ArcCommandEd.ExecutingTaskDelegatedAction;
import org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble;
import org.artec.doma.arcon.aspects.commandable.ArcCommandAbleViews;
import org.artec.doma.arcon.aspects.base.pathable.IArcPathAble;
import org.artec.doma.arcon.aspects.representable.IArcRepresentAble;
import org.artec.doma.arcon.aspects.self.viewable.IArcSelfViewAble;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfTask;
import org.artec.doma.arcon.impl.profile.ProfileChangeHandler;
import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.export.GroupingDiagramFilter;
import org.artec.doma.export.GroupingFilterFactory;
import org.artec.doma.export.GroupingHistory;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.artec.view.ArcArchiDisplayUtil;
import org.eclipse.gef.ContextMenuProvider;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.EditPartViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.ActionContributionItem;
import org.eclipse.jface.action.IAction;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Menu;
import org.iridium.proc.java.executor.IdriCallable;
import org.iridium.proc.java.executor.IdriConsumer;
import org.iridium.proc.java.executor.obs.ExecutionComparator;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IPath;
import com.archimatetool.model.IProperty;

/**
 * @Feature(MentuItem,"Expose Data","FEAT_002","Menu for Concepts...")
 */
public class ArcConceptPopupMenuContributor implements IMenuListener {

	static Log LOGGER = ArcPluginLogger.getLogger(ArcConceptPopupMenuContributor.class);
	private final EditPartViewer viewer;

	public ArcConceptPopupMenuContributor(EditPartViewer viewer) {
		this.viewer = viewer;
	}

	/**
	 * Enregistre ce contributeur sur le ContextMenuProvider du viewer.
	 *
	 * @param viewer Le GraphicalViewer du diagramme.
	 */
	public static void register(EditPartViewer viewer) {
		// null-safe : au partOpened, le viewer peut être encore null -> on retente en asyncExec
		if (viewer == null) {
			System.out.println("[PopupMenu] register: viewer null, retry différé");
			org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
				// retry une fois avec le viewer de l'éditeur actif si toujours en init
			});
			return;
		}
		ContextMenuProvider provider = (ContextMenuProvider) viewer.getContextMenu();
		if (provider != null) {
			provider.addMenuListener(new ArcConceptPopupMenuContributor(viewer));
		}
	}

	@Override
	public void menuAboutToShow(IMenuManager manager) {
		if (isArchimateConceptSelected()) {
			MenuManager vinceExtensionMenu = ArcEclipseMenuUtils.searchInMenuManager(manager,
					IArcExtension.VINCE_EXTENSION_MENU);
			// Menu racine : s'il préexiste (menuAboutToShow est appelé à chaque ouverture sur
			// le même manager), on le vide — tout son contenu est reconstruit ci-dessous,
			// sinon « Local » / « Global » / « From Concept » apparaîtraient en double.
			boolean rootCreated = vinceExtensionMenu == null;
			if (rootCreated) {
				vinceExtensionMenu = new MenuManager(IArcExtension.VINCE_EXTENSION, IArcExtension.VINCE_EXTENSION_MENU);
			} else {
				vinceExtensionMenu.removeAll();
			}

			// --- Local ---
			MenuManager localMenu = new MenuManager("Local", "local.menu");
			vinceExtensionMenu.add(localMenu);
			MenuManager globalMenu = new MenuManager("Global", "global.menu");
			vinceExtensionMenu.add(globalMenu);

			// --- Ajout du sous-menu "View" avec deux options ---
			MenuManager localViewMenu = new MenuManager("Local View", "view.local.menu");
			localMenu.add(localViewMenu);
			MenuManager localAspectsMenu = new MenuManager("Local Aspects", "aspects.local.menu");
			localMenu.add(localAspectsMenu);

			localViewMenu.add(new RefreshSelectedDMOAction());
			localViewMenu.add(new GraphFromSelectedDMOAction());

			MenuManager globalViewMenu = new MenuManager("Global View", "global.view.menu");
			globalMenu.add(globalViewMenu);
			globalViewMenu.add(new RefreshAllDMOAction());
			MenuManager globalAspectsMenu = new MenuManager("Global Aspects", "aspects.global.menu");
			globalMenu.add(globalAspectsMenu);

			IDiagramModelArchimateComponent selectedComponent = getSelectedConceptComponent();
			if (selectedComponent != null) {
				IArchimateConcept selectedConcept = selectedComponent.getArchimateConcept();
				if (selectedConcept != null) {

					// Aspect Projectionable (étape 2a : sous-menu + actions MOCK, inertes)
					ArcProjectionAspectMenu.fill(localAspectsMenu, selectedConcept, selectedComponent);

					// Entités Controlled Archi Concept (ArcLightArcOnGenericArchified) :
					// clean/complete des attribute-properties, par aspect actif + général.
					// APPELÉ AVANT ArcRiskAspectMenu pour créer le menu d'actions "as @ Risk @".
					ArcGenericAspectMenu.fill(localAspectsMenu, selectedConcept);

					// FEAT_029 - Merge d'Arcons : sous-menu « o Refatoe o » placé JUSTE APRÈS
					// le menu « ..default-valued properties.. » (sélection multi, 2 Arcons requis)
					ArcRefactorMenu.fill(localAspectsMenu, viewer);

					// Aspect Riskable : actions de projection accrochées sous "as @ Risk @"
					// si l'entité est adaptée, sinon "Conférer l'aspect" sous l'activateur
					// "as Riskable ...".
					ArcRiskAspectMenu.fill(localAspectsMenu, selectedConcept);

					// Lot M1 — SPÉCIALISATIONS (types d'entité à profil principal, PAS des aspects —
					// arbitrage utilisateur 2026-12-23) : sous-menus « From $X » accrochés DIRECTEMENT
					// au Menu Contextuel sur entité (racine), pas dans « Local Aspects ».
					ArcJourneyFromMenu.fill(vinceExtensionMenu, selectedConcept, selectedComponent);
					ArcAdrFromMenu.fill(vinceExtensionMenu, selectedConcept);
					// Lot M2 — spécialisation Technical Process (FEAT_041, entité transférée vers
					// artec-archi) : sous-menu « From TechnicalProcess » à la racine également.
					ArcTechnicalProcessFromMenu.fill(vinceExtensionMenu, selectedConcept, selectedComponent);

					// Lot G1 « Fiches » (FEAT_040.1) — sous-menu « Shape... » (libellés anglais) dans
					// « Local View » : dimensionne la forme sélectionnée sur un format de page A4/A5
					// (taille exacte, position inchangée) via la commande undoable artec-archi.
					// Intègre aussi le sous-menu « Label... » (FEAT_042 LabelFit).
					ArcShapeMenu.fill(localViewMenu, selectedComponent);

					// FEAT_043 « Gravitic » — sous-menu « Gravitic... » : placement relatif
					// de formes par moteur physique à ressorts (positions privilégiées +
					// élasticité), exécuté dans le pool Iridium.
					ArcGraviticMenu.fill(localViewMenu, selectedComponent);

					Class aspect_really_class_able = IArcPathAble.isReallyPathAble(selectedConcept);
					String aspect_name = IArcPathAble.ASPECT_NAME;
					boolean aspect_really_ed = aspect_really_class_able != null
							&& IArcPathAble.isReallyPathEd(selectedConcept);
					Class aspect_class_able = IArcPathAble.class;

					if (aspect_really_class_able != null) {
						MenuManager localAspectsMenu_aspectable = new MenuManager(ArcAspectMenus.menuLabel(aspect_name, aspect_really_ed),
								"cmd.aspects.local.menu");

						localAspectsMenu.add(localAspectsMenu_aspectable);

						// Action
						if (!aspect_really_ed) {

							IAction action_aspectation = new AddAspectGeneric(aspect_name, aspect_class_able) {
								@Override
								protected void true_run(IDiagramModelArchimateComponent selectedObject) {
									ArcArchiProperties.createAndAddProperty(selectedObject.getArchimateConcept(),
											IArcPathAble.PROPERTY_ASPECT_PATHABLE_AROBASE_,
											IArcPathAble.DEFAULT_PATH_VALUES);
								}

							};

							localAspectsMenu_aspectable.add(action_aspectation);
						} else {
							localAspectsMenu_aspectable.add(new ArcCommandEd.CompletingTaskAction(selectedComponent));
							localAspectsMenu_aspectable
									.add(new ArcCommandEd.ExecutingTaskAction(selectedComponent,
											"Enforce " + IArcPathAble.ASPECT_PATHABLE_AROBASE_NAME + " and "
													+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " -> ",
											"cd ...") {
										@Override
										public void inner_run() {
											LOGGER.info(
													"Enforce " + IArcPathAble.ASPECT_PATHABLE_AROBASE_NAME + " ...");
											ArcArchiProperties.createOrReplaceProperty(
													selectedComponent.getArchimateConcept(),
													IArcPathAble.PROPERTY_ASPECT_PATHABLE_AROBASE_,
													IArcPathAble.DEFAULT_PATH_VALUES);

											String default_value = (selectedComponent
													.getArchimateConcept() instanceof IPath)
															? IArcCommandAble.DEFAULT_PATH_CMD_VALUE
															: IArcCommandAble.DEFAULT_CMD_VALUE;
											LOGGER.info("Enforce " + IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME
													+ " by " + default_value);
											ArcArchiProperties.createOrReplaceProperty(
													selectedComponent.getArchimateConcept(),
													IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_,
													default_value);
										}

									});

						}

					}

					aspect_really_class_able = ArcCommandAbleViews.isReallyCommandAble(selectedConcept);
					aspect_name = IArcCommandAble.ASPECT_NAME;
					aspect_really_ed = aspect_really_class_able != null
							&& IArcCommandAble.isReallyCommandEd(selectedConcept);
					aspect_class_able = IArcCommandAble.class;

					if (aspect_really_class_able != null) {
						MenuManager localAspectsMenu_aspectable = new MenuManager(ArcAspectMenus.menuLabel(aspect_name, aspect_really_ed),
								"cmd.aspects.local.menu");

						localAspectsMenu.add(localAspectsMenu_aspectable);

						// Action
						if (!aspect_really_ed) {

							IAction action_aspectation = new AddAspectGeneric(aspect_name, aspect_class_able) {
								@Override
								protected void true_run(IDiagramModelArchimateComponent selectedObject) {
									String default_value = (selectedComponent.getArchimateConcept() instanceof IPath)
											? IArcCommandAble.DEFAULT_PATH_CMD_VALUE
											: IArcCommandAble.DEFAULT_CMD_VALUE;
									ArcArchiProperties.createAndAddProperty(selectedObject.getArchimateConcept(),
											IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_, default_value);
								}

							};

							localAspectsMenu_aspectable.add(action_aspectation);
						} else {
							localAspectsMenu_aspectable.add(new ArcCommandEd.CompletingTaskAction(selectedComponent));
							localAspectsMenu_aspectable.add(new ArcCommandEd.ExecutingTaskAction(selectedComponent,
									"Enforce \\@path -> ", "cd or ${name}") {
								@Override
								public void inner_run() {
									LOGGER.info("Enforce " + IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " ...");
									String default_value = (selectedComponent.getArchimateConcept() instanceof IPath)
											? IArcCommandAble.DEFAULT_PATH_CMD_VALUE
											: IArcCommandAble.DEFAULT_CMD_VALUE;
									ArcArchiProperties.createOrReplaceProperty(selectedComponent.getArchimateConcept(),
											IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_, default_value);
									LOGGER.info("Run an Heavy Tasks Test "
											+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " Start");
									ArcIridiumManager.getInstance().getExecutorManager().logFrameworkMetrics();
									LOGGER.info("Run an Heavy Tasks Test "
											+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " End.");
								}
							});

							localAspectsMenu_aspectable
									.add(new ArcCommandEd.ExecutingTaskDelegatedAction<String>(selectedComponent,
											"Delegate Enforce @path -> ", "cd or ${name}", new IdriCallable<String>() {

												@Override
												public String call() throws Exception {

													LOGGER.info("Delegate Enforce "
															+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " ...");

													LOGGER.info("Run an Heavy Tasks Test "
															+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME
															+ " Start");
													try {
														Thread.currentThread().sleep(10000);
													} catch (InterruptedException e) {
														// TODO Auto-generated catch block
														e.printStackTrace();
													}
													ArcIridiumManager.getInstance().getExecutorManager()
															.logFrameworkMetrics();
													new ExecutionComparator(
															ArcIridiumManager.getInstance().getExecutorManager()
																	.getMetrics(),
															ArcArchiDisplayUtil.getUiThreadMetrics()).compareAndLog();
													LOGGER.info("Run an Heavy Tasks Test "
															+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME
															+ " End.");
													return "OK";
												}

											}, new IdriConsumer<String>() {
												public void accept(String t) {

													ArcArchiDisplayUtil.runInDisplayThread(new Runnable() {

														@Override
														public void run() {
															// TODO Auto-generated method stub
															LOGGER.info("Delegate Enforce but in UI "
																	+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME
																	+ " is Saying > " + t);
															String default_value = (selectedComponent
																	.getArchimateConcept() instanceof IPath)
																			? IArcCommandAble.DEFAULT_PATH_CMD_VALUE
																			: IArcCommandAble.DEFAULT_CMD_VALUE;
															ArcArchiProperties.createOrReplaceProperty(
																	selectedComponent.getArchimateConcept(),
																	IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_,
																	default_value);
														}
													});

												}
											}, new IdriConsumer<Throwable>() {
												// on Failure
												@Override
												public void accept(Throwable t) {
													LOGGER.error("Delegate Enforce "
															+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME
															+ "  throws Exception " + t.getMessage());
													t.printStackTrace();
												}
											}));

							// FEAT_0020_3. - Aspect @Commandable - Menu sous gestion de Thread
							subMenuContructionForCmdAspect(selectedComponent, localAspectsMenu_aspectable);

						}

					}
					if (IArcRepresentAble.isReallyRepresentAble(selectedConcept)) {
						MenuManager localAspectsMenu_Representation = new MenuManager(
								ArcAspectMenus.menuLabel(IArcRepresentAble.ASPECT_NAME,
										IArcRepresentAble.isReallyRepresented(selectedConcept)),
								"repr.aspects.local.menu");

						// Action

						IAction action = new AddAspectGeneric(IArcRepresentAble.ASPECT_NAME, IArcRepresentAble.class) {
							@Override
							protected void true_run(IDiagramModelArchimateComponent selectedObject) {
								ArcArchiProperties.createAndAddProperty(selectedObject.getArchimateConcept(),
										IArcRepresentAble.PROPERTY_ASPECT_REPRESENTABLE_AROBASE_REPRESENTATIONS,
										IArcRepresentAble.DEFAULT_REPRESENTATION_VALUES);
							}

						};

						class ActionContributionItemSmart extends ActionContributionItem {

							public ActionContributionItemSmart(IAction action) {
								super(action);
								this.setId(action.getId() + "_Smart");

							}

							@Override
							public void fill(Menu menu, int index) {
								// Récupérer le Display depuis le parent du menu
								Display display = menu.getParent().getDisplay();
								// Créer un widget personnalisé ici
								Composite customMenu = new Composite(menu.getParent(), SWT.NONE);
								customMenu.setBackground(new Color(display, 255, 0, 0));
								// Ajouter des éléments personnalisés...
							}

						}
						ActionContributionItem actionItem = new ActionContributionItemSmart(action);

						localAspectsMenu.add(localAspectsMenu_Representation);
						if (!IArcRepresentAble.isReallyRepresented(selectedConcept)) {
							localAspectsMenu_Representation.add(action);
							localAspectsMenu_Representation.add(actionItem);
						} else {
							localAspectsMenu_Representation.add(new AddAspectActionGeneric(
									IArcRepresentAble.ASPECT_NAME, IArcRepresentAble.class, "Add Okf...") {
								@Override
								protected void true_run(IDiagramModelArchimateComponent selectedObject) {
									LOGGER.info("OKF Definition... ");
								}

							});
						}

					}
					// Aspect Observable : ACTIVATEUR "as Observable ..." (id aspect.activator.obs),
					// masqué dès que l'aspect est actif (marqueur "@obs" : @obs.uri renseigné
					// ou toute property "@obs.*" présente). Le menu d'actions de l'aspect actif
					// est le sous-menu PARTAGÉ "as @ Observable @" (id aspect.menu.obs), créé/trouvé
					// via le registre ArcAspectMenus (ex. par ArcGenericAspectMenu).
					if (!isObsAspectActive(selectedConcept)) {
						MenuManager observableActivatorMenu = ArcAspectMenus.ensureAspectActivatorMenu(
								localAspectsMenu, "obs", IArcResourceSimplObservable.ASPECT_NAME); // "as Observable ..."
						observableActivatorMenu
								.add(new AddAspectGeneric(IArcResourceSimplObservable.ASPECT_NAME,
										ArcSimplObservedFileArtefact.class) {
									@Override
									protected void true_run(IDiagramModelArchimateComponent selectedObject) {
										ArcSimplObservedFileArtefact.updateArconView(
												selectedComponent.getArchimateConcept(), selectedObject);

									}
								});

					}

					// 2.2/2.3 : Task utilise le même registre de nommage que les autres
					// aspects. Le menu d'actions est partagé avec ArcGenericAspectMenu ;
					// Refresh et Completing sont disponibles pour tous les Taskable.
					if (IArcTaskAble.isReallyTaskAble(selectedConcept)) {
						if (!IArcTaskAble.isReallyTasked(selectedConcept)) {
							MenuManager taskActivatorMenu = ArcAspectMenus.ensureAspectActivatorMenu(
									localAspectsMenu, IArcTaskAble.ASPECT_KEY, IArcTaskAble.ASPECT_NAME);
							taskActivatorMenu.add(new AddAspectGeneric(IArcTaskAble.ASPECT_NAME, ArcTask.class) {
								@Override
								protected void true_run(IDiagramModelArchimateComponent selectedObject) {
									ArcControllerOfTask.updateArconView(selectedComponent.getArchimateConcept(), selectedObject);
								}
							});
						} else {
							MenuManager localAspectsMenu_Task = ArcAspectMenus.ensureAspectMenu(
									localAspectsMenu, IArcTaskAble.ASPECT_KEY, IArcTaskAble.ASPECT_MENU_LABEL);
							localAspectsMenu_Task.add(new RefreshSelectedDMOAction());
							localAspectsMenu_Task.add(new ArcControllerOfTask.CompletingTaskAction(selectedComponent));
							ArcAspectMenus.ensureAspectMenu(globalAspectsMenu,
									IArcTaskAble.ASPECT_KEY, IArcTaskAble.ASPECT_MENU_LABEL);
						}
					}

				}

			}

			// Ordre déterministe appliqué après toutes les contributions d'aspects.
			ArcAspectMenus.sortAspectMenus(localAspectsMenu);
			ArcAspectMenus.sortAspectMenus(globalAspectsMenu);

			// Sous-menu "From Concept"
			MenuManager fromGroupingMenu = new MenuManager("From Concept", "from.concept.menu");

			// Sous-menu "Recents Last 3 MENU Actions"
			MenuManager recentsMenu = new MenuManager("Recents Last 3 MENU Actions", "recents.menu");
			recentsMenu.add(new RecentAction("--- 1", 0)); // 0 = index du plus récent
			recentsMenu.add(new RecentAction("---- 2", 1));
			recentsMenu.add(new RecentAction("--- 3", 2));

			// Sous-menu "From Visual Concept"
			MenuManager fromVisualMenu = new MenuManager("From Visual Concept...", "from.visual.concept.menu");

			// Inside yet Outside
			MenuManager insideYetOutsideMenu = new MenuManager("Inside yet Outside", "inside.yet.outside.menu");
			insideYetOutsideMenu
					.add(new FilterConceptAction("inside_yet_outside_with_default", "avec profil 'default'"));
			insideYetOutsideMenu
					.add(new FilterConceptAction("inside_yet_outside_without_default", "sans profil 'default'"));

			// Inside
			MenuManager insideMenu = new MenuManager("Inside", "inside.menu");
			insideMenu.add(new FilterConceptAction("inside_with_default", "avec profil 'default'"));
			insideMenu.add(new FilterConceptAction("inside_without_default", "sans profil 'default'"));

			// Outside
			MenuManager outsideMenu = new MenuManager("Outside", "outside.menu");
			outsideMenu.add(new FilterConceptAction("outside_with_default", "avec profil 'default'"));
			outsideMenu.add(new FilterConceptAction("outside_without_default", "sans profil 'default'"));

			// Ajout des sous-menus
			fromVisualMenu.add(insideYetOutsideMenu);
			fromVisualMenu.add(insideMenu);
			fromVisualMenu.add(outsideMenu);

			// Sous-menu "From Visual Concept"
			MenuManager fromVisualButComplexMenu = new MenuManager("From Visual Concept yet Relations...",
					"from.visual.concept.relations.menu");
			fromGroupingMenu.add(fromVisualButComplexMenu);

			// Ajout des anciens menus d'export (optionnel)
			MenuManager exportWithDefaultMenu = new MenuManager("+with 'Default' Profile", "with.default.menu");
			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, false, false));
			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, true, false, false));
			exportWithDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, true, false));

			MenuManager exportWithoutDefaultMenu = new MenuManager("-without 'Default' Profile",
					"without.default.menu");
			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, false, true));
			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, true, false, true));
			exportWithoutDefaultMenu.add(new ExportGroupingElementsAction(viewer, false, true, true));

			fromVisualButComplexMenu.add(exportWithDefaultMenu);
			fromVisualButComplexMenu.add(exportWithoutDefaultMenu);

			// Ajout final
			fromGroupingMenu.add(recentsMenu);
			fromGroupingMenu.add(fromVisualMenu);
			vinceExtensionMenu.add(fromGroupingMenu);
			if (rootCreated) {
				manager.add(vinceExtensionMenu);
			}
		} else {
			LOGGER.warn("No Concept Selected... ");
			MenuManager vinceExtensionMenu = ArcEclipseMenuUtils.searchInMenuManager(manager,
					IArcExtension.VINCE_EXTENSION_MENU);
			// Menu racine : idem, on vide s'il préexiste (contenu reconstruit à chaque ouverture)
			boolean rootCreated = vinceExtensionMenu == null;
			if (rootCreated) {
				vinceExtensionMenu = new MenuManager(IArcExtension.VINCE_EXTENSION, IArcExtension.VINCE_EXTENSION_MENU);
			} else {
				vinceExtensionMenu.removeAll();
			}

			// --- Local ---
			MenuManager localMenu = new MenuManager("Local", "local.menu");
			vinceExtensionMenu.add(localMenu);
			MenuManager globalMenu = new MenuManager("Global", "global.menu");
			vinceExtensionMenu.add(globalMenu);

			// --- Ajout du sous-menu "View" avec deux options ---
			MenuManager localViewMenu = new MenuManager("Local View", "view.local.menu");
			localMenu.add(localViewMenu);
			MenuManager localAspectsMenu = new MenuManager("Local Aspects", "aspects.local.menu");
			localMenu.add(localAspectsMenu);


			// Aspect Riskable sur le diagramme complet (modèle actif) : "Projection of All Risks"
			IArchimateModel activeModelForRisk = ArcArchimateViewUtils.getActiveModel();
			if (activeModelForRisk != null) {
				ArcRiskAspectMenu.fillForDiagram(localAspectsMenu, activeModelForRisk);
			}
			// FEAT_029 - Merge d'Arcons : sous-menu « o Refatoe o » (sélection multi, 2 Arcons requis)
			ArcRefactorMenu.fill(localAspectsMenu, viewer);
			localViewMenu.add(new RefreshSelectedDMOAction());

			// FEAT_043/040 — Objet visuel SANS concept Archimate (ex. IDiagramModelGroup) :
			// exposer « Shape... » / « Gravitic... » dans « Local View ». Un Group porte ses
			// propres properties @visual.* (IProperties EMF persistées) ; la chaîne Shape/
			// Gravitic travaille sur IDiagramModelObject et résout le porteur de propriétés
			// (concept pour un ArchimateObject, le Group lui-même pour un Group).
			IDiagramModelObject selectedVisualDmo = getSelectedDiagramObject();
			if (selectedVisualDmo != null) {
				ArcShapeMenu.fill(localViewMenu, selectedVisualDmo);
				ArcGraviticMenu.fill(localViewMenu, selectedVisualDmo);
				// FEAT_044 — menu d'aspect « as @ Visual @ » pour un Group (artefact visuel sans
				// concept) dans « Local Aspects » : Clean/Complete @visual.* Group-aware.
				ArcGroupVisualMenu.fill(localAspectsMenu, selectedVisualDmo);
			}

			MenuManager globalViewMenu = new MenuManager("Global View", "global.view.menu");
			globalMenu.add(globalViewMenu);
			globalViewMenu.add(new RefreshAllDMOAction());
			MenuManager globalAspectsMenu = new MenuManager("Global Aspects", "aspects.global.menu");
			globalMenu.add(globalAspectsMenu);
			if (rootCreated) {
				manager.add(vinceExtensionMenu);
			}

			IArchimateModel activeModel = ArcArchimateViewUtils.getActiveModel();

			Class aspect_really_class_able = IArcSelfViewAble.isReallySelfViewAble(activeModel);
			String aspect_name = IArcSelfViewAble.ASPECT_NAME;

			boolean aspect_really_ed = aspect_really_class_able != null
					&& IArcSelfViewAble.isReallySelfViewEd(activeModel);

			if (aspect_really_class_able != null) {
				MenuManager localAspectsMenu_aspectable = new MenuManager(ArcAspectMenus.menuLabel(aspect_name, aspect_really_ed),
						"cmd.aspects.local.menu");

				localAspectsMenu.add(localAspectsMenu_aspectable);

				// Action
				if (aspect_really_ed) {
					String view_suffix = " - Vue 3 - Architecture de Donnée";
					menu_aspectual_get_or_add_view(localAspectsMenu_aspectable, activeModel, view_suffix);
					view_suffix = " - Vue 4 - Architecture Fonctionnelle";
					menu_aspectual_get_or_add_view(localAspectsMenu_aspectable, activeModel, view_suffix);
					view_suffix = " - Vue 5 - Architecture Applicative";
					menu_aspectual_get_or_add_view(localAspectsMenu_aspectable, activeModel, view_suffix);
					view_suffix = " - Vue 6 - Architecture Technologique";
					menu_aspectual_get_or_add_view(localAspectsMenu_aspectable, activeModel, view_suffix);
				}
			}

			// Inclut également le SelfView contribué après l'ajout du menu racine.
			ArcAspectMenus.sortAspectMenus(localAspectsMenu);
			ArcAspectMenus.sortAspectMenus(globalAspectsMenu);
		}
	}

	/**
	 * @param concept le concept sélectionné
	 * @return true si l'aspect Observable est actif sur le concept : marqueur
	 *         {@code @obs.uri} renseigné ({@link ArcSimplObservedFileArtefact#isSimpleObservable})
	 *         ou au moins une property de marqueur {@code @obs.*} présente.
	 */
	private static boolean isObsAspectActive(IArchimateConcept concept) {
		if (ArcSimplObservedFileArtefact.isSimpleObservable(concept)) {
			return true;
		}
		if (concept.getProperties() != null) {
			String markerPrefix = IArcResourceSimplObservable.ASPECT_OBS_PREFIX + ".";
			for (IProperty p : concept.getProperties()) {
				if (p.getKey() != null && p.getKey().startsWith(markerPrefix)) {
					return true;
				}
			}
		}
		return false;
	}

	/**
	 * @param localAspectsMenu
	 * @param activeModel
	 * @param view_suffix
	 */
	private final void menu_aspectual_get_or_add_view(MenuManager localAspectsMenu, IArchimateModel activeModel,
			String view_suffix) {
		String view_name = activeModel.getName() + view_suffix;
		menu_aspectual_get_or_add_view__by_name(localAspectsMenu, activeModel, view_name);
	}

	/**
	 * @param localAspectsMenu
	 * @param activeModel
	 * @param view_name
	 */
	private final void menu_aspectual_get_or_add_view__by_name(MenuManager localAspectsMenu,
			IArchimateModel activeModel, String view_name) {
		String create_view_label = "get or add View : " + view_name;
		localAspectsMenu
				.add(new ArcCommandEd.ExecutingTaskActionOnModel(activeModel, create_view_label, create_view_label) {
					@Override
					public void inner_run() {
						LOGGER.info(create_view_label + " ...");
						ArcArchimateDiagramModel_theViewUtils.getOrCreateViewInDirectory(activeModel, view_name, "Arch",
								"SubViews");
//					ArcArchiProperties.createOrReplaceProperty(activeModel,
//							IArcPathAble.PROPERTY_ASPECT_PATHABLE_AROBASE_,
//							IArcPathAble.DEFAULT_PATH_VALUES);
//					
//					String default_value = (activeModel instanceof IPath) ? IArcCommandAble.DEFAULT_PATH_CMD_VALUE : IArcCommandAble.DEFAULT_CMD_VALUE;
//					LOGGER.info(create_view_label + " by " + default_value);
//					ArcArchiProperties.createOrReplaceProperty(activeModel,
//							IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_,
//							default_value);
					}

				});
	}

	/**
	 * FEAT_0020_3. - Aspect @Commandable - Menu sous gestion de Thread
	 * 
	 * @param selectedComponent
	 * @param localAspectsMenu_aspectable
	 */
	private final void subMenuContructionForCmdAspect(IDiagramModelArchimateComponent selectedComponent,
			MenuManager localAspectsMenu_aspectable) {
		String actionLabel = "CHI - internal compute subMenu to Prevent CHI lag : ";

		ExecutingTaskDelegatedAction<Set<ExecutingTaskAction>> computedSubMenuCmdResolved = new ArcCommandEd.ExecutingTaskDelegatedAction<Set<ExecutingTaskAction>>(
				selectedComponent, actionLabel, "...", new IdriCallable<Set<ExecutingTaskAction>>() {

					@Override
					public Set<ExecutingTaskAction> call() throws Exception {
						Set<ExecutingTaskAction> clineSet = null;
						LOGGER.info(actionLabel + IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " ...");

						LOGGER.info(actionLabel + " - Run the possibly Heavy Tasks Menu @Commanded...");
						clineSet = ArcCommandEd.buildTaskActionSet(selectedComponent);
						ArcIridiumManager.getInstance().getExecutorManager().logFrameworkMetrics();
						new ExecutionComparator(ArcIridiumManager.getInstance().getExecutorManager().getMetrics(),
								ArcArchiDisplayUtil.getUiThreadMetrics()).compareAndLog();
						LOGGER.info(actionLabel + "Run an Heavy Tasks Test "
								+ IArcCommandAble.ASPECT_COMMANDABLE_AROBASE_NAME + " End.");
						return clineSet;
					}

				}, new IdriConsumer<Set<ExecutingTaskAction>>() {
					public void accept(Set<ExecutingTaskAction> t) {

						ArcArchiDisplayUtil.runInDisplayThread(new Runnable() {

							@Override
							public void run() {
								// TODO Auto-generated method stub
								LOGGER.info(actionLabel + "Delegate Enforce but in UI " + " is Saying > " + t);
								if (t != null) {
									for (ExecutingTaskAction eta : t) {
										localAspectsMenu_aspectable.add(eta);
									}
								}
							}
						});

					}
				}, new IdriConsumer<Throwable>() {
					// on Failure
					@Override
					public void accept(Throwable t) {
						LOGGER.error(actionLabel + " throws Exception " + t.getMessage());
						t.printStackTrace();
					}
				});

		// ___________________________________________________________________
		// @VERY IMPORTANT : this run split model from view via threading !
		computedSubMenuCmdResolved.run();

		// old code.
//							Set<ExecutingTaskAction> clineSet = ArcCommandEd.buildTaskActionSet(selectedComponent);
//							for (ExecutingTaskAction eta : clineSet) {
//								localAspectsMenu_aspectable.add(eta);
//							}
	}

	// --- Action pour rafraîchir TOUS les DMO du diagramme courant ---
	private class RefreshAllDMOAction extends Action {
		public RefreshAllDMOAction() {
			setText("Refresh All DMO");
		}

		@Override
		public void run() {
			LOGGER.info("Rafraîchissement manuel de TOUS les DMO du diagramme courant");
			ProfileChangeHandler.INSTANCE.refreshAllDMO();
		}
	}

	// --- Action pour rafraîchir UNIQUEMENT le DMO sélectionné ---
	private class RefreshSelectedDMOAction extends Action {
		public RefreshSelectedDMOAction() {
			setText("Refresh Selected DMO");
		}

		@Override
		public void run() {
			IDiagramModelArchimateComponent selectedObject = getSelectedConceptComponent();
			if (selectedObject != null) {
				LOGGER.info(" Rafraîchissement manuel du DMO sélectionné : " + selectedObject.getName());
				// Lot R1 (2026-12-23) — refresh MANUEL = demande explicite : mode force propagé.
				// La résolution reste sur le thread UI (PlatformUI) ; seule l'observation
				// Observable (I/O file/HTTP) part dans le pool Iridium global (ArcIridiumManager)
				// via ArcProfileDecoratorUtils.applyDecoration(..., forceObservable=true).
				org.artec.activators.ArcPluginLogger.logToView("Refresh DMO",
						"# refresh manuel demandé pour « " + selectedObject.getName()
								+ " » (observation forcée, pool Iridium)");
				ProfileChangeHandler.INSTANCE.refreshDMO(selectedObject.getArchimateConcept(), true, true);
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour le rafraîchissement");
				org.artec.activators.ArcPluginLogger.logToView("Refresh DMO",
						"# aucun DMO sélectionné — refresh annulé (selectionner un élément du diagramme)");
			}
		}
	}

	// --- Action pour Exploer un Graph depuis UNIQUEMENT le DMO sélectionné ---
	/**
	 * FEAT_0024_1_1 = "[#FEAT_0024_1_1]"; add Projective Graph with JGraphT.
	 */
	private class GraphFromSelectedDMOAction extends Action {
		public GraphFromSelectedDMOAction() {
			String FEAT_0024_1_1 = "[#FEAT_0024_1_1]"; // add Projective Graph with JGraphT.
			setText("Graph Projection from Selected DMO " + FEAT_0024_1_1);
		}

		@Override
		public void run() {
			IDiagramModelArchimateComponent selectedObject = getSelectedConceptComponent();
			if (selectedObject != null) {
				LOGGER.info(" Graph Projection manuel du DMO sélectionné : " + selectedObject.getName());

				// 2. Préparation des données

				ArcArchiInitialSpace initialSpace = new ArcArchiInitialSpace(Set.of(selectedObject));

				Set<IArchiRelationConstraint> initialRelationTypes = ArchimateRelationClassType
						.buildSetOfRelationConstraint(Set.of(IArchimateRelationship.class));
				ITransitivityLimit extensionLimitConstraint = new TransitivityLimitConstraint(3); // fini

				ArcArchimateExtendedSpace extendedInitialSpace = new ArcArchimateExtendedSpace(initialSpace,
						initialRelationTypes, extensionLimitConstraint);

				ITransitivityLimit projectionLimitConstraint = new TransitivityLimitConstraint(2); // Infini
				Set<IArchimateModelObject> selectedButContaining = new HashSet<IArchimateModelObject>();
				selectedButContaining.add((IArchimateModelObject) selectedObject);

				Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> projectionConstraintTypes = RelationConstraintType
						.getSetOfAllRelationConstraint();

				ArcArchimateProjectionSpace projectionSpace = new ArcArchimateProjectionSpace(
						new ArcArchiInitialSpace(selectedButContaining), projectionConstraintTypes,
						projectionLimitConstraint);

				// 3. Construction du graphe
				ResultiveProjection result = ArchiGraphBuilder.buildGraph("Projection_Utilisateur", // Namespace
						"projection_space_001", // ID
						initialSpace, // Éléments initiaux (dossiers)
						extendedInitialSpace, projectionSpace);

				// 4. Affichage du résumé
				result.printSummary();
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour la projection du graphe");
			}
		}
	}

	// --- Action pour activé un aspect
	private abstract class ActionViaAspectGeneric extends Action {
		String aspectName = "No name";
		Class<?> aspect = null;

		public ActionViaAspectGeneric(String aspectName, Class aspect) {
			super();
			this.aspectName = aspectName;
			this.aspect = aspect;
			setText("Warn -  <Aspect> " + this.aspectName + " with Class " + this.aspectName);
		}
	}

	// --- Action pour activé un aspect
	private abstract class AddAspectGeneric extends ActionViaAspectGeneric {

		public AddAspectGeneric(String aspectName, Class aspect) {
			super(aspectName, aspect);
			setText("Add <Aspect> " + this.aspectName + " on Selected DMO");
		}

		@Override
		public void run() {
			IDiagramModelArchimateComponent selectedObject = getSelectedConceptComponent();
			if (selectedObject != null) {
				LOGGER.info(" Affection d'un Aspect " + aspect + " au model : " + selectedObject.getName());
				true_run(selectedObject);
				ProfileChangeHandler.INSTANCE.refreshDMO(selectedObject.getArchimateConcept(), true);
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour le rafraîchissement");
			}
		}

		/**
		 * @param selectedObject
		 */
		protected abstract void true_run(IDiagramModelArchimateComponent selectedObject);
	}

	// --- Action pour activé un aspect
	private abstract class AddAspectActionGeneric extends ActionViaAspectGeneric {

		String actionLabel = "No Label";

		public AddAspectActionGeneric(String aspectName, Class aspect, String actionLabel) {
			super(aspectName, aspect);
			setText("Add <Action> " + actionLabel + " <Aspect> " + this.aspectName);
			this.actionLabel = actionLabel;
		}

		@Override
		public void run() {
			IDiagramModelArchimateComponent selectedObject = getSelectedConceptComponent();
			if (selectedObject != null) {
				LOGGER.info(" Affection d'une Action " + this.actionLabel + "sur un Aspect " + aspect + " au model : "
						+ selectedObject.getName());
				true_run(selectedObject);
				ProfileChangeHandler.INSTANCE.refreshDMO(selectedObject.getArchimateConcept(), true);
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour le rafraîchissement");
			}
		}

		/**
		 * @param selectedObject
		 */
		protected abstract void true_run(IDiagramModelArchimateComponent selectedObject);
	}

	/**
	 * Menu (@@) Activator
	 * 
	 * @return
	 */
	private boolean isArchimateConceptSelected() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IArchimateElement element = ((IDiagramModelArchimateObject) model).getArchimateElement();

					if (element != null) {
						return true;
					}
				}
				if (model instanceof IDiagramModelArchimateConnection) {
					IArchimateConcept concept = ((IDiagramModelArchimateConnection) model).getArchimateConcept();

					if (concept != null) {
						return true;
					}
				}
			}
		}
		return false;
	}

	/**
	 * Récupère le Component sélectionné dans le viewer
	 */
	private IDiagramModelArchimateComponent getSelectedConceptComponent() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) model;
					IArchimateElement element = diagramObject.getArchimateElement();
					if (element != null) {
						return diagramObject;
					}
				}

				if (model instanceof IDiagramModelArchimateComponent) {
					IDiagramModelArchimateComponent diagramCompo = (IDiagramModelArchimateComponent) model;
					IArchimateConcept concept = diagramCompo.getArchimateConcept();
					if (concept != null) {
						return diagramCompo;
					}
				}
			}
		}
		return null;
	}

	/**
	 * Récupère le premier DiagramObject visuel sélectionné (Group, ArchimateObject, ...),
	 * qu'il porte ou non un concept Archimate. À la différence de
	 * {@link #getSelectedConceptComponent()}, accepte un {@code IDiagramModelGroup}
	 * (objet visuel sans concept) — utilisé pour exposer Shape/Gravitic sur un Group.
	 */
	private IDiagramModelObject getSelectedDiagramObject() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelObject dmo) {
					return dmo;
				}
			}
		}
		return null;
	}

	/**
	 * Récupère le Grouping sélectionné dans le viewer
	 */
	private IDiagramModelArchimateObject getSelectedConceptObject() {
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				EditPart editPart = (EditPart) selected;
				Object model = editPart.getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) model;
					IArchimateElement element = diagramObject.getArchimateElement();
					if (element != null) {
						return diagramObject;
					}
				}

			}
		}
		return null;
	}

	/**
	 * Méthode utilitaire pour copier du texte dans le presse-papiers
	 */
	private void copyToClipboard(String text) {
		Display display = Display.getCurrent();
		if (display != null) {
			Clipboard clipboard = new Clipboard(display);
			try {
				TextTransfer textTransfer = TextTransfer.getInstance();
				clipboard.setContents(new Object[] { text }, new Transfer[] { textTransfer });
			} finally {
				clipboard.dispose();
			}
		}
	}

	/**
	 * Action générique pour exporter les éléments du Grouping avec différentes
	 * options
	 */
	private class ExportGroupingElementsAction extends Action {
		private final EditPartViewer viewer;
		private final boolean includeViewableRelations;
		private final boolean includeConnectedElements;
		private final boolean excludeDefaultProfile;
		private final String menuPath; // Chemin du menu pour le header

		public ExportGroupingElementsAction(EditPartViewer viewer, boolean includeViewableRelations,
				boolean includeConnectedElements, boolean excludeDefaultProfile) {
			this.viewer = viewer;
			this.includeViewableRelations = includeViewableRelations;
			this.includeConnectedElements = includeConnectedElements;
			this.excludeDefaultProfile = excludeDefaultProfile;

			// Construire le chemin du menu pour le header
			StringBuilder pathBuilder = new StringBuilder("Vince Extension > Grouping > ");
			pathBuilder.append(excludeDefaultProfile ? "-without 'Default' Profile" : "+with 'Default' Profile");
			pathBuilder.append(" > ");

			if (includeConnectedElements) {
				pathBuilder.append(
						"Export Viewable Element inside the Grouping Shape +but Viewable Connected on the Diagram");
			} else if (includeViewableRelations) {
				pathBuilder.append("Export Viewable Element inside the Grouping Shape +Viewable Relations");
			} else {
				pathBuilder.append("Export Viewable Element inside the Grouping Shape");
			}

			this.menuPath = pathBuilder.toString();
			setText(getActionText(includeViewableRelations, includeConnectedElements));
		}

		private String getActionText(boolean includeViewableRelations, boolean includeConnectedElements) {
			if (includeConnectedElements) {
				return "Export Viewable Element inside the Grouping Shape +but Viewable Connected on the Diagram";
			} else if (includeViewableRelations) {
				return "Export Viewable Element inside the Grouping Shape +Viewable Relations";
			} else {
				return "Export Viewable Element inside the Grouping Shape";
			}
		}

		@Override
		public void run() {
			IDiagramModelArchimateObject groupingObject = getSelectedConceptObject();
			if (groupingObject != null) {
				// Créer une collection des objets diagramme enfants
				Collection<IDiagramModelArchimateObject> diagramObjects = new ArrayList<>();
				for (IDiagramModelObject child : groupingObject.getChildren()) {
					if (child instanceof IDiagramModelArchimateObject) {
						diagramObjects.add((IDiagramModelArchimateObject) child);
					}
				}

				// Créer une instance de VexProfileGroupingHierarchy
				ArcProfileGroupingHierarchy hierarchy = new ArcProfileGroupingHierarchy(groupingObject,
						excludeDefaultProfile);
				hierarchy.buildHierarchies();

				// Générer la sortie en fonction des options
				String output;
				if (includeConnectedElements) {
					// Option: éléments connectés visibles sur le diagramme
					output = generateConnectedElementsOutput(diagramObjects, hierarchy, menuPath);
				} else if (includeViewableRelations) {
					// Option: éléments avec relations visibles
					output = generateWithRelationsOutput(diagramObjects, hierarchy, menuPath);
				} else {
					// Option: éléments de base
					output = hierarchy.getYamlLikeOutput(true, menuPath); // Ajouter le menuPath au header
				}

				// Afficher dans la console et copier dans le presse-papiers
				System.out.println(output);
				copyToClipboard(output);
			} else {
				String message = "=== " + menuPath + " ===\nAucun élément Grouping sélectionné.";
				LOGGER.info(message);
				copyToClipboard(message);
			}
		}

		private String generateWithRelationsOutput(Collection<IDiagramModelArchimateObject> diagramObjects,
				ArcProfileGroupingHierarchy hierarchy, String menuPath) {
			StringBuilder output = new StringBuilder();
			if (menuPath != null && !menuPath.isEmpty()) {
				output.append("=== ").append(menuPath).append(" ===\n");
			} else {
				output.append("=== Contenu Visuel du Grouping avec Relations ===\n");
			}

			output.append(hierarchy.getYamlLikeOutput(false));
			output.append(hierarchy.getInterProfileRelationsYamlOutput());
			return output.toString();
		}

		private String generateConnectedElementsOutput(Collection<IDiagramModelArchimateObject> diagramObjects,
				ArcProfileGroupingHierarchy hierarchy, String menuPath) {
			StringBuilder output = new StringBuilder();
			if (menuPath != null && !menuPath.isEmpty()) {
				output.append("=== ").append(menuPath).append(" ===\n");
			} else {
				output.append("=== Contenu Visuel du Grouping avec Connexions ===\n");
			}

			output.append(hierarchy.getYamlLikeOutput(true));
			output.append("\n=== Éléments Connectés Visibles sur le Diagramme ===\n");

			// Parcourir tous les éléments du grouping
			for (String profile : hierarchy.getProfiles()) {
				for (IDiagramModelArchimateObject diagramObject : hierarchy.getSortedDiagramObjects(profile)) {
					IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(diagramObject);
					output.append("Éléments connectés pour: ").append(element.getName()).append("\n");

					// Trouver les connexions visibles sur le diagramme
					for (IDiagramModelArchimateObject child : diagramObjects) {
						IArchimateElement childElement = ArcDiagramModelArchimateObjectUtils.getArchimateElement(child);

						// Vérifier les relations entre les éléments
						for (IArchimateRelationship rel : element.getSourceRelationships()) {
							if (rel.getTarget() == childElement) {
								output.append("  - Relation sortante vers: ").append(childElement.getName())
										.append("\n");
							}
						}

						for (IArchimateRelationship rel : element.getTargetRelationships()) {
							if (rel.getSource() == childElement) {
								output.append("  - Relation entrante depuis: ").append(childElement.getName())
										.append("\n");
							}
						}
					}
				}
			}

			return output.toString();
		}
	}

	// --- Actions pour "Recents Last 3 MENU Actions" ---
	private class RecentAction extends Action {
		private final int index;

		public RecentAction(String label, int index) {
			this.index = index;
			setText(label);
		}

		@Override
		public void run() {
			// Logique pour afficher l'action récente (à adapter selon votre historique)
			String message = "Action récente #" + (index + 1) + " exécutée.";
			LOGGER.info(message);
			copyToClipboard(message);
		}
	}

	// --- Actions pour les filtres ---
	private class FilterConceptAction extends Action {
		private final String filterType;
		private final String label;

		public FilterConceptAction(String filterType, String label) {
			this.filterType = filterType;
			this.label = label;
			setText(label);
		}

		@Override
		public void run() {
			IDiagramModelArchimateObject groupingObject = getSelectedConceptObject();
			if (groupingObject != null) {

				try {
					GroupingDiagramFilter filter = GroupingFilterFactory.createFilter(filterType);
					List<IDiagramModelObject> filtered = filter.filter(groupingObject);
					List<IDiagramModelArchimateObject> filtered_typed = filtered.stream()
							.filter(IDiagramModelArchimateObject.class::isInstance) // Filtre avec instanceof
							.map(IDiagramModelArchimateObject.class::cast) // Cast vers ChildType
							.collect(Collectors.toList());
					// Créer une instance de VexProfileGroupingHierarchy
					ArcProfileGroupingHierarchy hierarchy = new ArcProfileGroupingHierarchy(groupingObject, false);
					hierarchy.buildHierarchies();
					List<IDiagramModelArchimateObject> filtered_then_sorted = hierarchy
							.getSortedDiagramObjectsOfSublist(filtered_typed);

					String output = "=== Filtre: " + label + " ===\n";
					for (IDiagramModelObject element : filtered_then_sorted) {
						output += "- "
								+ ArcDiagramModelArchimateObjectUtils.to_info((IDiagramModelArchimateObject) element)
								+ "\n";
					}
					LOGGER.info(output);
					copyToClipboard(output);
				} catch (IllegalArgumentException e) {
					LOGGER.error("Erreur: " + e.getMessage());
				}
			}
		}
	}

	private class ShowRecentAction extends Action {
		private final String type;

		public ShowRecentAction(String type) {
			this.type = type;
			setText("Most 3 recent " + type + "...");
		}

		@Override
		public void run() {
			List<IArchimateConcept> recentElements = new ArrayList<>();
			switch (type) {
			case "changes":
				recentElements = GroupingHistory.getRecentChanges();
				break;
			case "additions":
				recentElements = GroupingHistory.getRecentAdditions();
				break;
			case "removals":
				recentElements = GroupingHistory.getRecentRemovals();
				break;
			}
			String output = "=== Historique des " + type + " ===\n";
			for (IArchimateConcept element : recentElements) {
				output += "- " + element.getName() + "\n";
			}
			System.out.println(output);
			copyToClipboard(output);
		}
	}
}