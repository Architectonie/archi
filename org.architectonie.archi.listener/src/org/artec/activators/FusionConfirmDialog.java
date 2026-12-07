package org.artec.activators;

import java.util.List;

import org.eclipse.jface.dialogs.Dialog;
import org.eclipse.jface.viewers.ArrayContentProvider;
import org.eclipse.jface.viewers.ColumnLabelProvider;
import org.eclipse.jface.viewers.TableViewer;
import org.eclipse.jface.viewers.TableViewerColumn;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Table;
import org.eclipse.swt.widgets.TableItem;

/**
 * Boîte de confirmation de fusion (FEAT_029) — présentation intuitive :
 *
 * <pre>
 *  Fusion :  «A»  ──►  «B»  (B reçoit)   |   Règle : A_PREVAILS
 *  ┌───┬────────────┬─────────────┬─────────────┬────────────────┬─────────────┐
 *  │   │ Champ      │ Avant (B)   │ Après       │ Résultat réel  │ Note        │
 *  ├───┼────────────┼─────────────┼─────────────┼────────────────┼─────────────┤
 *  │ ✔ │ name       │ Risque Cible│ Risque Source│ Risque Source │ A gagne     │  ← fond vert clair
 *  │ ✘ │ @risk.Level│ LOW         │ LOW         │ LOW (non résolu)│ conflit    │  ← fond rouge clair
 *  └───┴────────────┴─────────────┴─────────────┴────────────────┴─────────────┘
 * </pre>
 *
 * Les conflits non résolus apparaissent en fond rouge clair avec texte foncé (lisible),
 * les appliqués en fond vert clair.
 */
public class FusionConfirmDialog extends Dialog {

	/** Ligne du tableau. */
	public static class Row {
		public final boolean applied;
		public final String field;
		public final String before;
		public final String after;
		public final String result;  // vrai résultat final
		public final String note;

		public Row(boolean applied, String field, String before, String after, String result, String note) {
			this.applied = applied;
			this.field = field;
			this.before = before;
			this.after = after;
			this.result = result;
			this.note = note;
		}
	}

	private final String title;
	private final String nameA;
	private final String nameB;
	private final String strategyLabel;
	private final List<Row> rows;
	private boolean confirmed = false;

	public FusionConfirmDialog(Shell parent, String title,
			String nameA, String nameB, String strategyLabel, List<Row> rows) {
		super(parent);
		this.title = title;
		this.nameA = nameA;
		this.nameB = nameB;
		this.strategyLabel = strategyLabel;
		this.rows = rows;
		setShellStyle(getShellStyle() | SWT.RESIZE | SWT.MAX);
	}

	@Override
	protected void configureShell(Shell shell) {
		super.configureShell(shell);
		shell.setText(title);
		shell.setSize(860, 500);
	}

	@Override
	protected Control createDialogArea(Composite parent) {
		Composite area = (Composite) super.createDialogArea(parent);
		Composite c = new Composite(area, SWT.NONE);
		c.setLayout(new GridLayout(1, false));
		c.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Label header = new Label(c, SWT.WRAP | SWT.CENTER);
		header.setText("Fusion :  «" + nameA + "»  ──►  «" + nameB + "»   (B reçoit les modifications)\n"
				+ "Règle de conflit : " + strategyLabel);
		header.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		Display display = Display.getCurrent();
		Color bgGreen = new Color(display, 225, 245, 225);   // vert très clair
		Color bgRed = new Color(display, 250, 215, 215);     // rouge très clair
		Color fgDark = display.getSystemColor(SWT.COLOR_DARK_GRAY);

		TableViewer viewer = new TableViewer(c,
				SWT.BORDER | SWT.FULL_SELECTION | SWT.V_SCROLL | SWT.H_SCROLL);
		Table table = viewer.getTable();
		table.setHeaderVisible(true);
		table.setLinesVisible(true);
		table.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		createColumn(viewer, "", 36, r -> r.applied ? "✔" : "✘");
		createColumn(viewer, "Champ", 170, r -> r.field);
		createColumn(viewer, "Avant (B)", 170, r -> r.before);
		createColumn(viewer, "Après", 170, r -> r.after);
		createColumn(viewer, "Résultat réel", 190, r -> r.result);
		createColumn(viewer, "Note", 160, r -> r.note);

		viewer.setContentProvider(ArrayContentProvider.getInstance());
		viewer.setInput(rows);

		// Coloration : fond clair + texte foncé (lisible sur gris)
		for (TableItem item : table.getItems()) {
			Row r = (Row) item.getData();
			item.setBackground(r.applied ? bgGreen : bgRed);
			item.setForeground(fgDark);
		}

		return area;
	}

	private void createColumn(TableViewer viewer, String text, int width,
			java.util.function.Function<Row, String> label) {
		TableViewerColumn col = new TableViewerColumn(viewer, SWT.NONE);
		col.getColumn().setText(text);
		col.getColumn().setWidth(width);
		col.getColumn().setResizable(true);
		col.setLabelProvider(new ColumnLabelProvider() {
			@Override public String getText(Object e) { return label.apply((Row) e); }
		});
	}

	@Override
	protected Control createButtonBar(Composite parent) {
		Composite bar = new Composite(parent, SWT.NONE);
		bar.setLayout(new GridLayout(2, false));
		bar.setLayoutData(new GridData(SWT.END, SWT.CENTER, true, false));
		Button ok = new Button(bar, SWT.PUSH);
		ok.setText("Confirmer la fusion");
		ok.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, false, false));
		ok.addListener(SWT.Selection, e -> { confirmed = true; close(); });
		Button cancel = new Button(bar, SWT.PUSH);
		cancel.setText("Annuler");
		cancel.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, false, false));
		cancel.addListener(SWT.Selection, e -> close());
		return bar;
	}

	public boolean isConfirmed() { return confirmed; }

	public static boolean open(Shell parent, String title,
			String nameA, String nameB, String strategyLabel, List<Row> rows) {
		FusionConfirmDialog d = new FusionConfirmDialog(parent, title, nameA, nameB, strategyLabel, rows);
		return d.open() == OK && d.isConfirmed();
	}
}
