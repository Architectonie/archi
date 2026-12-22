package org.architectonie.archi.views;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.hexa.python.ExaPythonMain;
import org.artec.archi.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Text;
import org.eclipse.ui.part.ViewPart;

/**
 * Vue « Logger - Artec » — Concept « ArcConsole » (org.architectonie.archi.views.console) :
 * même ergonomie que la vue « MCP - Artec » — barre de filtre {@link ArcConsoleFilterBar}
 * (placeholder how-to, Entrée = Filtrer, « × » clean, historique ↑/↓, debounce 800 ms,
 * liseré au focus) + filtrage combiné {@link ArcConsoleFilter} (termes séparés par
 * espaces, AND, casse ignorée) + palette de couleurs partagée {@link ArcConsolePalette}.
 */
public class SimpleListenerView extends ViewPart implements IArtecViewPart {

	public static final String ID = "org.architectonie.archi.views.SimpleListenerView";

	private static Log logger = ArcPluginLogger.getLogger(SimpleListenerView.class);
	private Text text;
	private ArcConsolePalette palette;
	private ArcConsoleFilterBar filterBar;
	private final List<String> allLines = Collections.synchronizedList(new ArrayList<>());
	private volatile String currentFilter = "";

	@Override
	public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
		parent.setLayout(new GridLayout(1, false));

		// Concept « ArcConsole » : palette + barre de filtre partagées
		palette = new ArcConsolePalette(parent);
		filterBar = new ArcConsoleFilterBar(parent, palette, f -> {
			currentFilter = f == null ? "" : f.toLowerCase();
			rerender();
		}, "Filtrer les logs: termes séparés par des espaces (AND) — ↑/↓ = historique");

		text = new Text(parent, SWT.MULTI | SWT.V_SCROLL | SWT.H_SCROLL | SWT.BORDER);
		text.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
		// Concept « ArcConsole » : Ctrl+F = recherche (presse-papiers ou saisie dans le filtre)
		text.addListener(SWT.KeyDown, e -> {
			if ((e.stateMask & SWT.CTRL) != 0 && (e.keyCode == 'f' || e.keyCode == 'F')) {
				e.doit = false;
				filterBar.focusAndSearchFromClipboard();
			}
		});

		// Configurer le logger pour rediriger les logs vers la vue
		ArcPluginLogger.setTextWidget(text);
		// Sink « ArcConsole » : les ArcPluginLogger.logToView(...) alimentent le buffer filtrable de cette vue
		ArcPluginLogger.setViewSink(this::onLine);

		// Rediriger System.out et System.err vers la vue (avec filtrage via lineListener)
		ViewOutputStream outputStream = new ViewOutputStream(text);
		outputStream.setLineListener(this::onLine);
		PrintStream printStream = new PrintStream(outputStream, true, StandardCharsets.UTF_8);
		System.setOut(printStream);
		System.setErr(printStream);

		// Rejouer les lignes capturées depuis le démarrage du plugin (avant l'ouverture de cette vue)
		for (String early : ArcPluginLogger.drainEarlyLines()) {
			onLine(early);
		}
		ArcPluginLogger.start(null);

		// Exemple de log avec emoji
		logger.warn("2. Bonjour Informatif, depuis la Vue, son logger ! Voici un emoji : 👁.👁");

		// Exemple de sortie standard avec emoji
		System.out.println("3. Bonjour Informatif, depuis la Vue, mais via System.out ! Voici un emoji : 👁.👁");

		ExaPythonMain.main(null);
	}

	private static final DateTimeFormatter LOG_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

	/** Lot 4H.1 (R2) — détecte une ligne déjà horodatée à la source (early lines) pour ne pas re-préfixer. */
	private static final java.util.regex.Pattern ALREADY_TIMESTAMPED =
			java.util.regex.Pattern.compile("^\\d{2}:\\d{2}:\\d{2} ");

	/**
	 * Lot 4H — Préfixe un bloc de log avec l'heure {@code HH:mm:ss} ; les lignes de
	 * continuation (après un {@code \n} ou {@code \r\n}) sont indentées du MÊME espace pour
	 * aligner le texte sous le message (pas sous l'heure). Statique et pure : testable headless.
	 *
	 * <p>Lot 4H.1 (revue) : gère {@code \r\n} Windows (R3) ; {@code time} ne doit pas être null
	 * (contrat documenté — NPE sinon, jamais appelé ainsi en pratique).</p>
	 *
	 * @param block le message (peut contenir des {@code \n}/{@code \r\n} pour un multi-lignes)
	 * @param time  l'heure de réception (non null)
	 * @return le bloc préfixé, ou null si block est null
	 */
	static String prefixWithTimestamp(String block, LocalTime time) {
		if (block == null) {
			return null;
		}
		String prefix = LOG_TIME_FORMAT.format(time) + " ";
		String indent = " ".repeat(prefix.length());
		// R3 : split sur \n ou \r\n (Windows) — le \r est consommé par le split.
		String[] parts = block.split("\\r?\\n", -1);
		StringBuilder sb = new StringBuilder(prefix).append(parts[0]);
		for (int i = 1; i < parts.length; i++) {
			sb.append('\n');
			if (!parts[i].isEmpty()) {
				sb.append(indent).append(parts[i]);
			}
		}
		return sb.toString();
	}

	/** Ajoute une ligne au buffer ; ne l'affiche que si elle passe le filtre courant. */
	private void onLine(String line) {
		// R4 (revue 4H.1) : ignorer null (ex. logToView(null)) plutôt que stocker/afficher « null ».
		if (line == null) {
			return;
		}
		// Lot 4H : préfixe heure HH:mm:ss + indent des lignes de continuation (blocs préservés).
		// R2 (4H.1) : les early lines sont déjà horodatées à l'ÉMISSION par ArcPluginLogger —
		// on ne les re-horodate pas (sinon elles prendraient l'heure d'ouverture de la vue).
		String timestamped = ALREADY_TIMESTAMPED.matcher(line).find()
				? line
				: prefixWithTimestamp(line, LocalTime.now());
		allLines.add(timestamped);
		if (ArcConsoleFilter.matches(timestamped, currentFilter)) {
			Display display = Display.getDefault();
			if (display != null && !display.isDisposed()) {
				display.asyncExec(() -> {
					if (text != null && !text.isDisposed()) {
						text.append(timestamped + "\n");
					}
				});
			}
		}
	}

	/** Ré-affiche tout le buffer à travers le filtre courant (filtrage combiné AND). */
	private void rerender() {
		Display display = Display.getDefault();
		if (display == null || display.isDisposed()) {
			return;
		}
		display.asyncExec(() -> {
			if (text == null || text.isDisposed()) {
				return;
			}
			StringBuilder sb = new StringBuilder();
			synchronized (allLines) {
				for (String line : allLines) {
					if (ArcConsoleFilter.matches(line, currentFilter)) {
						sb.append(line).append('\n');
					}
				}
			}
			text.setText(sb.toString());
		});
	}

	@Override
	public void setFocus() {
		text.setFocus();
	}

	@Override
	public void dispose() {
		if (palette != null) {
			palette.dispose();
		}
		super.dispose();
	}
}
