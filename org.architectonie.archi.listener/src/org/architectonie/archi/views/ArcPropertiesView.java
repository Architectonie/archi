package org.architectonie.archi.views;

import java.util.ArrayList;
import java.util.List;

import org.artec.activators.ArcPluginLogger;
import org.architectonie.archi.proprio.ArcPropertiesEmitGraft;
import org.artec.archi.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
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
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;
import org.eclipse.swt.widgets.ToolBar;
import org.eclipse.swt.widgets.ToolItem;
import org.eclipse.ui.part.ViewPart;

import com.archimatetool.editor.model.commands.EObjectFeatureCommand;
import com.archimatetool.editor.ui.IArchiImages;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IAdapter;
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
 * La vue écoute la sélection du workbench (arbre Models, diagramme, Search - Artec…) : toute
 * entité {@link IArchimateModelObject} portant des {@link IProperties} est présentée.
 */
public class ArcPropertiesView extends ViewPart implements IArtecViewPart, org.eclipse.jface.viewers.ISelectionProvider {

	public static final String ID = "org.architectonie.archi.views.ArcPropertiesView";

	private ArcConsolePalette consolePalette;
	private ArcConsoleFilterBar filterBar;
	private TableViewer propsViewer;
	private Label status;
	private volatile IArchimateModelObject currentObject;
	private volatile String currentFilter = "";
	private final java.util.List<org.eclipse.jface.viewers.ISelectionChangedListener> selectionListeners =
			new java.util.concurrent.CopyOnWriteArrayList<>();

