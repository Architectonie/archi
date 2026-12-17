package org.architectonie.archi.views;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.artec.activators.ArcPluginLogger;
import org.architectonie.archi.proprio.ArcPropertiesEmitGraft;
import org.architectonie.archi.proprio.commander.ArcCustomPropertiesTab;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.ISelectionChangedListener;
import org.eclipse.jface.viewers.ISelectionProvider;
import org.eclipse.jface.viewers.SelectionChangedEvent;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Table;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.part.IPage;
import org.eclipse.ui.part.PageBook;
import org.eclipse.ui.views.properties.PropertySheet;
import org.eclipse.ui.views.properties.tabbed.ISection;
import org.eclipse.ui.views.properties.tabbed.ITabDescriptor;
import org.eclipse.ui.views.properties.tabbed.ITabbedPropertySheetPageContributor;
import org.eclipse.ui.views.properties.tabbed.TabContents;
import org.eclipse.ui.views.properties.tabbed.TabbedPropertySheetPage;

/**
 * Vue dédiée « (@@) Properties » (FEAT_024) : PropertySheet tabulée qui partage le
 * contributorId d'Archi — elle hérite donc NATIVEMENT de tous les onglets de la vue
 * Properties standard (qui reste intacte).
 *
 * La spécialisation est PROGRAMMATIQUE (Java, aucune déclaration XML) :
 * la page tabulée surchargée {@link ArcTabbedPage} injecte {@link ArcCustomPropertiesTab}
 * dans le {@link TabContents} de l'onglet « properties.tab » via
 * {@code createTab(...)} — AVANT la création des contrôles — donc
 * {@code TabContents.setSections(...)} prend réellement effet (setSections ne fait que
 * poser le champ : il est sans effet si les contrôles sont déjà créés).
 * Résultat dans le sous-onglet Properties : barre de filtre « ArcConsole » en haut,
 * second groupe de boutons (Emit…) sous la toolbar standard, zone de résultats en bas.
 */
