package org.architectonie.archi.views;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.hexa.python.ExaPythonMain;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

public class SimpleListenerView extends ViewPart implements IArtecViewPart {

	private static Log logger = ArcPluginLogger.getLogger(SimpleListenerView.class);
	private Text text;

	@Override
	public void createPartControl(Composite parent) {
		parent.setLayout(new FillLayout());
		text = new Text(parent, SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL | SWT.BORDER);

		// Configurer le logger pour rediriger les logs vers la vue
		ArcPluginLogger.setTextWidget(text);
		ArcPluginLogger.start(null);

		// Rediriger System.out et System.err vers la vue
		ViewOutputStream outputStream = new ViewOutputStream(text);
		PrintStream printStream = new PrintStream(outputStream, true, StandardCharsets.UTF_8);
		System.setOut(printStream);
		System.setErr(printStream);

		// Exemple de log avec emoji
		logger.warn("2. Bonjour Informatif, depuis la Vue, son logger ! Voici un emoji : 👁.👁");

		// Exemple de sortie standard avec emoji
		System.out.println("3. Bonjour Informatif, depuis la Vue, mais via System.out ! Voici un emoji : 👁.👁");

		ExaPythonMain.main(null);
	}

	@Override
	public void setFocus() {
		text.setFocus();
	}
}