	@Override
	public void createPartControl(Composite parent) {
		setPartName("Properties - Artec"); // titre d'onglet sans tag ; #FEAT_024 reste dans le menu item (plugin.xml)
		consolePalette = new ArcConsolePalette(parent);
		parent.setLayout(new GridLayout(1, false));
		// FEAT_024 : cette vue publie TOUJOURS l'entité courante comme sélection (jamais une
		// sélection vide) => cliquer dans cette vue ne vide PAS la Properties standard.
		getSite().setSelectionProvider(this);

		Label header = new Label(parent, SWT.NONE);
		header.setText("Properties - Artec — custom properties de l'entité sélectionnée (#FEAT_024)");
		header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// Barre de filtre ArcConsole (Entrée = applique le filtre sur les lignes)
		filterBar = new ArcConsoleFilterBar(parent, consolePalette,
				(ArcConsoleFilterBar.FilterListener) f -> applyFilter(f),
				"Filtrer les propriétés : termes séparés par espaces (AND) — ↑/↓ = historique — Entrée = filtrer — #FEAT_024");
		filterBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		// Ligne : table des propriétés à GAUCHE, toolbox VERTICALE à DROITE (fidèle à la
		// Properties d'origine : petits icônes + toutes les fonctions, SAUF la sélection de
		// clé dans une liste déroulante dans la table — la colonne Name reste en lecture seule).
		Composite tableRow = new Composite(parent, SWT.NONE);
		tableRow.setLayout(new GridLayout(2, false));
		tableRow.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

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

		// Écoute de la sélection du workbench : Models, éditeur de diagramme, Search - Artec…
		getSite().getPage().addPostSelectionListener((part, sel) -> {
			if (part == ArcPropertiesView.this) {
				return; // ignore notre propre sélection
			}
			IArchimateModelObject obj = firstModelObject(sel);
			if (obj != null) {
				showObject(obj);
			}
		});
		// « Second focus » exclusif à Properties - Artec : à chaque activation de cette vue, on
		// ré-affirme la sélection courante (l'entité) auprès du workbench — ainsi le focus global
		// n'est JAMAIS vidé par notre vue, et les autres vues (dont la Properties standard) gardent
		// leur sélection. Notre vue ne publie QUE l'entité (jamais une ligne de property).
		getSite().getPage().addPartListener(new org.eclipse.ui.IPartListener() {
			@Override public void partActivated(org.eclipse.ui.IWorkbenchPart ref) {
				if (ref == ArcPropertiesView.this && currentObject != null) {
					fireSelectionChanged();
				}
			}
			@Override public void partBroughtToTop(org.eclipse.ui.IWorkbenchPart ref) { }
			@Override public void partClosed(org.eclipse.ui.IWorkbenchPart ref) { }
			@Override public void partDeactivated(org.eclipse.ui.IWorkbenchPart ref) { }
			@Override public void partOpened(org.eclipse.ui.IWorkbenchPart ref) { }
		});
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
						executeCommand(new EObjectFeatureCommand("Set Property Value", p,
								IArchimatePackage.Literals.PROPERTY__VALUE, value));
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
		if (currentObject instanceof IAdapter adapter) {
			org.eclipse.gef.commands.CommandStack cs =
					(org.eclipse.gef.commands.CommandStack) adapter.getAdapter(org.eclipse.gef.commands.CommandStack.class);
			if (cs != null) {
				cs.execute(command);
			}
		}
		if (currentObject != null) {
			showObject(currentObject); // refresh après modification du modèle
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
	 * Coloration par cellule (TableItem.setForeground/setFont par colonne) : chaque cellule affichée
	 * reprend la couleur/gras de la plage syntaxique dominante calculée par le même moteur que la
	 * barre de filtre et l'éditeur de cellule (@property, ${var}, opérateurs, parenthèses…).
	 * Pas d'owner draw texte => aucun chevauchement d'affichage.
	 */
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

	private void applyCellColor(TableItem item, int col, String text) {
		if (text == null || text.isEmpty()) {
			item.setForeground(col, null);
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

	/** Applique le filtre saisi sur les lignes de la table. */
	private void applyFilter(String filter) {
		currentFilter = filter == null ? "" : filter;
		propsViewer.refresh();
		applyCellColors();
		int total = currentObject instanceof IProperties p ? p.getProperties().size() : 0;
		status.setText("Filtre '" + currentFilter + "' — " + total + " propriété(s) sur « "
				+ (currentObject == null ? "?" : currentObject.getName()) + "» (#FEAT_024)");
	}

	/** Présente les propriétés de l'objet sélectionné. */
	private void showObject(IArchimateModelObject obj) {
		currentObject = obj;
		List<IProperty> props = new ArrayList<>();
		if (obj instanceof IProperties p && p.getProperties() != null) {
			props.addAll(p.getProperties());
		}
		propsViewer.setInput(props);
		applyFilter(currentFilter);
		applyCellColors();
		fireSelectionChanged(); // republication : la Properties standard suit la même entité
		ArcPluginLogger.logToView("#FEAT_024 Properties - Artec <- " + obj.getClass().getSimpleName()
				+ " «" + obj.getName() + "» : " + props.size() + " propriété(s)");
	}

	// --- ISelectionProvider : relai transparent vers l'entité courante (jamais de sélection vide) ---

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

	/** @return le premier objet du modèle Archi de la sélection, ou null.
	 *  Gère : objet du modèle (arbre Models, Search - Artec), IDiagramModelArchimateObject,
	 *  et EditPart d'un éditeur de diagramme GEF (sélection graphique). */
	private static IArchimateModelObject firstModelObject(org.eclipse.jface.viewers.ISelection selection) {
		if (!(selection instanceof org.eclipse.jface.viewers.IStructuredSelection ss) || ss.isEmpty()) {
			return null;
		}
		Object first = ss.getFirstElement();
		if (first instanceof IDiagramModelArchimateObject d) {
			return d.getArchimateElement();
		}
		if (first instanceof org.eclipse.gef.EditPart ep) { // sélection dans un diagramme
			Object model = ep.getModel();
			if (model instanceof IDiagramModelArchimateObject d) {
				return d.getArchimateElement();
			}
			if (model instanceof IArchimateModelObject o) {
				return o;
			}
		}
		return first instanceof IArchimateModelObject o ? o : null;
	}

	@Override
	public void setFocus() {
		if (propsViewer != null && propsViewer.getControl() != null) {
			propsViewer.getControl().setFocus();
		}
	}

	@Override
	public void dispose() {
		if (boldFont != null && !boldFont.isDisposed()) {
			boldFont.dispose();
		}
		if (consolePalette != null) {
			consolePalette.dispose();
		}
		super.dispose();
	}
}
