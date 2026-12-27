package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.aspects.base.taskable.ArcCompletionParser;
import org.architectonie.archi.proprio.ArcPropertiesEmitGraft;
import org.artec.archi.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.impl.AdapterImpl;
import org.eclipse.jface.viewers.CellEditor;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.EditingSupport;
import org.eclipse.jface.viewers.IStructuredContentProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.jface.viewers.Viewer;
import org.eclipse.jface.viewers.ViewerFilter;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.graphics.Color;
import org.architectonie.archi.views.console.ArcConsoleColorRegistry;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Menu;
import org.eclipse.swt.widgets.MenuItem;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.ViewPart;

import org.soe.tasking.Task;

import com.archimatetool.editor.diagram.IArchimateDiagramEditor;
import com.archimatetool.editor.model.commands.EObjectFeatureCommand;
import com.archimatetool.editor.ui.IArchiImages;
import com.archimatetool.editor.views.tree.ITreeModelView;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IAdapter;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;

/**
 * Vue « Properties - Artec » (FEAT_024) — ENTIÈREMENT AUTONOME : plus aucune filiation avec
 * la vue Properties standard d'Archi (plus de PropertySheet, plus d'onglets tabulés, plus
 * d'injection de section) => les deux vues ne peuvent plus interférer.
 *
 * Contenu : UNIQUEMENT la custom property de l'entité sélectionnée :
 * <ul>
 *   <li>en haut, la barre de filtre « ArcConsole » (filtre les lignes clé/valeur) ;</li>
 *   <li>un bouton <b>Emit</b> (copie la valeur de la propriété sélectionnée dans le presse-papiers) ;</li>
 *   <li>la table des propriétés (Name / Value) de l'entité courante ;</li>
 *   <li>une barre de statut.</li>
 * </ul>
 * Le modèle principal ne change que sur une sélection explicite d'une entité depuis Models,
 * Search - Artec ou un diagramme, selon les boutons d'écoute activés. Un adapter EMF sur cette
 * entité rafraîchit ensuite la table quelle que soit la source de la modification.
 */
public class ArcPropertiesView extends ViewPart implements IArtecViewPart, org.eclipse.jface.viewers.ISelectionProvider {

	public static final String ID = "org.architectonie.archi.views.ArcPropertiesView";
	private static final String PREFERENCES_NODE = "org.architectonie.archi.listener";

	private ArcConsolePalette consolePalette;
	private ArcConsoleFilterBar filterBar;
	/** Lot 4G.2 — barre de toggles d'aspect (filtre de vue). */
	private Button allAspectButton;
	private final java.util.Map<ArtecAspectDefinition, Button> aspectToggleButtons =
			new java.util.EnumMap<>(ArtecAspectDefinition.class);
	private TableViewer propsViewer;
	private Label status;
	private volatile IArchimateModelObject currentObject;
	private volatile String currentFilter = "";
	/** Lot 4G.2 — aspect sélectionné pour le filtrage de vue (null = "Tous"). */
	private volatile ArtecAspectDefinition currentAspectFilter = null;
	/** Lot « 3 états » — teinte bleutée des aspects éligibles non activés (créée lazy, disposée dans dispose). */
	private Color eligibleInactiveBg;
	private final java.util.Map<IWorkbenchPart, SourceRegistration> sourceRegistrations =
			new java.util.concurrent.ConcurrentHashMap<>();
	private final java.util.Map<SelectionSource, org.eclipse.jface.action.Action> selectionToggles =
			new java.util.EnumMap<>(SelectionSource.class);
	private IPartListener partListener;
	private boolean executingCommand;
	private final ModelAdapter modelAdapter = new ModelAdapter(this::scheduleModelRefresh);
	private final java.util.List<org.eclipse.jface.viewers.ISelectionChangedListener> selectionListeners =
			new java.util.concurrent.CopyOnWriteArrayList<>();

