package org.architectonie.archi.proprio.commander;

import org.eclipse.jface.action.Action;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.ToolBar;

import com.archimatetool.editor.Logger;
import com.archimatetool.editor.propertysections.UserPropertiesSection;
import com.archimatetool.model.IProperty;

import org.architectonie.archi.listener.ui.MyIArchiImages;

/**
 * FEAT_024 / FEAT_ANTE_001 — Onglet Properties dédié à la vue "(@@) Properties"
 * (org.architectonie.archi.views.ArcPropertiesView).
 *
 * Étend DIRECTEMENT {@link UserPropertiesSection} (Archi) : aucune dépendance à
 * MyCustomUserPropertiesSection. La seule valeur ajoutée est la toolbox
 * ("Emit", icône seule) greffée DANS la toolbox existante de la section. Emit ne
 * fait que copier la valeur de la propriété sélectionnée dans le presse-papiers.
 */
public class ArcCustomPropertiesTab extends UserPropertiesSection {

	/**
	 * Surcharge de la version à 1 arg (point d'entrée réel via le pont
	 * AbstractArchiPropertySection) : on laisse la super-classe construire UNE SEULE
	 * fois le panneau complet (createTableControl + createActionsAndToolbar), puis on
	 * greffe notre action "Emit >>" DANS la ToolBar existante — aucune toolbar ni
	 * aucun panneau supplémentaire.
	 */
	@Override
	protected void createControls(Composite parent) {
		super.createControls(parent); // table + toolbar Archi, une seule fois

		// Greffer l'action Emit dans la ToolBar créée par la super-classe, SANS la
		// reconstruire (un ToolBarManager.update(true) effacerait les actions Archi
		// New/Remove/Manage Keys) : on ajoute simplement un ToolItem.
		for (org.eclipse.swt.widgets.Control c : parent.getChildren()) {
			if (c instanceof ToolBar toolBar && !toolBar.isDisposed()) {
				EmitPropertiesAction emit = new EmitPropertiesAction();
				org.eclipse.swt.widgets.ToolItem item = new org.eclipse.swt.widgets.ToolItem(toolBar, SWT.PUSH);
				item.setText(""); // bouton ICÔNE seule
				item.setToolTipText(emit.getToolTipText());
				if (emit.getImageDescriptor() != null) {
					item.setImage(emit.getImageDescriptor().createImage());
				}
				item.addSelectionListener(org.eclipse.swt.events.SelectionListener.widgetSelectedAdapter(e -> emit.run()));
				break;
			}
		}
	}

	/** FEAT_ANTE_001 - Emit Properties Action (toolbar de la section). */
	class EmitPropertiesAction extends Action {
		private boolean running = false; // garde anti-réentrance
		private boolean traced = false;    // trace de stack unique si erreur résiduelle

		EmitPropertiesAction() {
			super("", Action.AS_PUSH_BUTTON); // icône seule, pas de texte
			setToolTipText(Messages.UserPropertiesSection_1);
			setImageDescriptor(MyIArchiImages.ImageFactory.getImageDescriptor(MyIArchiImages.ARROW_FORWARD));
			setEnabled(true);
		}

		@Override
		public void run() {
			if (running) {
				return; // anti-réentrance
			}
			running = true;
			try {
				// La sélection est lue UNIQUEMENT dans le TableViewer de CETTE section
				// (chaque vue Properties a sa propre instance de section -> sa propre table).
				IStructuredSelection tableSel = (IStructuredSelection) getfTableViewer().getSelection();
				Logger.logWarning("Emit depuis tableViewer@" + Integer.toHexString(System.identityHashCode(getfTableViewer()))
						+ " - selection taille=" + tableSel.size());
				if (tableSel.isEmpty()) {
					return; // rien de sélectionné dans CETTE table -> rien à émettre
				}

				// ROOT-CAUSE FIX : Emit ne modifie PAS le modèle -> on ne passe PAS par le
				// CommandStack (executeCommand), qui déclenchait la boucle
				// notification EMF -> notifyChanged -> fTableViewer.refresh() -> sélection -> ...
				// On émet directement la valeur de chaque propriété sélectionnée.
				for (Object o : tableSel.toList()) {
					if (o instanceof IProperty property && property.getValue() != null) {
						Logger.logWarning("  .Emit clipboard <- " + property.getKey() + " = " + property.getValue());
						setClipboardText(property.getValue());
					}
				}
			} catch (Throwable t) {
				// Trace complète UNE SEULE FOIS pour identifier le cycle résiduel éventuel
				if (!traced) {
					traced = true;
					t.printStackTrace();
				}
				Logger.logWarning("Emit action: " + t);
			} finally {
				running = false;
			}
		}
	}



	private static void setClipboardText(String text) {
		Display display = Display.getDefault();
		Clipboard clipboard = new Clipboard(display);
		TextTransfer textTransfer = TextTransfer.getInstance();
		clipboard.setContents(new Object[] { text }, new TextTransfer[] { textTransfer });
		clipboard.dispose();
	}
}
