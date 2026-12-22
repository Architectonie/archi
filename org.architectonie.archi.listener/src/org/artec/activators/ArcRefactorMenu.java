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
 * FEAT_029 - Merge d'Arcons : sous-menu « o Refatoe o » de
 * « (@@) Vince Extension > Local > Local Aspects ».
 *
 * <pre>
 *   Local Aspects
 *   └── o Refatoe o
 *       ├── Compare (diff)...         ← ArconComparison (diff, sans fusion)
 *       ├── Get distance...           ← MergeDistance (score + MergeRule)
 *       └── Merge
 *           └── Cumulate.             ← MergeResult (fusion source → cible)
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

	private ArcRefactorMenu() {
	}

	/**
	 * Boîte de dialogue forcée au PREMIER PLAN : évite que la popup de fin de merge ne se
	 * retrouve derrière une vue détachée d'Archi ({@code Shell.forceActive()}).
	 *
	 * @param error true = boîte d'erreur, false = information
	 */
	private static void openOnTop(org.eclipse.swt.widgets.Shell parent, String title, String message, boolean error) {
		MessageDialog md = new MessageDialog(parent, title, null, message,
				error ? MessageDialog.ERROR : MessageDialog.INFORMATION,
				new String[] { "OK" }, 0);
		md.setBlockOnOpen(false);
		md.open();
		org.eclipse.swt.widgets.Shell s = md.getShell();
		if (s != null && !s.isDisposed()) {
			s.setMinimized(false);
			s.forceActive(); // au premier plan, même si une autre vue détachée est active
		}
	}

	/**
	 * Construit le sous-menu « o Refatoe o » dans « Local Aspects » : actions en
	 * lecture (Compare, Get distance) directement, fusion sous « Merge > Cumulate. ».
	 *
	 * @param localAspectsMenu le menu « Local Aspects » courant
	 * @param viewer le viewer de l'éditeur (sélection multi)
	 */
	public static void fill(IMenuManager localAspectsMenu, EditPartViewer viewer) {
		List<Object> selection = selectedDiagramObjects(viewer);
		MenuManager refactorMenu = new MenuManager(ArcGenericArchifieds.REFACTOR_SUBMENU, REFACTOR_MENU_ID);
		// Insertion juste APRÈS le menu « ..default-valued properties.. » (et donc avant « as @ Risk @»)
		if (localAspectsMenu.find(ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID) != null) {
			localAspectsMenu.insertAfter(ArcAspectMenus.DEFAULT_VALUED_PROPERTIES_MENU_ID, refactorMenu);
		} else {
			localAspectsMenu.add(refactorMenu);
		}
		fillRefactorMenu(refactorMenu, selection, false);
	}

	/**
	 * Construit le CONTENU du sous-menu « o Refatoe o » (FEAT_029) dans n'importe quel menu :
	 * réutilisé tel quel par le popup « Artec » de la vue Search - Artec (mutualisation).
	 *
	 * @param refactorMenu le menu « o Refatoe o » à remplir (créé par l'appelant)
	 * @param selection    la sélection courante (2 entités)
	 * @param relaxed      true = activation assouplie : exactement 2 entités suffisent (sans
	 *                     exiger des Arcons de même classe de contrôle) — ex. popup Search - Artec
	 */
	public static void fillRefactorMenu(IMenuManager refactorMenu, List<Object> selection, boolean relaxed) {
		MergeSelection analysis = ArcMergeMenuActions.analyzeSelection(selection);
		boolean enabled = relaxed ? analysis.getElements().size() == 2 : analysis.isMergeEnabled();
		String reason = analysis.getReason();

		// Noms de A (source, 1er sélectionné) et B (cible, 2e sélectionné, celle qui reçoit)
		String nameA = "?";
		String nameB = "?";
		if (enabled && analysis.getElements().size() == 2) {
			nameA = analysis.getElements().get(0).getName();
			nameB = analysis.getElements().get(1).getName();
		}
		String pairLabel = enabled ? ("A=«" + nameA + "» → B=«" + nameB + "» (B reçoit)") : reason;

		// Actions en lecture seule, directement sous « o Refatoe o » :
		refactorMenu.add(new CompareAction(selection, enabled, pairLabel));
		refactorMenu.add(new GetDistanceAction(selection, enabled, pairLabel));

		// Action de fusion, sous « Merge » :
		MenuManager mergeMenu = new MenuManager(ArcGenericArchifieds.MERGE_SUBMENU, MERGE_MENU_ID);
		refactorMenu.add(mergeMenu);
		mergeMenu.add(new CumulateAction(selection, enabled, pairLabel, nameA, nameB));

		// ── Ségrégation principale : automatique vs non-automatique ──
		java.util.Set<ResolutionStrategy> autoStrategies =
				enabled ? ArcMergeMenuActions.getAutoMergeStrategies(selection) : java.util.Set.of();
		boolean autoPossible = enabled && ArcMergeMenuActions.isAutoMergePossible(selection);

		// ═══ Section 1 : RÉSOLUTION AUTOMATIQUE (pas de conflit) ═══
		MenuManager autoMenu = new MenuManager(
				"Résolution automatique" + (enabled ? "  [" + pairLabel + "]" : ""),
				"refactor.auto.menu");
		refactorMenu.add(autoMenu);
		if (enabled && autoPossible) {
			// Ordonné par facilité croissante : 1A → 2B → 3I → 4N
			autoMenu.add(new CleanDefaultsAction(selection, true, pairLabel, nameA, nameB));
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"2B", "Auto — résolution par name — " + strategyLabel(strategy, nameA, nameB)));
			}
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"3I", "Auto — 2B + NaturalId — " + strategyLabel(strategy, nameA, nameB)));
			}
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"4N", "Auto — 3I + Namespace — " + strategyLabel(strategy, nameA, nameB)));
			}
		} else {
			autoMenu.add(new CleanDefaultsAction(selection, false,
					"Conflit détecté — voir « Résolutions non-automatiques »", nameA, nameB));
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"2B", "Conflit — voir non-automatique"));
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"3I", "Conflit — voir non-automatique"));
				autoMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"4N", "Conflit — voir non-automatique"));
			}
		}

		// ═══ Section 2 : RÉSOLUTIONS NON-AUTOMATIQUES (arbitrage requis) ═══
		MenuManager manualMenu = new MenuManager(
				"Résolutions non-automatiques (arbitrage)" + (enabled ? "  [" + pairLabel + "]" : ""),
				"refactor.manual.menu");
		refactorMenu.add(manualMenu);
		if (enabled && !autoPossible) {
			manualMenu.add(new CleanDefaultsAction(selection, true, pairLabel, nameA, nameB));
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"2B", "Arbitrage — résolution par name — " + strategyLabel(strategy, nameA, nameB)));
			}
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"3I", "Arbitrage — 2B + NaturalId — " + strategyLabel(strategy, nameA, nameB)));
			}
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, true,
						"4N", "Arbitrage — 3I + Namespace — " + strategyLabel(strategy, nameA, nameB)));
			}
		} else {
			manualMenu.add(new CleanDefaultsAction(selection, false,
					"Pas de conflit — déjà proposé en automatique", nameA, nameB));
			for (ResolutionStrategy strategy : ResolutionStrategy.values()) {
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"2B", autoPossible ? "Déjà proposé en automatique" : reason));
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"3I", autoPossible ? "Déjà proposé en automatique" : reason));
				manualMenu.add(new ImpactCumulateAction(selection, strategy, nameA, nameB, false,
						"4N", autoPossible ? "Déjà proposé en automatique" : reason));
			}
		}

		// ═══ 5T — ID technique Archi : toujours grisé, non toléré, à part ═══
		MenuManager impactTMenu = new MenuManager(
				"5T — ID technique Archi (NON TOLÉRÉ)" + (enabled ? "  [" + pairLabel + "]" : ""),
				"refactor.impact.5T.menu");
		refactorMenu.add(impactTMenu);
		impactTMenu.add(new ForbiddenArchiIdAction(selection, nameA, nameB));
	}

	/** Libellé explicite d'une stratégie avec les noms de A et B. */
	private static String strategyLabel(ResolutionStrategy strategy, String nameA, String nameB) {
		return switch (strategy) {
			case A_PREVAILS -> "A=«" + nameA + "» l'emporte sur B=«" + nameB + "»";
			case B_PREVAILS -> "B=«" + nameB + "» conserve sa valeur (A=«" + nameA + "» ignoré)";
			case MERGE -> "fusion des deux valeurs (A=«" + nameA + "» | B=«" + nameB + "»)";
			case UNRESOLVED -> "laisse le conflit non résolu (A=«" + nameA + "» vs B=«" + nameB + "»)";
			default -> strategy.getLabel();
		};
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
			// Le calcul (diff Javers ArconComparator…) est lancé dans le POOL IRIDIUM — hors thread UI :
			// l'IHM ne se bloque plus pendant le Compare / Get distance. La boîte de résultat est
			// ouverte ensuite sur le thread SWT (Display.asyncExec).
			final Display display = Display.getCurrent();
			org.artec.hexa.iridium.ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
				final String report;
				try {
					report = doRun(selection);
				} catch (RuntimeException e) {
					display.asyncExec(() -> {
						LOGGER.warning("[FEAT_029] " + getText() + " en échec : " + e.getMessage());
						openOnTop(display.getActiveShell(),
								"FEAT_029 - " + getText(), e.getMessage(), true);
					});
					return;
				}
				display.asyncExec(() -> {
					LOGGER.info("[FEAT_029] " + getText() + " -> " + report);
					openOnTop(display.getActiveShell(),
							"FEAT_029 - " + getText(), report, false);
				});
			});
		}

		protected abstract String doRun(List<Object> selection);
	}

	/**
	 * Action de fusion avec étape de confirmation : affiche d'abord un aperçu détaillé
	 * (entité réceptrice, changements prévus, conflits) calculé par dry-run, puis
	 * n'applique la fusion que si l'utilisateur confirme.
	 */
	private abstract static class AbstractConfirmMergeAction extends AbstractMergeAction {
		protected final ResolutionStrategy strategy;
		protected final String impactCode;

		AbstractConfirmMergeAction(String label, List<Object> selection, boolean enabled,
				String reason, ResolutionStrategy strategy, String impactCode) {
			super(label, selection, enabled, reason);
			this.strategy = strategy;
			this.impactCode = impactCode;
		}

		@Override
		public void run() {
			// 1. L'aperçu (dry-run : diff Javers sur les deux Arcons) est calculé dans le POOL IRIDIUM,
			//    hors thread UI — l'IHM ne se bloque plus en attendant la boîte de confirmation.
			final Display display = Display.getCurrent();
			org.artec.hexa.iridium.ArcIridiumManager.getInstance().getExecutorManager().execute(() -> {
				final java.util.List<String[]> raw;
				final MergeResult preview;
				try {
					raw = ArcMergeMenuActions.buildCumulatePreviewRows(selection, strategy);
					preview = ArcMergeMenuActions.previewCumulate(selection, strategy);
				} catch (RuntimeException e) {
					display.asyncExec(() -> {
						LOGGER.warning("[FEAT_029] " + getText() + " en échec (aperçu) : " + e.getMessage());
						openOnTop(display.getActiveShell(),
								"FEAT_029 - " + getText(), e.getMessage(), true);
					});
					return;
				}
				display.asyncExec(() -> {
					try {
						// 2. Boîte de confirmation sur le thread UI, avec l'aperçu précalculé
						java.util.List<org.artec.activators.FusionConfirmDialog.Row> rows = new java.util.ArrayList<>();
						for (String[] r : raw) {
							// r = [applied, champ, avant, après, résultat, note]
							rows.add(new org.artec.activators.FusionConfirmDialog.Row(
									Boolean.parseBoolean(r[0]), r[1], r[2], r[3],
									r.length > 4 ? r[4] : r[3],
									r.length > 5 ? r[5] : ""));
						}
						MergeSelection ms = ArcMergeMenuActions.analyzeSelection(selection);
						String nameA = ms.getElements().size() > 0 ? ms.getElements().get(0).getName() : "?";
						String nameB = ms.getElements().size() > 1 ? ms.getElements().get(1).getName() : "?";
						boolean confirmed = org.artec.activators.FusionConfirmDialog.open(
								display.getActiveShell(),
								"FEAT_029 - Confirmation de fusion (" + impactCode + ")",
								nameA, nameB, strategy.getLabel(), rows);
						if (!confirmed) {
							LOGGER.info("[FEAT_029] Fusion annulée par l'utilisateur : " + getText());
							return;
						}
						// 3. Application réelle APRÈS confirmation, sur le thread UI (modification du
						//    modèle EMF + notifications), en réutilisant l'aperçu précalculé (pas de
						//    second diff Javers).
						String report = doApply(selection, preview);
						LOGGER.info("[FEAT_029] " + getText() + " -> " + report);
						openOnTop(display.getActiveShell(),
								"FEAT_029 - Fusion appliquée", report, false);
					} catch (RuntimeException e) {
						LOGGER.warning("[FEAT_029] " + getText() + " en échec : " + e.getMessage());
						openOnTop(display.getActiveShell(),
								"FEAT_029 - " + getText(), e.getMessage(), true);
					}
				});
			});
		}

		@Override
		protected String doRun(List<Object> selection) {
			return "(voir doApply)"; // non utilisé : le run() confirm passe par doApply avec l'aperçu
		}

		/** Application réelle de la fusion sur le thread UI, avec l'aperçu précalculé (pool Iridium). */
		protected abstract String doApply(List<Object> selection, MergeResult preview);
	}

	/** « 0. Compare (diff)... » */
	private static class CompareAction extends AbstractMergeAction {
		CompareAction(List<Object> selection, boolean enabled, String reason) {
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
		GetDistanceAction(List<Object> selection, boolean enabled, String reason) {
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

	/** « 2. Merge > 1. Cumulate. » (stratégie par défaut : A_PREVAILS = la source gagne) — avec confirmation */
	private static class CumulateAction extends AbstractConfirmMergeAction {
		CumulateAction(List<Object> selection, boolean enabled, String reason, String nameA, String nameB) {
			super(ArcGenericArchifieds.CUMULATE_ACTION
					+ (enabled ? "  [A=«" + nameA + "» → B=«" + nameB + "”]" : ""),
					selection, enabled, reason, ResolutionStrategy.A_PREVAILS, "3I");
		}

		@Override
		protected String doApply(List<Object> selection, MergeResult preview) {
			MergeResult r = ArcMergeMenuActions.runCumulate(selection, ResolutionStrategy.A_PREVAILS, preview);
			StringBuilder sb = new StringBuilder();
			sb.append("Cible (B, réceptrice) : ").append(r.getTarget() == null ? "?" : r.getTarget().getName())
					.append("\nStratégie : A_PREVAILS (A=«").append(r.getTarget() != null ? "" : "")
					.append("» l'emporte)\nAppliqués : ").append(r.getApplied().size())
					.append("\nConflits : ").append(r.getConflicts().size()).append('\n');
			r.getApplied().forEach(c -> sb.append("  + ").append(c).append('\n'));
			r.getConflicts().forEach(c -> sb.append("  ! ").append(c).append('\n'));
			return sb.toString();
		}
	}

	/** Cumulate avec code d'impact (2B/3I/4N) — avec confirmation avant fusion. */
	private static class ImpactCumulateAction extends AbstractConfirmMergeAction {
		ImpactCumulateAction(List<Object> selection, ResolutionStrategy strategy,
				String nameA, String nameB, boolean enabled, String impactCode, String reason) {
			super(impactCode + " — Cumulate — " + strategyLabel(strategy, nameA, nameB),
					selection, enabled, reason, strategy, impactCode);
		}

		@Override
		protected String doApply(List<Object> selection, MergeResult preview) {
			MergeResult r = ArcMergeMenuActions.runCumulate(selection, strategy, preview);
			StringBuilder sb = new StringBuilder();
			sb.append("Cible (B, réceptrice) : ").append(r.getTarget() == null ? "?" : r.getTarget().getName())
					.append("\nStratégie : ").append(strategy.getLabel())
					.append("\nAppliqués : ").append(r.getApplied().size())
					.append("\nConflits : ").append(r.getConflicts().size()).append('\n');
			r.getApplied().forEach(c -> sb.append("  + ").append(c).append('\n'));
			r.getConflicts().forEach(c -> sb.append("  ! ").append(c).append('\n'));
			return sb.toString();
		}
	}

	/** « 1A - Clean » : supprime les properties par défaut de la cible (impact superficiel, 1A). */
	private static class CleanDefaultsAction extends AbstractMergeAction {
		private final String nameA;
		private final String nameB;

		CleanDefaultsAction(List<Object> selection, boolean enabled, String reason, String nameA, String nameB) {
			super("1A — Clean properties par défaut  [B=«" + nameB + "»]", selection, enabled,
					reason + " — Clean superficiel (1A), aucune clé d'identité perturbée");
			this.nameA = nameA;
			this.nameB = nameB;
		}

		@Override
		public void run() {
			try {
				boolean confirmed = MessageDialog.openConfirm(
						Display.getCurrent().getActiveShell(),
						"FEAT_029 - Confirmation clean (1A)",
						"Supprimer de B=«" + nameB + "» les properties dont la valeur = valeur par défaut ?\n"
						+ "(impact 1A — aucune perturbation de clé d'identité)");
				if (!confirmed) {
					return;
				}
				int cleaned = ArcMergeMenuActions.runCleanDefaults(selection);
				openOnTop(Display.getCurrent().getActiveShell(),
						"FEAT_029 - Clean 1A", cleaned + " property(ies) par défaut supprimée(s) de B=«" + nameB + "».", false);
			} catch (RuntimeException e) {
				openOnTop(Display.getCurrent().getActiveShell(),
						"FEAT_029 - Clean 1A", e.getMessage(), true);
			}
		}

		@Override
		protected String doRun(List<Object> selection) {
			return ArcMergeMenuActions.runCleanDefaults(selection) + " property(s) nettoyée(s).";
		}
	}

	/** « 5T - ID technique Archi » : toujours grisé, non toléré. */
	private static class ForbiddenArchiIdAction extends Action {
		ForbiddenArchiIdAction(List<Object> selection, String nameA, String nameB) {
			setText("5T — Fusion par ID technique Archi (UUID interne)  [A=«" + nameA + "» → B=«" + nameB + "»]");
			setEnabled(false); // toujours grisé
			setToolTipText("5T — ID interne Archi (UUID EMF) : NON TOLÉRÉ pour le moment. "
					+ "Peut perturber la clé technique d'Archi lui-même.");
		}

		@Override
		public void run() {
			// jamais exécuté (grisé)
		}
	}
}
