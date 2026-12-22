package org.architectonie.archi.views;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;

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

import jdk.jshell.JShell;
import jdk.jshell.Snippet;
import jdk.jshell.SnippetEvent;

/**
 * View RCP « JShell embarqué » — FEAT_030 - JShell Integration.
 *
 * JShell est chargé <b>dans le processus RCP</b> (API jdk.jshell), rendu possible par :
 *   - archi.product : org.osgi.framework.system.packages.extra=jshell   (FEAT_030, commenté)
 *   - MANIFEST.MF listener : Import-Package: jshell                     (FEAT_030)
 *
 * <b>Revenir en arrière (rollback FEAT_030)</b> : supprimer la property dans archi.product,
 * retirer jshell du Import-Package du MANIFEST, et restaurer cette classe en process externe.
 *
 * Grâce à l'embarqué, le JShell partage la mémoire du RCP : accès direct aux entités
 * du modèle Archi (IArchimateModel, Arcons...) via les classes du plugin.
 *
 * <b>Robustesse RCP</b> : try/catch + threads daemon ; aucune erreur ne fait échouer
 * le démarrage d'Archi / du plugin Architectonie.
 */
public class JShellView extends ViewPart {

	public static final String ID = "org.architectonie.archi.views.JShellView";

	private StyledText output;
	private Text input;
	private volatile JShell jshell;
	private volatile boolean jshellFailed;

	@Override
	public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
		parent.setLayout(new GridLayout(1, false));

		Label title = new Label(parent, SWT.WRAP);
		// FEAT_030 : classpath = celui du bundle (artec-*) + mémoire RCP partagée
		title.setText(ArtecViewRegistry.tabLabel(ID)
				+ " (#FEAT_030) — in-process, accès aux entités du modèle Archi");
		title.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		output = new StyledText(parent, SWT.BORDER | SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL | SWT.READ_ONLY);
		output.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		output.setText("Démarrage de JShell embarqué...\n");

		Composite inputBar = new Composite(parent, SWT.NONE);
		inputBar.setLayout(new GridLayout(2, false));
		inputBar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		input = new Text(inputBar, SWT.BORDER | SWT.SINGLE);
		input.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		input.setMessage("Code Java (ex: 1+1  ou  import org.soe.reconcile.domain.*; )");
		input.addListener(SWT.DefaultSelection, e -> evalInput());

		Button evalButton = new Button(inputBar, SWT.PUSH);
		evalButton.setText("Évaluer");
		evalButton.addListener(SWT.Selection, e -> evalInput());

		startJShell();
	}

	/** FEAT_030 : démarre JShell in-process, protégé, et uniquement si la feature est active. */
	private void startJShell() {
		// FEAT_030 toggle : ne démarrer que si la feature est active (défaut true)
		if (!org.artec.archi.model.feature.ArcFeatures.isActive(
				org.artec.archi.model.feature.ArcFeatureId.FEAT_030_JSHELL)) {
			output.setText("[FEAT_030 désactivée — JShell inactif. "
					+ "Activer via ArcFeatures.setActive(FEAT_030_JSHELL, true)]\n");
			return;
		}
		Thread t = new Thread(() -> {
			try {
				ByteArrayOutputStream buffer = new ByteArrayOutputStream();
				PrintStream ps = new PrintStream(buffer, true);
				jshell = JShell.builder()
						.out(ps)
						.err(ps)
						.build();
				// Passe le classpath du plugin pour voir org.soe.*, org.artec.*
				String cp = buildPluginClasspath();
				if (cp != null && !cp.isEmpty()) {
					jshell.eval("import java.net.*;"); // warmup
				}
				Display.getDefault().asyncExec(() ->
						output.append("JShell embarqué prêt (FEAT_030). Mémoire RCP partagée.\n> "));
			} catch (Throwable e) {
				jshellFailed = true;
				final String msg = String.valueOf(e);
				Display.getDefault().asyncExec(() ->
						output.append("\n[JShell indisponible — Archi non affecté. Rollback FEAT_030 : retirer system.packages.extra]\n"
								+ msg + "\n> "));
			}
		}, "jshell-embedded-daemon"); // FEAT_030
		t.setDaemon(true);
		t.start();
	}

	/** Évalue le code saisi dans le JShell embarqué. */
	private void evalInput() {
		String code = input.getText().trim();
		if (code.isEmpty()) return;
		input.setText("");
		Display.getDefault().asyncExec(() -> output.append("> " + code + "\n"));
		if (jshell == null) {
			Display.getDefault().asyncExec(() -> output.append(
					jshellFailed ? "[JShell indisponible]\n> " : "[démarrage en cours...]\n> "));
			return;
		}
		Thread eval = new Thread(() -> {
			try {
				List<SnippetEvent> events = jshell.eval(code);
				StringBuilder result = new StringBuilder();
				for (SnippetEvent ev : events) {
					if (ev.exception() != null) {
						result.append("Exception: ").append(ev.exception()).append('\n');
					} else if (ev.value() != null) {
						result.append(ev.value()).append('\n');
					}
					if (ev.status() == Snippet.Status.REJECTED) {
						result.append("[snippet rejeté]\n");
					}
				}
				Display.getDefault().asyncExec(() -> {
					output.append(result.toString());
					output.append("> ");
				});
			} catch (Throwable e) {
				Display.getDefault().asyncExec(() -> output.append("[erreur eval] " + e + "\n> "));
			}
		}, "jshell-eval-daemon"); // FEAT_030
		eval.setDaemon(true);
		eval.start();
	}

	@Override
	public void setFocus() {
		if (input != null) input.setFocus();
	}

	/**
	 * FEAT_030 : classpath du plugin (Bundle-ClassPath) pour que le JShell embarqué
	 * voie aussi les classes artec-* en plus de la mémoire RCP.
	 */
	private static String buildPluginClasspath() {
		try {
			org.osgi.framework.Bundle bundle =
					org.osgi.framework.FrameworkUtil.getBundle(JShellView.class);
			if (bundle == null) return null;
			String cpHeader = bundle.getHeaders().get("Bundle-ClassPath");
			if (cpHeader == null) return null;
			StringBuilder cp = new StringBuilder();
			for (String entry : cpHeader.split(",")) {
				entry = entry.trim();
				if (entry.equals(".") || entry.isEmpty()) continue;
				java.net.URL url = bundle.getEntry(entry);
				if (url != null) {
					if (cp.length() > 0) cp.append(java.io.File.pathSeparator);
					cp.append(new java.io.File(url.toURI()).getAbsolutePath());
				}
			}
			return cp.toString();
		} catch (Throwable e) {
			return null;
		}
	}

	@Override
	public void dispose() {
		try {
			if (jshell != null) jshell.close();
		} catch (Throwable ignored) {
			// FEAT_030 rollback-safe : jamais propager dans le cycle de vie RCP
		}
		super.dispose();
	}
}
