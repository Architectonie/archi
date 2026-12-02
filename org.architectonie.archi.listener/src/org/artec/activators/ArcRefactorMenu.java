package org.artec.activators;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Logger;

import org.artec.arbitrator.ResolutionStrategy;
import org.artec.doma.arcon.ArcGenericArchifieds;
import org.artec.doma.arcon.compare.ArconComparison;
import org.artec.doma.arcon.refactor.ArcMergeMenuActions;
import org.artec.doma.arcon.refactor.MergeDistance;
import org.artec.doma.arcon.refactor.MergeResult;
import org.artec.doma.arcon.refactor.MergeSelection;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.EditPartViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;
import org.eclipse.jface.dialogs.MessageDialog;
import org.eclipse.swt.widgets.Display;

import com.archimatetool.model.IDiagramModelArchimateObject;

/**
 * FEAT_029 - Merge d'Arcons : sous-menu « - refactor » de
 * « (@@) Vince Extension > Local > Local Aspects ».
 *
 * <pre>
 *   Local Aspects
 *   └── - refactor
 *       ├── Merge
 *       │   ├── 0. Compare (diff)...   ← ArconComparison (diff, sans fusion)
 *       │   └── 1. Get distance...     ← MergeDistance (score + MergeRule)
 *       └── 2. Merge
 *           └── 1. Cumulate.           ← MergeResult (fusion source → cible)
 * </pre>
 *
 * Dégrisement : les actions ne sont actives que si la sélection contient exactement
 * 2 diagram-objects dont les éléments sont des Arcons connus de même type
 * ({@link ArcMergeMenuActions#isMergeMenuEnabled(List)}) ; la raison du grisement
 * est posée en info-bulle.
 */
public final class ArcRefactorMenu {

	private static final Logger LOGGER = Logger.getLogger(ArcRefactorMenu.class.getName());

	public static final String REFACTOR_MENU_ID = "refactor.local.menu";
	public static final String MERGE_MENU_ID = "refactor.merge.menu";
	public static final String MERGE2_MENU_ID = "refactor.merge2.menu";

	private ArcRefactorMenu() {
	}

	/**
	 * Construit le sous-menu « - refactor » dans « Local Aspects ».
	 *
	 * @param localAspectsMenu le menu « Local Aspects » courant
	 * @param viewer le viewer de l'éditeur (sélection multi)
	 */
	public static void fill(IMenuManager localAspectsMenu, EditPartViewer viewer) {
		List<Object> selection = selectedDiagramObjects(viewer);
		MergeSelection analysis = ArcMergeMenuActions.analyzeSelection(selection);
		boolean enabled = analysis.isMergeEnabled();
		String reason = analysis.getReason();

		MenuManager refactorMenu = new MenuManager(ArcGenericArchifieds.REFACTOR_SUBMENU, REFACTOR_MENU_ID);
		localAspectsMenu.add(refactorMenu);

		MenuManager mergeMenu = new MenuManager(ArcGenericArchifieds.MERGE_SUBMENU, MERGE_MENU_ID);
		refactorMenu.add(mergeMenu);
		mergeMenu.add(new CompareAction(viewer, selection, enabled, reason));
		mergeMenu.add(new GetDistanceAction(viewer, selection, enabled, reason));

		MenuManager merge2Menu = new MenuManager(ArcGenericArchifieds.MERGE2_SUBMENU, MERGE2_MENU_ID);
		refactorMenu.add(merge2Menu);
		merge2Menu.add(new CumulateAction(viewer, selection, enabled, reason));
	}

	/**
	 * @return les IDiagramModelArchimateObject des edit-parts sélectionnés (sélection multi)
	 */
	static List<Object> selectedDiagramObjects(EditPartViewer viewer) {
		List<Object> out = new ArrayList<>();
		if (viewer == null) {
			return out;
		}
		for (Object selected : viewer.getSelectedEditParts()) {
			if (selected instanceof EditPart) {
				Object model = ((EditPart) selected).getModel();
				if (model instanceof IDiagramModelArchimateObject) {
					out.add(model);
				}
			}
		}
		return out;
	}

	// ==================== actions ====================

	private abstract static class AbstractMergeAction extends Action {
		protected final List<Object> selection;

		AbstractMergeAction(String label, List<Object> selection, boolean enabled, String reason) {
			setText(label);
			this.selection = selection;
			setEnabled(enabled);
			setToolTipText(enabled ? label : reason);
		}

		@Override
		public void run() {
			try {
				String report = doRun(selection);
				LOGGER.info("[FEAT_029] " + getText() + " -> " + report);
				MessageDialog.openInformation(Display.getCurrent().getActiveShell(),
						"FEAT_029 - " + getText(), report);
			} catch (RuntimeException e) {
				LOGGER.warning("[FEAT_029] " + getText() + " en échec : " + e.getMessage());
				MessageDialog.openError(Display.getCurrent().getActiveShell(),
						"FEAT_029 - " + getText(), e.getMessage());
			}
		}

		protected abstract String doRun(List<Object> selection);
	}

	/** « 0. Compare (diff)... » */
	private static class CompareAction extends AbstractMergeAction {
		CompareAction(EditPartViewer viewer, List<Object> selection, boolean enabled, String reason) {
			super(ArcGenericArchifieds.COMPARE_ACTION, selection, enabled, reason);
		}

		@Override
		protected String doRun(List<Object> selection) {
			ArconComparison cmp = ArcMergeMenuActions.runCompare(selection);
			StringBuilder sb = new StringBuilder();
			sb.append("Changements : ").append(cmp.getAllChanges().size()).append('\n');
			cmp.getAllChanges().forEach(c -> sb.append("  - ").append(c).append('\n'));
			return sb.toString();
		}
	}

	/** « 1. Get distance... » */
	private static class GetDistanceAction extends AbstractMergeAction {
		GetDistanceAction(EditPartViewer viewer, List<Object> selection, boolean enabled, String reason) {
			super(ArcGenericArchifieds.GET_DISTANCE_ACTION, selection, enabled, reason);
		}

		@Override
		protected String doRun(List<Object> selection) {
			MergeDistance d = ArcMergeMenuActions.runGetDistance(selection);
			return "Score de distance : " + String.format("%.2f", d.getScore())
					+ "\nRègle de fusion : " + d.getRule().label()
					+ "\nCondition : " + d.getRule().condition()
					+ "\nConflits : " + d.getRule().conflictHandling();
		}
	}

	/** « 2. Merge > 1. Cumulate. » (stratégie par défaut : A_PREVAILS) */
	private static class CumulateAction extends AbstractMergeAction {
		CumulateAction(EditPartViewer viewer, List<Object> selection, boolean enabled, String reason) {
			super(ArcGenericArchifieds.CUMULATE_ACTION, selection, enabled, reason);
		}

		@Override
		protected String doRun(List<Object> selection) {
			MergeResult r = ArcMergeMenuActions.runCumulate(selection, ResolutionStrategy.A_PREVAILS);
			StringBuilder sb = new StringBuilder();
			sb.append("Cible : ").append(r.getTarget() == null ? "?" : r.getTarget().getName())
					.append("\nStratégie : ").append(r.getStrategy().getLabel())
					.append("\nAppliqués : ").append(r.getApplied().size())
					.append("\nConflits : ").append(r.getConflicts().size()).append('\n');
			r.getApplied().forEach(c -> sb.append("  + ").append(c).append('\n'));
			r.getConflicts().forEach(c -> sb.append("  ! ").append(c).append('\n'));
			return sb.toString();
		}
	}
}