	@Override
	public void createPartControl(Composite parent) {
		setPartName(ArtecViewRegistry.tabLabel(ID));
		setTitleImage(null);
		consolePalette = new ArcConsolePalette(parent);
		parent.setLayout(new GridLayout(1, false));
		// FEAT_024 : cette vue publie l'entité courante comme sélection. Tant qu'une entité est
		// présente, cliquer dans cette vue ne vide pas la Properties standard.
		getSite().setSelectionProvider(this);

		Label header = new Label(parent, SWT.NONE);
		header.setText(ArtecViewRegistry.tabLabel(ID)
				+ " — custom properties de l'entité sélectionnée (#FEAT_024)");
		header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// Barre de filtre ArcConsole (Entrée = applique le filtre sur les lignes)
		filterBar = new ArcConsoleFilterBar(parent, consolePalette,
				(ArcConsoleFilterBar.FilterListener) f -> applyFilter(f),
				"Filtrer les propriétés : termes séparés par espaces (AND) — ↑/↓ = historique — Entrée = filtrer — #FEAT_024");
		filterBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// Ligne : panel d'aspects vertical à GAUCHE, table des propriétés au CENTRE, toolbox
		// VERTICALE à DROITE (fidèle à la Properties d'origine : petits icônes + toutes les
		// fonctions, SAUF la sélection de clé dans une liste déroulante dans la table — la
		// colonne Name reste en lecture seule).
		// Lot « layout aspects » (2026-12-22, demande utilisateur) : le filtre d'aspects n'est
		// plus une barre horizontale au-dessus de la table (layout inadapté avec 9 toggles),
		// mais une COLONNE verticale alignée à gauche de la table.
		Composite tableRow = new Composite(parent, SWT.NONE);
		tableRow.setLayout(new GridLayout(3, false));
		tableRow.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		// _____ Panel de filtre vertical à GAUCHE de la table _____
		// FILTRE DE VUE (ne modifie pas le modèle). Mono-sélection + "Tous". Les entrées actives
		// sur l'entité sont indiquées dans le status. Toggles ALIGNÉS : colonne unique de même
		// largeur (GridData FILL horizontal), texte aligné à gauche (SWT.LEFT).
		// Lot M1.1 (2026-12-23, points utilisateur 1+2) : la section « Spécialisations » est
		// placée AVANT « Aspects » — contrairement aux aspects (cumulables), une entité ne peut
		// porter qu'UNE SEULE spécialisation active (règle métier, cf.
		// ArtecAspectDefinition.activeSpecialisationOn) : elle est donc systématiquement en premier.
		Composite aspectPanel = new Composite(tableRow, SWT.NONE);
		aspectPanel.setLayout(new GridLayout(1, false));
		aspectPanel.setLayoutData(new GridData(SWT.FILL, SWT.FILL, false, true));

		allAspectButton = new Button(aspectPanel, SWT.TOGGLE | SWT.LEFT);
		allAspectButton.setText("Tous");
		allAspectButton.setToolTipText("Tous les aspects et spécialisations — aucun filtre\n"
				+ "Affiche toutes les properties, sans filtrage — "
				+ ArtecAspectDefinition.ASPECT_FILTER_FEATURE);
		allAspectButton.setSelection(true);
		allAspectButton.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		allAspectButton.addListener(SWT.Selection, e -> applyAspectFilter(null));

		// _____ Section « Spécialisations » EN PREMIER (lot M1.1) _____
		Label specialisationsHeader = new Label(aspectPanel, SWT.NONE);
		specialisationsHeader.setText("Spécialisations");
		specialisationsHeader.setToolTipText("Filtre par spécialisation (type d'entité à profil principal) — "
				+ "une seule spécialisation active par entité\n"
				+ ArtecAspectDefinition.ASPECT_FILTER_FEATURE);
		specialisationsHeader.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		for (ArtecAspectDefinition aspect : ArtecAspectDefinition.values()) {
			if (aspect.category() != ArtecAspectDefinition.AspectCategory.SPECIALISATION) {
				continue;
			}
			Button b = new Button(aspectPanel, SWT.TOGGLE | SWT.LEFT);
			b.setText(aspect.toggleLabel());
			b.setToolTipText(aspect.tooltipText());
			b.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			b.addListener(SWT.Selection, ev -> applyAspectFilter(aspect));
			b.addListener(SWT.MenuDetect, ev -> showAspectPropsPopup(b, aspect, ev));
			aspectToggleButtons.put(aspect, b);
		}

		Label aspectsSeparator = new Label(aspectPanel, SWT.SEPARATOR | SWT.HORIZONTAL);
		aspectsSeparator.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// _____ Section « Aspects » EN SECOND (lot M1.1) _____
		Label aspectHeader = new Label(aspectPanel, SWT.NONE);
		aspectHeader.setText("Aspects");
		aspectHeader.setToolTipText("Filtre par aspect (cumulables sur une même entité) — "
				+ ArtecAspectDefinition.ASPECT_FILTER_FEATURE);
		aspectHeader.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		for (ArtecAspectDefinition aspect : ArtecAspectDefinition.values()) {
			if (aspect.category() != ArtecAspectDefinition.AspectCategory.ASPECT) {
				continue;
			}
			Button b = new Button(aspectPanel, SWT.TOGGLE | SWT.LEFT);
			b.setText(aspect.toggleLabel());
			b.setToolTipText(aspect.tooltipText());
			b.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
			b.addListener(SWT.Selection, ev -> applyAspectFilter(aspect));
			b.addListener(SWT.MenuDetect, ev -> showAspectPropsPopup(b, aspect, ev));
			aspectToggleButtons.put(aspect, b);
		}

		// Table des propriétés (Name / Value)
		propsViewer = new TableViewer(tableRow, SWT.BORDER | SWT.FULL_SELECTION | SWT.SINGLE | SWT.V_SCROLL);
		Table table = propsViewer.getTable();
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		// Garantie de coloration : SetData est émis à CHAQUE (re)création/rebinding d'un
		// TableItem (tri par en-tête, refresh du filtre, setInput, ...) => les couleurs par
		// cellule sont toujours réappliquées, où que le refresh parte de.
		table.addListener(SWT.SetData, e -> {
			if (e.item instanceof TableItem item && item.getData() instanceof IProperty p) {
				applyCellColor(item, 0, p.getKey());
				applyCellColor(item, 1, p.getValue());
			}
		});

		// Toolbox verticale à droite de la table
		ToolBar toolBar = new ToolBar(tableRow, SWT.FLAT | SWT.VERTICAL);
		toolBar.setLayoutData(new GridData(SWT.FILL, SWT.TOP, false, false));

		ToolItem emit = new ToolItem(toolBar, SWT.PUSH);
		emit.setImage(org.architectonie.archi.listener.ui.MyIArchiImages.ImageFactory
				.getImage(org.architectonie.archi.listener.ui.MyIArchiImages.ARROW_FORWARD)); // icône d'origine du Emit
		emit.setToolTipText(ArcPropertiesEmitGraft.EMIT_TOOLTIP);
		emit.addListener(SWT.Selection, e -> ArcPropertiesEmitGraft.emitSelection(parent));

		new ToolItem(toolBar, SWT.SEPARATOR);

		ToolItem add = new ToolItem(toolBar, SWT.PUSH);
		add.setImage(IArchiImages.ImageFactory.getImage(IArchiImages.ICON_PLUS));
		add.setToolTipText("New Property");
		add.addListener(SWT.Selection, e -> addProperty());

		ToolItem addMultiple = new ToolItem(toolBar, SWT.PUSH);
		addMultiple.setImage(IArchiImages.ImageFactory.getImage(IArchiImages.ICON_MUTIPLE));
		addMultiple.setToolTipText("New Multiple Properties");
		addMultiple.addListener(SWT.Selection, e -> addMultipleProperties());

		ToolItem remove = new ToolItem(toolBar, SWT.PUSH);
		remove.setImage(IArchiImages.ImageFactory.getImage(IArchiImages.ICON_SMALL_X));
		remove.setToolTipText("Remove Property(s)");
		remove.addListener(SWT.Selection, e -> removeSelectedProperties());

		new ToolItem(toolBar, SWT.SEPARATOR);

		ToolItem manageKeys = new ToolItem(toolBar, SWT.PUSH);
		manageKeys.setImage(IArchiImages.ImageFactory.getImage(IArchiImages.ICON_COG));
		manageKeys.setToolTipText("Manage Property Keys");
		manageKeys.addListener(SWT.Selection, e -> managePropertyKeys());
		addColumn("Name", 320);
		addColumn("Value", 480);
		// Highlighting de TOUTES les cellules affichées : coloration par cellule
		// (TableItem.setForeground/setFont par colonne) avec le même moteur de calcul de plages
		// que la barre de filtre et l'éditeur — pas d'owner draw texte, donc pas de chevauchement.
		org.eclipse.swt.graphics.FontData fd = table.getFont().getFontData()[0];
		fd.setStyle(SWT.BOLD);
		boldFont = new org.eclipse.swt.graphics.Font(table.getDisplay(), fd);
		// comparateur de tri sur Name / Value
		propsViewer.setComparator(new org.eclipse.jface.viewers.ViewerComparator() {
			@Override
			public int compare(Viewer viewer, Object a, Object b) {
				if (a instanceof IProperty pa && b instanceof IProperty pb) {
					String va = sortColumnIndex == 0 ? (pa.getKey() == null ? "" : pa.getKey())
							: (pa.getValue() == null ? "" : pa.getValue());
					String vb = sortColumnIndex == 0 ? (pb.getKey() == null ? "" : pb.getKey())
							: (pb.getValue() == null ? "" : pb.getValue());
					return va.compareToIgnoreCase(vb) * sortDirection;
				}
				return 0;
			}
		});
		// Clic dans la ZONE VIDE de la table (hors lignes) : crée une nouvelle property et
		// passe en édition sur la colonne Name, puis enchaîne sur Value à la validation.
		table.addListener(SWT.MouseDoubleClick, e -> {
			if (table.getItem(new org.eclipse.swt.graphics.Point(e.x, e.y)) == null
					&& currentObject instanceof IProperties) {
				ArcPluginLogger.logToView("#FEAT_024 double-clic zone vide de la table -> nouvelle property (édition Name)");
				addPropertyFromEmptyArea();
			}
		});
		propsViewer.setContentProvider((IStructuredContentProvider) input ->
				input instanceof List<?> list ? list.toArray() : new Object[0]);
		// Édition de cellule : activation par défaut du TableViewer (double-clic) — les deux
		// colonnes ont un EditingSupport (Name -> PropertyKeyCellEditor StyledText, donc
		// aucun switch à la roulette souris ; Value -> TextCellEditor).
		// filtre des lignes selon le texte saisi (même moteur AND que partout ailleurs)
		propsViewer.addFilter(new ViewerFilter() {
			@Override
			public boolean select(Viewer viewer, Object parentElement, Object element) {
				if (!(element instanceof IProperty p)) {
					return true;
				}
				// Lot 4G.2 : filtre par aspect (vue) AVANT le filtre texte. Lot M1 : filtre scopé
				// par le concept courant — une spécialisation scopée par profil (ex. Journey) ne
				// laisse passer ses properties que sur les entités portant son profil.
				if (!matchesAspectFilter(p.getKey(), currentAspectFilter,
						currentObject instanceof IArchimateConcept c ? c : null)) {
					return false;
				}
				String f = currentFilter.trim();
				if (f.isEmpty()) {
					return true;
				}
				String line = (p.getKey() == null ? "" : p.getKey()) + " " + (p.getValue() == null ? "" : p.getValue());
				return ArcConsoleFilter.matchesExpression(line, f);
			}
		});

		status = new Label(parent, SWT.WRAP);
		status.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		status.setText("Sélectionner une entité dans Models, un diagramme ou Search - Artec.");

		// Les listeners sont branchés sur les ISelectionProvider des sources, jamais sur le
		// SelectionService global : une ré-émission au focus ne change donc pas le modèle.
		partListener = new IPartListener() {
			@Override public void partActivated(org.eclipse.ui.IWorkbenchPart ref) {
				if (ref == ArcPropertiesView.this) {
					if (currentObject != null) {
						fireSelectionChanged();
					}
				} else {
					attachSource(ref);
				}
			}
			@Override public void partBroughtToTop(org.eclipse.ui.IWorkbenchPart ref) {
				attachSource(ref);
			}
			@Override public void partClosed(org.eclipse.ui.IWorkbenchPart ref) {
				detachSource(ref);
			}
			@Override public void partDeactivated(org.eclipse.ui.IWorkbenchPart ref) { }
			@Override public void partOpened(org.eclipse.ui.IWorkbenchPart ref) {
				attachSource(ref);
			}
		};
		getSite().getPage().addPartListener(partListener);
		installSelectionListeningToggles();
		attachOpenSources();
	}

