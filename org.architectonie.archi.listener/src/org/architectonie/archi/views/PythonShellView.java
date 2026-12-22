package org.architectonie.archi.views;

import java.io.File;
import java.net.URL;

import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Path;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.python.core.Py;
import org.python.core.PyFile;
import org.python.util.PythonInterpreter;

/**
 * View RCP « Python - Artec » — FEAT_031 - Python Shell Integration.
 *
 * Interpréteur <b>Jython embarqué in-process</b> (jar lib/jython-standalone-2.7.4.jar
 * du Bundle-ClassPath), donc même mémoire que le RCP : accès direct aux entités
 * du modèle Archi. Aucun process externe, aucune config jdk.module (Jython est
 * un jar bundle, pas un module JDK).
 *
 * <b>Toggle FEAT_031</b> : la vue ne démarre l'interpréteur que si
 * {@link ArcFeatures#isActive(ArcFeatureId)} {@code FEAT_031_PYTHON_SHELL} est active
 * (défaut true, modifiable via {@code ArcFeatures.setActive}). Si désactivée,
 * la vue affiche un message et ne crée pas l'interpréteur.
 *
 * <b>Robustesse RCP</b> : try/catch + thread daemon ; aucune erreur ne fait
 * échouer le démarrage d'Archi / du plugin.
 *
 * Rollback FEAT_031 : retirer FEAT_031_PYTHON_SHELL de ArcFeatureId, la vue et la
 * commande menu du plugin.xml.
 */
public class PythonShellView extends ViewPart {

	public static final String ID = "org.architectonie.archi.views.PythonShellView";

	private StyledText output;
	private Text input;
	private volatile PythonInterpreter interpreter;
	private volatile boolean failed;

	@Override
	public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
		parent.setLayout(new GridLayout(1, false));

		Label title = new Label(parent, SWT.WRAP);
		title.setText(ArtecViewRegistry.tabLabel(ID)
				+ " — #FEAT_031 — Jython embarqué in-process (accès modèle Archi)");
		title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		output = new StyledText(parent, SWT.BORDER | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL | SWT.READ_ONLY);
		output.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));

		Composite inputBar = new Composite(parent, SWT.NONE);
		inputBar.setLayout(new GridLayout(2, false));
		inputBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		input = new Text(inputBar, SWT.BORDER | SWT.SINGLE);
		input.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		input.setMessage("Code Python (ex: 1+1  ou  import org.soe.reconcile.domain as r)");
		input.addListener(SWT.DefaultSelection, e -> evalInput());

		Button evalButton = new Button(inputBar, SWT.PUSH);
		evalButton.setText("Évaluer");
		evalButton.addListener(SWT.Selection, e -> evalInput());

		// FEAT_031 toggle : ne démarrer que si la feature est active
		if (ArcFeatures.isActive(ArcFeatureId.FEAT_031_PYTHON_SHELL)) {
			output.setText("Démarrage de Jython embarqué (FEAT_031 active)...\n");
			startJython();
		} else {
			output.setText("[FEAT_031 désactivée — Python Shell inactif. "
					+ "Activer via ArcFeatures.setActive(FEAT_031_PYTHON_SHELL, true)]\n");
		}
	}

	/** FEAT_031 : démarre un PythonInterpreter in-process, protégé. */
	private void startJython() {
		Thread t = new Thread(() -> {
			try {
				configureJythonHome();
				System.setProperty("python.import.site", "false");
				interpreter = new PythonInterpreter();
				// Redirige stdout/stderr Python vers un buffer qu'on lit après chaque eval
				interpreter.exec("import sys");
				Display.getDefault().asyncExec(() ->
						output.append("Jython prêt (FEAT_031). Mémoire RCP partagée.\n>>> "));
			} catch (Throwable e) {
				failed = true;
				final String msg = String.valueOf(e);
				Display.getDefault().asyncExec(() ->
						output.append("\n[Jython indisponible — Archi non affecté]\n" + msg + "\n>>> "));
			}
		}, "jython-embedded-daemon"); // FEAT_031
		t.setDaemon(true);
		t.start();
	}

	/** Configure python.home depuis le jar jython du bundle (comme JythonAdapter). */
	private static void configureJythonHome() throws Exception {
		Bundle bundle = FrameworkUtil.getBundle(PythonShellView.class);
		URL jarUrl = FileLocator.find(bundle, new Path("lib/jython-standalone-2.7.4.jar"), null);
		File jarFile = new File(FileLocator.resolve(jarUrl).getPath());
		System.setProperty("python.home", jarFile.getParent());
	}

	/** Évalue le code saisi dans l'interpréteur Jython. */
	private void evalInput() {
		String code = input.getText().trim();
		if (code.isEmpty()) return;
		input.setText("");
		Display.getDefault().asyncExec(() -> output.append(">>> " + code + "\n"));
		if (interpreter == null) {
			Display.getDefault().asyncExec(() -> output.append(
					failed ? "[Jython indisponible]\n>>> " : "[démarrage en cours...]\n>>> "));
			return;
		}
		Thread eval = new Thread(() -> {
			try {
				// Capture stdout via setOut/setErr (API stable Jython 2.7) — jamais null ensuite
				java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
				java.io.PrintStream ps = new java.io.PrintStream(buf, true);
				interpreter.setOut(ps);
				interpreter.setErr(ps);
				try {
					interpreter.exec(code);
				} finally {
					// restaure System.out/err (jamais null → évite NPE "out")
					interpreter.setOut(System.out);
					interpreter.setErr(System.err);
				}
				String result = buf.toString();
				Display.getDefault().asyncExec(() -> {
					output.append(result);
					output.append(">>> ");
				});
			} catch (Throwable e) {
				Display.getDefault().asyncExec(() -> output.append("[erreur] " + e + "\n>>> "));
			}
		}, "jython-eval-daemon"); // FEAT_031
		eval.setDaemon(true);
		eval.start();
	}

	@Override
	public void setFocus() {
		if (input != null) input.setFocus();
	}

	@Override
	public void dispose() {
		try {
			if (interpreter != null) interpreter.close();
		} catch (Throwable ignored) {
			// FEAT_031 rollback-safe
		}
		super.dispose();
	}
}