public class ArcPropertiesView extends PropertySheet
		implements IArtecViewPart, ITabbedPropertySheetPageContributor, ISelectionProvider {

	public static final String ID = "org.architectonie.archi.views.ArcPropertiesView";

	/** Concept « ArcConsole » : palette partagée (la barre de filtre vit DANS l'onglet Properties). */
	private ArcConsolePalette consolePalette;
	private TabbedPropertySheetPage tabbedPage;

	public ArcPropertiesView() {
		super();
	}

	@Override
	public void createPartControl(Composite parent) {
		ArcPluginLogger.logToView("#FEAT_024 v3 createPartControl — injection ArcTabbedPage active");
		consolePalette = new ArcConsolePalette(parent);
		super.createPartControl(parent);
		setPartName("Properties - Artec"); // titre d'onglet sans tag ; #FEAT_024 reste dans le menu item (plugin.xml)
		// FEAT_024 : la vue publie elle-même la (dernière) sélection externe via son site,
		// pour que la vue Properties standard d'Archi ne se vide pas quand cette vue est active.
		getSite().setSelectionProvider(this);
	}

	/**
	 * FEAT_024 : on partage le contributorId d'Archi — la vue « (@@) Properties » hérite
	 * ainsi NATIVEMENT de tous les onglets de la vue Properties d'Archi (qui reste intacte).
	 */
	@Override
	public String getContributorId() {
		return "com.archimatetool.editor";
	}

	/**
	 * FEAT_024 : une vue Properties n'a jamais d'état « dirty ». Sans cette surcharge,
	 * {@code PropertySheet.isDirtyStateSupported()} s'adapte elle-même en
	 * {@code ISecondarySaveableSource} et boucle à l'infini (StackOverflow) quand
	 * cette vue est la part active.
	 */
	@Override
	public boolean isDirtyStateSupported() {
		return false;
	}

	// ------------------------------------------------------------------
	// Rétention de la sélection entre la vue Properties standard et cette vue
	// ------------------------------------------------------------------

	private volatile ISelection lastExternalSelection = StructuredSelection.EMPTY;
	private volatile IWorkbenchPart lastExternalPart = null;
	private final List<ISelectionChangedListener> selectionListeners = new CopyOnWriteArrayList<>();

	@Override
	public ISelection getSelection() {
		return lastExternalSelection;
	}

	@Override
	public void setSelection(ISelection selection) {
		// la vue ne publie pas de sélection propre : on garde le workbench
	}

	@Override
	public void addSelectionChangedListener(ISelectionChangedListener listener) {
		selectionListeners.add(listener);
	}

	@Override
	public void removeSelectionChangedListener(ISelectionChangedListener listener) {
		selectionListeners.remove(listener);
	}

	private void fireSelectionChanged() {
		SelectionChangedEvent ev = new SelectionChangedEvent(this, lastExternalSelection);
		for (ISelectionChangedListener l : selectionListeners) {
			l.selectionChanged(ev);
		}
	}

	/**
	 * FEAT_024 : forward direct de la sélection vers la page tabulée.
	 * {@code PropertySheet.selectionChanged} ignore toute sélection dont la part != currentPart
	 * (garde-fou bytecode : {@code if (part == null || !part.equals(currentPart)) return;}) ;
	 * on appelle donc {@code TabbedPropertySheetPage.selectionChanged} directement, ce qui
	 * déclenche {@code setInput -> updateTabs -> createTab} (injection de ArcCustomPropertiesTab).
	 */
	private void forwardSelectionToPage(IWorkbenchPart part, ISelection sel) {
		if (tabbedPage == null || sel == null || sel.isEmpty()) {
			return;
		}
		try {
			IWorkbenchPart src = part != null ? part : lastExternalPart;
			ArcPluginLogger.logToView("#FEAT_024 forwardSelectionToPage part=" + (src == null ? "null" : src.getSite().getId()));
			tabbedPage.selectionChanged(src, sel);
		} catch (Throwable t) {
			ArcPluginLogger.logToView("#FEAT_024 forwardSelectionToPage: erreur " + t);
		}
	}

	// ------------------------------------------------------------------
	// Page tabulée : injection de la section custom AVANT createControls
	// ------------------------------------------------------------------

	@Override
	protected IPage createPropertySheetPage(PageBook book) {
		ArcTabbedPage page = new ArcTabbedPage(this);
		tabbedPage = page;
		initPage(page);
		page.createControl(book);
		ArcPluginLogger.logToView("#FEAT_024 (@@) Properties: page créée (v3 ArcTabbedPage), contributorId=" + getContributorId());

		getSite().getPage().addPartListener(new IPartListener() {
			@Override public void partActivated(IWorkbenchPart ref) {
				// FEAT_024 : on forward la dernière sélection externe vers la page tabulée
				// (PropertySheet.selectionChanged ignore les parts != currentPart : contournement)
				forwardSelectionToPage(ref, lastExternalSelection);
				if (ref == ArcPropertiesView.this && lastExternalSelection != null
						&& !lastExternalSelection.isEmpty()) {
					fireSelectionChanged();
				}
			}
			@Override public void partBroughtToTop(IWorkbenchPart ref) { }
			@Override public void partClosed(IWorkbenchPart ref) { }
			@Override public void partDeactivated(IWorkbenchPart ref) { }
			@Override public void partOpened(IWorkbenchPart ref) { }
		});
		getSite().getPage().addSelectionListener((part, sel) -> {
			// FEAT_024 : mémorise la dernière sélection venant d'une autre part (éditeur…)
			if (part != ArcPropertiesView.this && sel != null && !sel.isEmpty()) {
				lastExternalSelection = sel;
				lastExternalPart = part;
				fireSelectionChanged();
				// contournement du garde-fou currentPart de PropertySheet : forward direct à la page
				forwardSelectionToPage(part, sel);
			}
		});
		// filet de sécurité : si l'injection createTab a été manquée (onglet recréé hors createTab),
		// on greffe directement sur le composite de la section existante.
		scheduleSafetyNet(book);
		return page;
	}

	private void scheduleSafetyNet(PageBook book) {
		// filet de sécurité espacé (5 s) et SILENCIEUX tant que l'état ne change pas :
		// sa seule trace utile est le graft effectif ou un changement d'état.
		Display.getDefault().timerExec(5000, () -> {
			if (!book.isDisposed()) {
				safetyNetGraft();
				scheduleSafetyNet(book);
			}
		});
	}

	/**
	 * Filet de sécurité : si l'onglet properties.tab courant n'utilise PAS notre section
	 * (cas où les contrôles existaient déjà avant l'injection), on greffe le filtre / le
	 * groupe Emit / la zone de résultats directement sur le composite de la section.
	 */
	private String lastFiletState = null; // le filet ne trace QUE quand l'état change

	private void safetyNetGraft() {
		if (tabbedPage == null || tabbedPage.getControl() == null || tabbedPage.getControl().isDisposed()) {
			return;
		}
		// le filet ne dépend PAS de getSelectedTab() (viewer interne) : on cible l'onglet properties.tab
		TabContents tab = tabbedPage instanceof ArcTabbedPage ap ? ap.tabContentsFor("properties.tab") : null;
		if (tab == null) {
			tab = tabbedPage.getCurrentTab();
		}
		boolean hasCustom = false;
		if (tab != null) {
			for (ISection s : tab.getSections()) {
				if (s instanceof ArcCustomPropertiesTab) {
					hasCustom = true;
					break;
				}
			}
		}
		if (hasCustom) {
			lastFiletState = null; // injection createTab OK : on rend la main, sans rien tracer
			return;
		}
		// repli : greffer sur le composite de la section = parent du parent de la table
		// (table -> tableComp [TableColumnLayout] -> composite de section)
		Table table = firstVisibleTable(tabbedPage.getControl());
		String state = "tab=" + (tab == null ? "null" : "ok")
				+ " table=" + (table == null ? "absente" : "trouvée");
		if (state.equals(lastFiletState)) {
			return; // état inchangé : silence
		}
		lastFiletState = state;
		ArcPluginLogger.logToView("#FEAT_024 filet: " + state + " — PAS de section custom, graft sur la section visible");
		if (table == null || table.getParent() == null || !(table.getParent().getParent() instanceof Composite)) {
			ArcPropertiesEmitGraft.dumpTree(tabbedPage.getControl(), "page sans table visible");
			return;
		}
		Composite sectionComposite = (Composite) table.getParent().getParent();
		if (sectionComposite.getData("arcPropertiesTabCustomized") == null) {
			ArcPropertiesEmitGraft.customizeSectionComposite(sectionComposite, consolePalette, f -> { });
			ArcPluginLogger.logToView("#FEAT_024 filet de sécurité — graft direct sur le composite de la section");
			ArcPropertiesEmitGraft.dumpTree(tabbedPage.getControl(), "après graft filet de sécurité");
		}
	}

	private static Table firstVisibleTable(org.eclipse.swt.widgets.Control root) {
		if (!(root instanceof Composite comp)) {
			return null;
		}
		for (Table t : ArcPropertiesEmitGraft.findTables(comp)) {
			if (t.isVisible()) {
				return t;
			}
		}
		return null;
	}

	@Override
	public void dispose() {
		if (consolePalette != null) {
			consolePalette.dispose();
		}
		super.dispose();
	}

	/**
	 * FEAT_024 — page tabulée dont la création d'onglet est interceptée : pour
	 * « properties.tab », on remplace la section rendue par {@link ArcCustomPropertiesTab}
	 * AVANT que {@link TabContents#createControls} ne soit appelé (setSections après
	 * création des contrôles est sans effet).
	 */
	private static final class ArcTabbedPage extends TabbedPropertySheetPage {

		ArcTabbedPage(ITabbedPropertySheetPageContributor contributor) {
			super(contributor, true);
		}

		@Override
		protected TabContents createTab(ITabDescriptor tabDescriptor) {
			TabContents tab = super.createTab(tabDescriptor);
			ArcPluginLogger.logToView("#FEAT_024 createTab id=" + tabDescriptor.getId()
					+ " sectionsDesc=" + tabDescriptor.getSectionDescriptors().size()
					+ " tabNull=" + (tab == null));
			if (tab != null && "properties.tab".equals(tabDescriptor.getId())) {
				tab.setSections(new ISection[] { new ArcCustomPropertiesTab() });
				ArcPluginLogger.logToView("#FEAT_024 createTab(properties.tab) -> ArcCustomPropertiesTab injectée AVANT createControls, sections=" + tab.getSections().length);
			}
			return tab;
		}

		@Override
		public void selectionChanged(org.eclipse.ui.IWorkbenchPart part, org.eclipse.jface.viewers.ISelection selection) {
			ArcPluginLogger.logToView("#FEAT_024 page.selectionChanged part=" + (part == null ? "null" : part.getSite().getId())
					+ " sel=" + (selection == null ? "null" : (selection.isEmpty() ? "empty" : "nonempty")));
			super.selectionChanged(part, selection);
		}

		@Override
		protected void updateTabs(ITabDescriptor[] descriptors) {
			StringBuilder ids = new StringBuilder();
			for (ITabDescriptor d : descriptors) {
				ids.append(d.getId()).append(' ');
			}
			ArcPluginLogger.logToView("#FEAT_024 updateTabs n=" + descriptors.length + " [" + ids + "]");
			super.updateTabs(descriptors);
		}

		/** @return le TabContents de l'onglet d'id donné parmi les onglets actifs, ou null. */
		TabContents tabContentsFor(String id) {
			for (ITabDescriptor d : getActiveTabs()) {
				if (id.equals(d.getId())) {
					return getTabContents(d);
				}
			}
			return null;
		}
	}
}