	private IEclipsePreferences preferences() {
		return InstanceScope.INSTANCE.getNode(PREFERENCES_NODE);
	}

	private boolean isListening(SelectionSource source) {
		return preferences().getBoolean(source.preferenceKey(), true);
	}

	private void setListening(SelectionSource source, boolean listening) {
		IEclipsePreferences preferences = preferences();
		preferences.putBoolean(source.preferenceKey(), listening);
		try {
			preferences.flush();
		} catch (org.osgi.service.prefs.BackingStoreException e) {
			ArcPluginLogger.logToView("#FEAT_024 préférence d'écoute non persistée : " + e.getMessage());
		}
		ArcPluginLogger.logToView("#FEAT_024 écoute " + source.label + " -> "
				+ (listening ? "activée" : "désactivée"));
		if (listening) {
			attachOpenSources();
		} else {
			detachSources(source);
		}
		updateSelectionToggleVisual(source);
	}

	/** Boutons de connexion/déconnexion dynamiques des trois sources de sélection. */
	private void installSelectionListeningToggles() {
		org.eclipse.jface.action.IToolBarManager toolbar =
				getViewSite().getActionBars().getToolBarManager();
		for (SelectionSource source : SelectionSource.values()) {
			org.eclipse.jface.action.Action toggle = new org.eclipse.jface.action.Action(
					"", org.eclipse.jface.action.IAction.AS_CHECK_BOX) {
				@Override
				public void run() {
					setListening(source, isChecked());
				}
			};
			selectionToggles.put(source, toggle);
			toolbar.add(toggle);
			updateSelectionToggleVisual(source);
		}
		toolbar.update(true);
	}

	private void updateSelectionToggleVisual(SelectionSource source) {
		org.eclipse.jface.action.Action toggle = selectionToggles.get(source);
		if (toggle == null) {
			return;
		}
		boolean active = isListening(source);
		toggle.setChecked(active);
		toggle.setText(selectionToggleLabel(source, active));
		toggle.setToolTipText(selectionToggleTooltip(source, active));
		getViewSite().getActionBars().getToolBarManager().update(true);
	}

	static String selectionToggleLabel(SelectionSource source, boolean active) {
		return (active ? "✓ ↔ " : "✗ ↔ ") + source.label;
	}

	static String selectionToggleTooltip(SelectionSource source, boolean active) {
		return "Synchronisation " + (active ? "ACTIVE" : "INACTIVE") + " depuis " + source.label
				+ " — cliquer pour " + (active ? "désactiver" : "activer")
				+ " (préférence persistante)";
	}

	@SuppressWarnings("restriction")
	static IWorkbenchPart unwrapPart(IWorkbenchPart part) {
		if (part instanceof org.eclipse.ui.internal.e4.compatibility.CompatibilityPart cp
				&& cp.getPart() != null) {
			return cp.getPart();
		}
		return part;
	}

	static SelectionSource selectionSource(IWorkbenchPart part) {
		IWorkbenchPart real = unwrapPart(part);
		if (real instanceof SearchArtecView) {
			return SelectionSource.SEARCH;
		}
		if (real instanceof ITreeModelView) {
			return SelectionSource.MODELS;
		}
		if (real instanceof IArchimateDiagramEditor) {
			return SelectionSource.DIAGRAMS;
		}
		return null;
	}

	private void attachOpenSources() {
		org.eclipse.ui.IWorkbenchPage page = getSite().getPage();
		for (org.eclipse.ui.IViewReference reference : page.getViewReferences()) {
			attachSource(reference.getPart(false));
		}
		for (org.eclipse.ui.IEditorReference reference : page.getEditorReferences()) {
			attachSource(reference.getEditor(false));
		}
	}

	private void attachSource(IWorkbenchPart part) {
		IWorkbenchPart real = unwrapPart(part);
		SelectionSource source = selectionSource(real);
		if (source == null || !isListening(source) || sourceRegistrations.containsKey(real)
				|| real.getSite() == null) {
			return;
		}
		org.eclipse.jface.viewers.ISelectionProvider provider = real.getSite().getSelectionProvider();
		if (provider == null) {
			return;
		}
		org.eclipse.jface.viewers.ISelectionChangedListener listener =
				event -> showObjectFromSource(real, source, event.getSelection());
		provider.addSelectionChangedListener(listener);
		sourceRegistrations.put(real, new SourceRegistration(source, provider, listener));
	}

	private void showObjectFromSource(IWorkbenchPart sourcePart, SelectionSource source,
			org.eclipse.jface.viewers.ISelection selection) {
		if (!isListening(source) || !sourceRegistrations.containsKey(sourcePart)) {
			return;
		}
		IArchimateModelObject obj = explicitModelSelection(source, true, selection);
		if (obj == null) {
			return;
		}
		Display display = Display.getDefault();
		if (display == null || display.isDisposed()) {
			return;
		}
		if (Display.getCurrent() == display) {
			if (isListening(source) && sourceRegistrations.containsKey(sourcePart)) {
				showObject(obj);
			}
		} else {
			display.asyncExec(() -> {
				if (isListening(source) && sourceRegistrations.containsKey(sourcePart)) {
					showObject(obj);
				}
			});
		}
	}

	private void detachSource(IWorkbenchPart part) {
		IWorkbenchPart real = unwrapPart(part);
		if (real == null) {
			return;
		}
		SourceRegistration registration = sourceRegistrations.remove(real);
		if (registration != null) {
			registration.provider.removeSelectionChangedListener(registration.listener);
		}
	}

	private void detachSources(SelectionSource source) {
		for (java.util.Map.Entry<IWorkbenchPart, SourceRegistration> entry
				: sourceRegistrations.entrySet()) {
			SourceRegistration registration = entry.getValue();
			if (registration.source == source
					&& sourceRegistrations.remove(entry.getKey(), registration)) {
				registration.provider.removeSelectionChangedListener(registration.listener);
			}
		}
	}

	private void detachAllSources() {
		for (SourceRegistration registration : sourceRegistrations.values()) {
			registration.provider.removeSelectionChangedListener(registration.listener);
		}
		sourceRegistrations.clear();
	}

	private static final class SourceRegistration {
		private final SelectionSource source;
		private final org.eclipse.jface.viewers.ISelectionProvider provider;
		private final org.eclipse.jface.viewers.ISelectionChangedListener listener;

