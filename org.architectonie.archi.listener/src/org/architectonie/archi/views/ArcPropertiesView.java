package org.architectonie.archi.views;

import org.eclipse.ui.part.IPage;
import org.eclipse.ui.part.PageBook;
import org.eclipse.ui.views.properties.PropertySheet;
import org.eclipse.ui.views.properties.tabbed.ITabbedPropertySheetPageContributor;
import org.eclipse.ui.views.properties.tabbed.TabbedPropertySheetPage;
import org.architectonie.archi.views.IArtecViewPart;

/**
 * Vue dédiée "(@@) Properties" : une PropertySheet tabulée autonome, qui embarque
 * UNIQUEMENT les propertySections déclarées pour SON propre contributorId
 * (org.architectonie.archi.views.ArcPropertiesView) — à savoir
 * ArcCustomPropertiesTab (avec sa toolbar) — sans hériter des sections
 * du contributor de la part active (ex. "com.archimatetool.editor" de l'éditeur
 * de diagramme Archi, via TabbedPropertySheetPageContributorFromSelection).
 *
 * implements IArtecViewPart (marqueur) : la vue est ainsi reprise par
 * Startup.registry_declare_menu_anchors et ajoutée au menu "My Preferred Views".
 */
public class ArcPropertiesView extends PropertySheet
		implements IArtecViewPart, ITabbedPropertySheetPageContributor {

	public static final String ID = "org.architectonie.archi.views.ArcPropertiesView";

	public ArcPropertiesView() {
		super();
	}

	/**
	 * La vue elle-même est le contributor : quand elle est la part active, la page
	 * tabulée garde SON contributorId (et ne bascule pas sur celui de l'éditeur de
	 * diagramme Archi "com.archimatetool.editor", via handlePartActivated).
	 */
	/**
	 * On partage le contributorId d'Archi : la vue a ainsi EXACTEMENT les mêmes
	 * onglets/sections que la vue Properties d'Archi ; seule la section de
	 * l'onglet "properties.tab" diffère côté enregistrement (ArcCustomPropertiesTab,
	 * voir plugin.xml) — avec sa toolbar, sans double TableViewer.
	 */
	@Override
	public String getContributorId() {
		return "com.archimatetool.editor";
	}

	/**
	 * Construit la page tabulée avec un contributorId FIXE (l'id de cette vue) :
	 * seules les propertySections déclarées pour {@link #ID} seront visibles,
	 * quoi que sélectionne l'utilisateur dans les autres parts.
	 */
	@Override
	protected IPage createPropertySheetPage(PageBook book) {
		TabbedPropertySheetPage page = new TabbedPropertySheetPage(this, true);
		initPage(page);
		page.createControl(book);
		return page;
	}
}