		private SourceRegistration(SelectionSource source,
				org.eclipse.jface.viewers.ISelectionProvider provider,
				org.eclipse.jface.viewers.ISelectionChangedListener listener) {
			this.source = source;
			this.provider = provider;
			this.listener = listener;
		}
	}

	enum SelectionSource {
		MODELS("Models"),
		SEARCH("Search"),
		DIAGRAMS("Diagrammes");

		private final String label;

		SelectionSource(String label) {
			this.label = label;
		}

		private String preferenceKey() {
			return "propertiesArtec.listen." + name();
		}
	}

	private int sortColumnIndex = 0; // 0 = Name, 1 = Value
	private int sortDirection = 1;     // 1 = croissant, -1 = décroissant

	private void addColumn(String text, int width) {
		TableViewerColumn col = new TableViewerColumn(propsViewer, SWT.NONE);
		col.getColumn().setText(text);
		col.getColumn().setWidth(width);
		// clic sur l'en-tête = tri de la colonne (croissant puis décroissant)
		final int index = "Name".equals(text) ? 0 : 1;
		col.getColumn().addListener(SWT.Selection, e -> {
			if (sortColumnIndex == index) {
				sortDirection = -sortDirection;
			} else {
				sortColumnIndex = index;
				sortDirection = 1;
			}
			propsViewer.refresh();
			applyCellColors(); // le refresh recrée les TableItem : on recolore après tri
		});
		col.setLabelProvider(new ColumnLabelProvider() {
			@Override
			public String getText(Object element) {
				if (element instanceof IProperty p) {
					return "Name".equals(text) ? (p.getKey() == null ? "" : p.getKey())
							: (p.getValue() == null ? "" : p.getValue());
				}
				return "";
			}
		});
		// Name (clé) ET Value : éditables toutes les deux via SyntaxHighlightCellEditor (StyledText
		// + même highlight syntaxique que la barre de filtre ; aucun switch à la roulette).
		if ("Value".equals(text) || "Name".equals(text)) {
			col.setEditingSupport(new EditingSupport(propsViewer) {
				@Override
				protected CellEditor getCellEditor(Object element) {
					// Éditeur StyledText à highlight syntaxique pour LES DEUX colonnes (Name et Value).
					// Construit AVEC le parent : le constructeur CellEditor(parent) appelle createControl.
					return new SyntaxHighlightCellEditor((Composite) propsViewer.getControl());
				}

				@Override
				protected boolean canEdit(Object element) {
					boolean ok = element instanceof IProperty && currentObject != null;
					ArcPluginLogger.logToView("#FEAT_024 canEdit(" + text + ") element="
							+ (element == null ? "null" : element.getClass().getSimpleName())
							+ " currentObject=" + (currentObject == null ? "null" : currentObject.getName())
							+ " -> " + ok);
					return ok;
				}

				@Override
				protected Object getValue(Object element) {
					IProperty p = (IProperty) element;
					return "Name".equals(text) ? (p.getKey() == null ? "" : p.getKey())
							: (p.getValue() == null ? "" : p.getValue());
				}

				@Override
				protected void setValue(Object element, Object value) {
					IProperty p = (IProperty) element;
					ArcPluginLogger.logToView("#FEAT_024 setValue(" + text + ") " + p.getKey() + " <- '" + value + "'");
					if ("Name".equals(text)) {
						executeCommand(new EObjectFeatureCommand("Set Property Key", p,
								IArchimatePackage.Literals.PROPERTY__KEY, value));
						// enchaînement : après validation du Name (création par clic zone vide),
						// on passe automatiquement en édition sur la colonne Value
						if (editValueAfterKey) {
							editValueAfterKey = false;
							org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
								if (!propsViewer.getControl().isDisposed()) {
									propsViewer.editElement(p, 1);
								}
							});
						}
					} else {
						// Lot 4F-A2 : saisie flexible @task.Completion — persister la forme canonique "X%".
						Object toPersist = canonicalCompletionValue(p.getKey(),
								value == null ? null : value.toString());
						executeCommand(new EObjectFeatureCommand("Set Property Value", p,
								IArchimatePackage.Literals.PROPERTY__VALUE, toPersist));
					}
				}
			});
		}
	}

	/**
	 * Éditeur de cellule à highlight syntaxique, utilisé pour LES DEUX colonnes (Name et Value) :
	 * un StyledText (PAS de ComboBox => aucun switch à la roulette souris), avec le MÊME
	 * highlighting que la barre de filtre ArcConsole (@property : orange clair non gras en
	 * construction, jaune gras si la clé est connue du modèle ; opérateurs, ${var}, parenthèses).
	 *
	 * IMPORTANT : construit AVEC le Composite parent — le constructeur CellEditor(parent)
	 * appelle createControl(parent) lui-même ; sans parent, getControl() reste null et
	 * JFace n'active jamais l'éditeur (c'est pour ça que Name n'était pas éditable).
	 */
	private class SyntaxHighlightCellEditor extends CellEditor {
		private org.eclipse.swt.custom.StyledText st;
		private String value = ""; // valeur courante, conservée même si createControl n'a pas encore tourné

		SyntaxHighlightCellEditor(Composite parent) {
			super(parent); // appelle createControl(parent)
		}

		@Override
		protected org.eclipse.swt.widgets.Control createControl(Composite parent) {
			st = new org.eclipse.swt.custom.StyledText(parent, SWT.SINGLE | SWT.BORDER);
			// NB : createControl est appelé par le constructeur super(parent) AVANT l'initialiseur
			// du champ value (qui est encore null ici) — d'où le garde null.
			st.setText(value == null ? "" : value); // restaure la valeur courante
			// même moteur de highlight que la barre de filtre (ArcConsoleFilterBar.applySyntaxHighlight)
			st.addModifyListener(e -> {
				value = st.getText();
				ArcConsoleFilterBar.applySyntaxHighlight(st, consolePalette, ArcPropertiesView.this::isKnownKey, null);
			});
			// Entrée = valide, Échap = annule (comme TextCellEditor)
			st.addKeyListener(new org.eclipse.swt.events.KeyAdapter() {
				@Override
				public void keyPressed(org.eclipse.swt.events.KeyEvent e) {
					if (e.keyCode == SWT.CR || e.keyCode == SWT.KEYPAD_CR) {
						fireApplyEditorValue();
					} else if (e.keyCode == SWT.ESC) {
						fireCancelEditor();
					}
				}
			});
			st.addTraverseListener(e -> {
				if (e.detail == SWT.TRAVERSE_ESCAPE) {
					fireCancelEditor();
					e.doit = false;
				} else if (e.detail == SWT.TRAVERSE_RETURN) {
					fireApplyEditorValue();
					e.doit = false;
				}
			});
			return st;
		}

		@Override
		protected Object doGetValue() {
			return st == null ? value : st.getText();
		}

		@Override
		protected void doSetValue(Object value) {
			this.value = value == null ? "" : value.toString();
			if (st != null) {
				st.setText(this.value);
			}
		}

		@Override
		protected void doSetFocus() {
			if (st != null) {
				st.setFocus();
				st.selectAll();
			}
		}
	}

	/** @return true si la clé est connue du modèle courant (même source que le dialog Manage Keys). */
	private boolean isKnownKey(String key) {
		return currentObject != null && currentObject.getArchimateModel() != null
				&& uniquePropertyKeys(currentObject.getArchimateModel()).contains(key);
	}

	/** Exécute une commande GEF sur le CommandStack de l'objet courant, puis rafraîchit la table. */
	private void executeCommand(org.eclipse.gef.commands.Command command) {
		executingCommand = true;
		try {
			if (currentObject instanceof IAdapter adapter) {
				org.eclipse.gef.commands.CommandStack cs =
						(org.eclipse.gef.commands.CommandStack) adapter.getAdapter(org.eclipse.gef.commands.CommandStack.class);
				if (cs != null) {
					cs.execute(command);
				}
			}
		} finally {
			executingCommand = false;
		}
		if (currentObject != null) {
			refreshFromModel(); // un seul refresh local, après la commande et non pendant son exécution
		}
	}

	/** Action « New Property » (toolbar +) : ajoute une propriété (clé vide) après la sélection, édite la valeur. */
	private void addProperty() {
		if (!(currentObject instanceof IProperties props)) {
			return;
		}
		IProperty newProperty = IArchimateFactory.eINSTANCE.createProperty();
		int index = -1;
		Object sel = propsViewer.getStructuredSelection().getFirstElement();
		if (sel instanceof IProperty p) {
			index = props.getProperties().indexOf(p) + 1;
		}
		executeCommand(new NewPropertyCommand(props.getProperties(), newProperty, index));
		propsViewer.editElement(newProperty, 1); // édite la colonne Value directement
	}

	/** Clic zone vide : nouvelle property en fin de liste, édition d'abord sur Name, puis Value. */
	private boolean editValueAfterKey = false; // enchaînement Name -> Value après validation

	private void addPropertyFromEmptyArea() {
		if (!(currentObject instanceof IProperties props)) {
			return;
		}
		IProperty newProperty = IArchimateFactory.eINSTANCE.createProperty();
		executeCommand(new NewPropertyCommand(props.getProperties(), newProperty, -1));
		editValueAfterKey = true;
		propsViewer.editElement(newProperty, 0); // édite d'abord la colonne Name (clé)
	}

	/** Action « New Multiple Properties » : dialog des clés connues du modèle, ajoute les manquantes. */
	private void addMultipleProperties() {
		if (!(currentObject instanceof IProperties props) || currentObject.getArchimateModel() == null) {
			return;
		}
		java.util.List<String> keys = uniquePropertyKeys(currentObject.getArchimateModel());
		com.archimatetool.editor.ui.dialog.UserPropertiesKeySelectionDialog dialog =
				new com.archimatetool.editor.ui.dialog.UserPropertiesKeySelectionDialog(getSite().getShell(), keys, null);
		if (dialog.open() == org.eclipse.jface.window.Window.CANCEL) {
			return;
		}
		java.util.List<String> newKeys = dialog.getSelectedKeys();
		if (newKeys == null || newKeys.isEmpty()) {
			return;
		}
		org.eclipse.gef.commands.CompoundCommand cmd = new org.eclipse.gef.commands.CompoundCommand();
		for (String key : newKeys) {
			boolean present = false;
			for (IProperty p : props.getProperties()) {
				if (key.equals(p.getKey())) {
					present = true;
					break;
				}
			}
			if (!present) {
				cmd.add(new NewPropertyCommand(props.getProperties(),
						IArchimateFactory.eINSTANCE.createProperty(key, ""), -1));
			}
		}
		executeCommand(cmd.unwrap());
	}

	/** Action « Manage Property Keys » : dialog standard de gestion des clés (UserPropertiesManagerDialog). */
	private void managePropertyKeys() {
		if (currentObject == null || currentObject.getArchimateModel() == null) {
			return;
		}
		new com.archimatetool.editor.propertysections.UserPropertiesManagerDialog(
				getSite().getShell(), currentObject.getArchimateModel()).open();
	}

	/** @return les clés de properties uniques présentes dans le modèle (source du dialog multi-ajout). */
	private static java.util.List<String> uniquePropertyKeys(com.archimatetool.model.IArchimateModel model) {
		java.util.Set<String> keys = new java.util.TreeSet<>(String.CASE_INSENSITIVE_ORDER);
		for (java.util.Iterator<org.eclipse.emf.ecore.EObject> it = model.eAllContents(); it.hasNext();) {
			if (it.next() instanceof IProperties props) {
				for (IProperty p : props.getProperties()) {
					if (p.getKey() != null) {
						keys.add(p.getKey());
					}
				}
			}
		}
		return new ArrayList<>(keys);
	}

	/** Action « Remove » : supprime les propriétés sélectionnées. */
	private void removeSelectedProperties() {
		if (!(currentObject instanceof IProperties props)) {
			return;
		}
		Object[] sel = propsViewer.getStructuredSelection().toArray();
		if (sel.length == 0) {
			return;
		}
		org.eclipse.gef.commands.CompoundCommand cmd = new org.eclipse.gef.commands.CompoundCommand();
		for (Object o : sel) {
			if (o instanceof IProperty p) {
				cmd.add(new RemovePropertyCommand(props.getProperties(), p));
			}
		}
		executeCommand(cmd.unwrap());
	}

	/** Commande GEF d'ajout d'une propriété (même pattern que UserPropertiesSection). */
	private static class NewPropertyCommand extends org.eclipse.gef.commands.Command {
		private final org.eclipse.emf.common.util.EList<IProperty> properties;
		private final IProperty property;
		private final int index;

		NewPropertyCommand(org.eclipse.emf.common.util.EList<IProperty> properties, IProperty property, int index) {
			this.properties = properties;
			this.property = property;
			this.index = index;
			setLabel("New Property");
		}

		@Override
		public void execute() {
			if (index < 0 || index > properties.size()) {
				properties.add(property);
			} else {
				properties.add(index, property);
			}
		}

		@Override
		public void undo() {
			properties.remove(property);
		}
	}

	/** Commande GEF de suppression d'une propriété (même pattern que UserPropertiesSection). */
	private static class RemovePropertyCommand extends org.eclipse.gef.commands.Command {
		private final org.eclipse.emf.common.util.EList<IProperty> properties;
		private final IProperty property;
		private int index = -1;

		RemovePropertyCommand(org.eclipse.emf.common.util.EList<IProperty> properties, IProperty property) {
			this.properties = properties;
			this.property = property;
			setLabel("Remove Property");
		}

		@Override
		public void execute() {
			index = properties.indexOf(property);
			if (index != -1) {
				properties.remove(property);
			}
		}

		@Override
		public void undo() {
			if (index != -1) {
				properties.add(index, property);
			}
		}
	}

	private org.eclipse.swt.graphics.Font boldFont; // police grasse pour le highlighting des cellules

	/**
	 * Popup-menu contextuel (clic droit / MenuDetect) sur un bouton de filtrage
	 * d'aspect : actions sur les <b>properties à valeur par défaut</b> de l'aspect
	 * (Clean / Complete), via {@link ArcGenericArchifieds} sur le concept courant.
	 * Les actions sont <b>grisées</b> si l'aspect n'a pas de properties à défaut sur
	 * le concept courant (ex. obs, cmd… n'ont pas de Control déclarant des défauts).
	 *
	 * <p>Le popup est recréé à chaque ouverture (état enabled recalculé) et disposé
	 * à sa fermeture (asyncExec pour ne pas le disposer pendant le dispatch).</p>
	 */
	private void showAspectPropsPopup(Button button, ArtecAspectDefinition aspect,
			org.eclipse.swt.widgets.Event event) {
		IArchimateConcept concept = currentConcept();
		IArchimateElement element = (concept instanceof IArchimateElement el) ? el : null;
		String prefix = aspect.getAspectKey();
		boolean hasDefaults = element != null
				&& ArcGenericArchifieds.hasDefaultValuedProperties(element, prefix);

		Menu popup = new Menu(button.getShell(), SWT.POP_UP);
		MenuItem cleanItem = new MenuItem(popup, SWT.PUSH);
		cleanItem.setText(ArcGenericArchifieds.CLEAN_DEFAULT_VALUED_ACTION + " — " + aspect.toggleLabel());
		cleanItem.setEnabled(hasDefaults);
		cleanItem.addListener(SWT.Selection, e -> {
			if (element != null) {
				int removed = ArcGenericArchifieds.cleanDefaultValuedProperties(element, prefix);
				System.out.println("[Properties-Artec] clean " + prefix + " : " + removed + " propriété(s)");
				refreshFromModel();
			}
		});
		MenuItem completeItem = new MenuItem(popup, SWT.PUSH);
		completeItem.setText(ArcGenericArchifieds.COMPLETE_DEFAULT_VALUED_ACTION + " — " + aspect.toggleLabel());
		completeItem.setEnabled(hasDefaults);
		completeItem.addListener(SWT.Selection, e -> {
			if (element != null) {
				int added = ArcGenericArchifieds.completeWithDefaultProperties(element, prefix);
				System.out.println("[Properties-Artec] complete " + prefix + " : " + added + " propriété(s)");
				refreshFromModel();
			}
		});
		// Positionner le popup au curseur (x/y de l'événement MenuDetect = coordonnées écran)
		popup.setLocation(event.x, event.y);
		popup.setVisible(true);
		// Disposer le menu jetable à sa fermeture (différé pour sortir du dispatch)
		popup.addListener(SWT.Hide, e -> button.getDisplay().asyncExec(() -> {
			if (!popup.isDisposed()) {
				popup.dispose();
			}
		}));
	}

	/**
	 * Lot M2 — @return le concept Archi sous-jacent à l'objet courant (pour le scoping par
	 * profil de {@link ArtecAspectDefinition#ownerOf}) : le concept du DMO si l'objet courant
	 * est un composant diagramme, l'élément lui-même s'il est un concept, null sinon.
	 * ({@code IArchimateModelObject} n'est PAS un {@code IArchimateConcept} dans cette version
	 * d'Archi — d'où cette résolution explicite.)
	 */
	private com.archimatetool.model.IArchimateConcept currentConcept() {
		if (currentObject instanceof com.archimatetool.model.IDiagramModelArchimateComponent dmac) {
			return dmac.getArchimateConcept();
		}
		if (currentObject instanceof com.archimatetool.model.IArchimateConcept c) {
			return c;
		}
		return null;
	}

	/**
	 * Coloration par cellule (TableItem.setForeground/setFont par colonne) :
	 * <ul>
	 *   <li><b>colonne Name (lot M2)</b> : colorée par <b>propriétaire</b> via
	 *       {@link ArtecAspectDefinition#ownerOf} — violet gras = spécialisation (type
	 *       d'entité), jaune = aspect, gris = hors registre (arbitrage utilisateur
	 *       2026-12-23 : distinguer les properties reconnues d'un aspect ou d'une entité
	 *       métier) ;</li>
	 *   <li><b>colonne Value</b> : reprend la couleur/gras de la plage syntaxique dominante
	 *       calculée par le même moteur que la barre de filtre et l'éditeur de cellule
	 *       (@property, ${var}, opérateurs, parenthèses…), plus le vert de confirmation
	 *       des pourcentages {@code @task.Completion} (lot 4F).</li>
	 * </ul>
	 * Pas d'owner draw texte => aucun chevauchement d'affichage.
	 */
	/**
	 * Lot 4G.2 — Mono-sélection du filtre d'aspect : que devient le filtre quand on clique
	 * un aspect ? Re-cliquer l'aspect actif ramène à "Tous" (null). Statique et pure.
	 */
	static ArtecAspectDefinition nextAspectFilter(ArtecAspectDefinition current,
			ArtecAspectDefinition clicked) {
		if (clicked == null) {
			return null; // "Tous"
		}
		return (current == clicked) ? null : clicked;
	}

	/**
	 * Lot 4G.2 — La property passe-t-elle le filtre d'aspect ? (null = "Tous" → true).
	 * Statique et pure : cœur du filtrage, testable headless. Délègue à la variante scopée
	 * par concept (lot M1) avec un concept null.
	 */
	static boolean matchesAspectFilter(String propertyKey, ArtecAspectDefinition aspect) {
		return matchesAspectFilter(propertyKey, aspect, null);
	}

	/**
	 * Lot M1 — variante <b>scopée par le concept</b> : une spécialisation
	 * {@link ArtecAspectDefinition#isProfileScoped()} (ex. Journey) ne laisse passer ses
	 * properties que sur les entités portant son profil (ex. {@code @task.*} sur
	 * {@code arc.ArcJourney} uniquement). Statique et pure : testable headless.
	 */
	static boolean matchesAspectFilter(String propertyKey, ArtecAspectDefinition aspect,
			IArchimateConcept concept) {
		if (aspect == null) {
			return true;
		}
		if (aspect.ownsPropertyOn(concept, propertyKey)) {
			return true;
		}
		// Lot U1 (arbitrage « C1 dynamique ») — une clé référée EN VALEUR (mécanisme « @uri » :
		// « @obs.uri » = « @uri ») est présentée dans tous les aspects qui l'exploitent :
		// la property passe le filtre de l'aspect si une property de cet aspect la référence
		// en valeur sur le concept courant.
		return ArtecAspectDefinition.aspectsExploitingInValue(concept, propertyKey).contains(aspect);
	}

	private void applyCellColors() {
		Table table = propsViewer.getTable();
		if (table.isDisposed()) {
			return;
		}
		for (TableItem item : table.getItems()) {
			if (item.getData() instanceof IProperty p) {
				applyCellColor(item, 0, p.getKey());
				applyCellColor(item, 1, p.getValue());
			}
		}
	}

	/**
	 * Lot 4F-A2 — Forme canonique à persister pour une saisie de @task.Completion
	 * ("27", "27%", "0.27" → "27%"), sinon la saisie brute inchangée.
	 * Statique et pure : testable headless.
	 */
	static String canonicalCompletionValue(String key, String rawValue) {
		if (Task.PROPERTY_COMPLETION.equals(key)) {
			String normalized = ArcCompletionParser.normalize(rawValue);
			if (normalized != null) {
				return normalized;
			}
		}
		return rawValue;
	}

	/**
	 * Lot 4F-A3 — true si la cellule Value d'une propriété @task.Completion porte une
	 * valeur reconnue comme pourcentage (→ confirmation verte). Statique et pure : testable headless.
	 */
	static boolean isCompletionPercentValue(String key, String value) {
		return Task.PROPERTY_COMPLETION.equals(key) && ArcCompletionParser.isPercentage(value);
	}

	private void applyCellColor(TableItem item, int col, String text) {
		if (text == null || text.isEmpty()) {
			item.setForeground(col, null);
			item.setFont(col, null);
			return;
		}
		// Lot M2 (2026-12-23) — colonne Name colorée par PROPRIÉTAIRE (arbitrage utilisateur :
		// distinguer les @properties reconnues comme appartenant à un aspect ou à une entité
		// métier/spécialisation) : même registre ArtecAspectDefinition que les toggles du
		// filtre. Sémantique 3 états réutilisant la palette existante :
		//   violet gras (TYPE_FG)      = spécialisation (type d'entité : Journey, ADR, Technical Process…) ;
		//   jaune (PROPERTY_KNOWN_FG)  = aspect (Task, Risk, Observable, Commandable…) ;
		//   gris (HINT_FG)             = hors registre (clé sans propriétaire connu).
		// La colonne Value conserve la coloration syntaxique (et le vert % de Completion).
		if (col == 0) {
			ArtecAspectDefinition owner = ArtecAspectDefinition.ownerOf(text, currentConcept());
			if (owner == null) {
				item.setForeground(col, consolePalette.hintFg);
				item.setFont(col, null);
			} else if (owner.category() == ArtecAspectDefinition.AspectCategory.SPECIALISATION) {
				item.setForeground(col, consolePalette.typeFg);
				item.setFont(col, boldFont);
			} else {
				item.setForeground(col, consolePalette.propertyKnownFg);
				item.setFont(col, null);
			}
			return;
		}
		// Lot 4F-A3 : confirmation verte — @task.Completion reconnu comme pourcentage.
		if (col == 1 && item.getData() instanceof IProperty prop
				&& isCompletionPercentValue(prop.getKey(), text)) {
			item.setForeground(col, consolePalette.completionOkFg);
			item.setFont(col, null);
			return;
		}
		java.util.List<org.eclipse.swt.custom.StyleRange> ranges = ArcConsoleFilterBar.computeStyleRanges(
				text, consolePalette.orangeFg, consolePalette.blueFg, consolePalette.parenBlueFg,
				consolePalette.parenAzurFg, consolePalette.propertyFg, consolePalette.propertyKnownFg,
				consolePalette.typeFg, consolePalette.typeUnknownFg, this::isKnownKey, null);
		if (ranges.isEmpty()) {
			item.setForeground(col, null);
			item.setFont(col, null);
			return;
		}
		org.eclipse.swt.custom.StyleRange best = ranges.get(0);
		for (org.eclipse.swt.custom.StyleRange r : ranges) {
			if (r.length > best.length) {
				best = r;
			}
		}
		item.setForeground(col, best.foreground);
		item.setFont(col, (best.fontStyle & SWT.BOLD) != 0 ? boldFont : null);
	}

	/** Lot 4G.2 — Applique le filtre d'aspect (clic sur un toggle). Vue uniquement : ne modifie pas le modèle. */
	void applyAspectFilter(ArtecAspectDefinition clicked) {
		currentAspectFilter = nextAspectFilter(currentAspectFilter, clicked);
		refreshAspectToggleVisual();
		applyFilter(currentFilter); // refresh + colors + status (inclut les aspects actifs)
	}

	/** Lot 4G.2 — Reflète currentAspectFilter sur l'état enfoncé des toggles (mono-sélection). */
	private void refreshAspectToggleVisual() {
		if (allAspectButton != null && !allAspectButton.isDisposed()) {
			allAspectButton.setSelection(currentAspectFilter == null);
		}
		for (java.util.Map.Entry<ArtecAspectDefinition, Button> entry : aspectToggleButtons.entrySet()) {
			Button b = entry.getValue();
			if (b != null && !b.isDisposed()) {
				b.setSelection(entry.getKey() == currentAspectFilter);
			}
		}
	}

	/**
	 * Lot « 3 états » — met à jour l'état visuel de chaque toggle d'aspect selon l'entité courante :
	 * INELIGIBLE → grisé (disabled, fond standard) ; ELIGIBLE_INACTIVE → grisé-bleuté (disabled +
	 * fond bleuté) ; ACTIVE → checkbox active (enabled, filtrable). Si l'aspect actuellement filtré
	 * n'est plus ACTIVE sur la nouvelle entité, le filtre est réinitialisé sur « Tous ».
	 */
	private void updateAspectToggleStates() {
		IProperties holder = (currentObject instanceof IProperties p) ? p : null; // concept OU Group
		for (java.util.Map.Entry<ArtecAspectDefinition, Button> entry : aspectToggleButtons.entrySet()) {
			ArtecAspectDefinition aspect = entry.getKey();
			Button b = entry.getValue();
			if (b == null || b.isDisposed()) {
				continue;
			}
			ArtecAspectDefinition.AspectState state = aspect.stateOnProperties(holder);
			switch (state) {
				case ACTIVE -> {
					b.setEnabled(true);
					b.setBackground(null);
				}
				case ELIGIBLE_INACTIVE -> {
					b.setEnabled(false);
					b.setBackground(eligibleInactiveBg());
				}
				case INELIGIBLE -> {
					b.setEnabled(false);
					b.setBackground(null);
				}
			}
			// Revue « 3 états » R2 : indice NON-Couleur en texte — sous Windows, les contrôles
			// désactivés sont dessinés par le thème OS et ignorent le background custom, ce qui
			// peut rendre INELIGIBLE et ELIGIBLE_INACTIVE visuellement indiscernables.
			b.setToolTipText(aspect.tooltipText() + "\nÉtat sur cette entité : " + stateLabel(state));
		}
		// Si le filtre courant porte sur un aspect qui n'est plus ACTIVE, revenir à « Tous ».
		if (currentAspectFilter != null
				&& currentAspectFilter.stateOnProperties(holder) != ArtecAspectDefinition.AspectState.ACTIVE) {
			// Revue rev-aspects4 R5 : le reset était SILENCIEUX — on le trace désormais.
			ArcPluginLogger.logToView("#FEAT_024 filtre d'aspect réinitialisé (« Tous ») : l'aspect "
					+ currentAspectFilter.toggleLabel() + " n'est plus ACTIVE sur l'entité courante");
			currentAspectFilter = null;
			refreshAspectToggleVisual();
		}
	}

	/**
	 * Revue « 3 états » R2 — libellé texte de l'état (indice non-couleur) : sous Windows, les
	 * contrôles désactivés sont dessinés par le thème OS et ignorent le background custom, ce
	 * qui peut rendre INELIGIBLE et ELIGIBLE_INACTIVE visuellement indiscernables.
	 */
	private static String stateLabel(ArtecAspectDefinition.AspectState state) {
		return switch (state) {
			case ACTIVE -> "actif — filtrable";
			case ELIGIBLE_INACTIVE -> "éligible mais non activé (grisé-bleuté)";
			case INELIGIBLE -> "non éligible sur ce type d'entité (grisé)";
		};
	}

	/** @return la teinte bleutée (créée lazy via le registre de couleurs). */
	private Color eligibleInactiveBg() {
		if (eligibleInactiveBg == null || eligibleInactiveBg.isDisposed()) {
			eligibleInactiveBg = ArcConsoleColorRegistry.create(Display.getDefault(),
					ArcConsoleColorRegistry.ASPECT_ELIGIBLE_INACTIVE_BG);
		}
		return eligibleInactiveBg;
	}

	/** Lot 4G.2 — Texte des entrées actives sur l'entité courante (distinguabilité), pour le status.
	 *  Lot M1.1 : la spécialisation active (unique, règle métier) est listée EN PREMIER. */
	private String activeAspectsText() {
		IProperties holder = (currentObject instanceof IProperties p) ? p : null;
		if (holder != null) {
			List<ArtecAspectDefinition> actives = ArtecAspectDefinition.activeAspectsOnProperties(holder);
			if (actives.isEmpty()) {
				return "";
			}
			// Lot M1.1 : spécialisation d'abord (une seule active), puis aspects.
			actives.sort((a, b) -> Boolean.compare(
					b.category() == ArtecAspectDefinition.AspectCategory.SPECIALISATION,
					a.category() == ArtecAspectDefinition.AspectCategory.SPECIALISATION));
			StringBuilder sb = new StringBuilder(" | Aspects/spécialisations actifs : ");
			for (int i = 0; i < actives.size(); i++) {
				if (i > 0) {
					sb.append(", ");
				}
				sb.append(actives.get(i).toggleLabel());
			}
			return sb.toString();
		}
		return "";
	}

	/** Applique le filtre saisi sur les lignes de la table. */
	private void applyFilter(String filter) {
		updateAspectToggleStates(); // lot « 3 états » : rafraîchit grisé / grisé-bleuté / actif
		currentFilter = filter == null ? "" : filter;
		propsViewer.refresh();
		applyCellColors();
		int total = currentObject instanceof IProperties p ? p.getProperties().size() : 0;
		status.setText("Filtre '" + currentFilter + "' — " + total + " propriété(s) sur « "
				+ (currentObject == null ? "?" : currentObject.getName()) + "» (#FEAT_024)"
				+ activeAspectsText());
	}

	/** Recharge les propriétés depuis l'entité courante sans republier la sélection. */
	private void refreshFromModel() {
		if (propsViewer == null || propsViewer.getControl() == null || propsViewer.getControl().isDisposed()
				|| status == null || status.isDisposed()) {
			return;
		}
		List<IProperty> props = new ArrayList<>();
		if (currentObject instanceof IProperties p && p.getProperties() != null) {
			props.addAll(p.getProperties());
		}
		propsViewer.setInput(props);
		applyFilter(currentFilter); // refresh + coloration ; SWT.SetData couvre chaque rebinding d'item
		if (currentObject == null) {
			status.setText("Sélectionner une entité dans Models, un diagramme ou Search - Artec.");
		}
	}

	/** Refresh sur le thread UI, y compris lorsque la notification EMF vient d'un autre thread. */
	private void scheduleModelRefresh() {
		Display display = Display.getDefault();
		if (display == null || display.isDisposed()) {
			return;
		}
		if (Display.getCurrent() == display) {
			if (!executingCommand) {
				refreshFromModel();
			}
		} else {
			display.asyncExec(() -> {
				if (!executingCommand) {
					refreshFromModel();
				}
			});
		}
	}

	/** Présente les propriétés de l'objet sélectionné et déplace l'écoute EMF vers cet objet. */
	private void showObject(IArchimateModelObject obj) {
		modelAdapter.attachTo(obj);
		currentObject = obj;
		refreshFromModel();
		if (obj != null) {
			// La Properties standard suit l'entité, mais cette vue ne propage pas de sélection vide.
			fireSelectionChanged();
		}
		if (obj == null) {
			ArcPluginLogger.logToView("#FEAT_024 Properties - Artec <- aucune entité");
		} else {
			ArcPluginLogger.logToView("#FEAT_024 Properties - Artec <- " + obj.getClass().getSimpleName()
					+ " «" + obj.getName() + "» : "
					+ (obj instanceof IProperties p && p.getProperties() != null ? p.getProperties().size() : 0)
					+ " propriété(s)");
		}
	}

	/**
	 * Écoute limitée à l'entité courante et à ses propriétés directes, sans parcourir tout
	 * le sous-arbre EMF lorsqu'un dossier ou le modèle racine est sélectionné.
	 */
	static final class ModelAdapter extends AdapterImpl {
		private final Runnable refreshCallback;
		private final java.util.Set<IProperty> observedProperties =
				java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
		private IArchimateModelObject target;

		ModelAdapter(Runnable refreshCallback) {
			this.refreshCallback = refreshCallback;
		}

		void attachTo(IArchimateModelObject newTarget) {
			if (target == newTarget) {
				return;
			}
			detach();
			target = newTarget;
			if (target != null) {
				target.eAdapters().add(this);
				for (IProperty property : targetProperties()) {
					observeProperty(property);
				}
			}
		}

		void detach() {
			if (target != null) {
				target.eAdapters().remove(this);
				target = null;
			}
			for (IProperty property : observedProperties) {
				property.eAdapters().remove(this);
			}
			observedProperties.clear();
		}

		private java.util.List<IProperty> targetProperties() {
			return target instanceof IProperties properties && properties.getProperties() != null
					? properties.getProperties()
					: java.util.Collections.emptyList();
		}

		private void observeProperty(IProperty property) {
			if (observedProperties.add(property)) {
				property.eAdapters().add(this);
			}
		}

		private void synchronizeProperties() {
			java.util.Iterator<IProperty> iterator = observedProperties.iterator();
			while (iterator.hasNext()) {
				IProperty property = iterator.next();
				if (!targetProperties().contains(property)) {
					property.eAdapters().remove(this);
					iterator.remove();
				}
			}
			for (IProperty property : targetProperties()) {
				observeProperty(property);
			}
		}

		@Override
		public void notifyChanged(Notification notification) {
			Object notifier = notification.getNotifier();
			Object feature = notification.getFeature();
			if (notifier == target && feature == IArchimatePackage.Literals.PROPERTIES__PROPERTIES) {
				synchronizeProperties();
				refreshCallback.run();
			} else if (notifier == target && feature == IArchimatePackage.Literals.NAMEABLE__NAME) {
				refreshCallback.run();
			} else if (notifier instanceof IProperty property && observedProperties.contains(property)
					&& (feature == IArchimatePackage.Literals.PROPERTY__KEY
							|| feature == IArchimatePackage.Literals.PROPERTY__VALUE)) {
				refreshCallback.run();
			}
		}
	}

	// --- ISelectionProvider : relai transparent vers l'entité courante ---

	@Override
	public org.eclipse.jface.viewers.ISelection getSelection() {
		return currentObject == null ? org.eclipse.jface.viewers.StructuredSelection.EMPTY
				: new org.eclipse.jface.viewers.StructuredSelection(currentObject);
	}

	@Override
	public void setSelection(org.eclipse.jface.viewers.ISelection selection) {
		// lecture seule : la sélection suit l'entité reçue du workbench
	}

	@Override
	public void addSelectionChangedListener(org.eclipse.jface.viewers.ISelectionChangedListener listener) {
		selectionListeners.add(listener);
	}

	@Override
	public void removeSelectionChangedListener(org.eclipse.jface.viewers.ISelectionChangedListener listener) {
		selectionListeners.remove(listener);
	}

	private void fireSelectionChanged() {
		org.eclipse.jface.viewers.SelectionChangedEvent ev =
				new org.eclipse.jface.viewers.SelectionChangedEvent(this, getSelection());
		for (org.eclipse.jface.viewers.ISelectionChangedListener l : selectionListeners) {
			l.selectionChanged(ev);
		}
	}

	/** Une entité n'est retenue que si sa source est reconnue, activée et réellement sélectionnée. */
	static IArchimateModelObject explicitModelSelection(SelectionSource source, boolean listening,
			org.eclipse.jface.viewers.ISelection selection) {
		if (source == null || !listening) {
			return null;
		}
		return firstModelObject(selection);
	}

	/** @return le premier objet du modèle Archi de la sélection, ou null.
	 *  Gère : objet du modèle (arbre Models, Search - Artec), objet ou connexion d'un
	 *  diagramme, et EditPart d'un éditeur de diagramme GEF (sélection graphique). */
	static IArchimateModelObject firstModelObject(org.eclipse.jface.viewers.ISelection selection) {
		if (!(selection instanceof org.eclipse.jface.viewers.IStructuredSelection ss) || ss.isEmpty()) {
			return null;
		}
		Object first = ss.getFirstElement();
		if (first instanceof org.eclipse.gef.EditPart ep) { // sélection dans un diagramme
			return asModelObject(ep.getModel());
		}
		return asModelObject(first);
	}

	static IArchimateModelObject asModelObject(Object candidate) {
		if (candidate instanceof IDiagramModelArchimateObject d) {
			return d.getArchimateElement();
		}
		if (candidate instanceof IDiagramModelArchimateConnection c) {
			return c.getArchimateRelationship();
		}
		return candidate instanceof IArchimateModelObject o ? o : null;
	}

	@Override
	public void setFocus() {
		if (propsViewer != null && propsViewer.getControl() != null) {
			propsViewer.getControl().setFocus();
		}
	}

	@Override
	public void dispose() {
		org.eclipse.ui.IWorkbenchPage page = getSite() == null ? null : getSite().getPage();
		if (page != null && partListener != null) {
			page.removePartListener(partListener);
		}
		partListener = null;
		detachAllSources();
		modelAdapter.detach();
		currentObject = null;
		if (boldFont != null && !boldFont.isDisposed()) {
			boldFont.dispose();
		}
		if (consolePalette != null) {
			consolePalette.dispose();
		}
		if (eligibleInactiveBg != null && !eligibleInactiveBg.isDisposed()) {
			eligibleInactiveBg.dispose();
		}
		super.dispose();
	}
}
