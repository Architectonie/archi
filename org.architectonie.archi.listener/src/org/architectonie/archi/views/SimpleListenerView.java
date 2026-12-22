package org.architectonie.archi.views;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcLogTag;
import org.artec.activators.ArcPluginLogger;
import org.artec.hexa.python.ExaPythonMain;
import org.artec.archi.console.ArcConsoleFilter;
import org.architectonie.archi.views.console.ArcConsoleFilterBar;
import org.architectonie.archi.views.console.ArcConsolePalette;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Button;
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

	// Lot C — filtre par feature/view (conception C-a : logs taggés à la source via ArcLogTag).
	/** Tags (clés de feature) cochés — thread-safe (lu par les threads d'émission, modifié par l'UI). */
	private final Set<String> activeFeatureTags = java.util.concurrent.ConcurrentHashMap.newKeySet();
	/** true si le toggle « Tous » est actif (pas de filtre par feature). */
	private volatile boolean allFeaturesActive = true;
	private Button allFeaturesButton;
	private final Map<String, Button> featureButtons = new LinkedHashMap<>();

	// Lot C (revue LOG-C2) — flux d'origine capturés avant redirection, pour les restaurer au dispose.
	private PrintStream origOut;
	private PrintStream origErr;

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

		// Lot C — panel de toggles par feature/view (au-dessus de la zone de logs)
		createFeatureFilterBar(parent);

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
		// Lot C (revue LOG-C2) : capturer les flux d'origine AVANT redirection pour les restaurer au dispose.
		origOut = System.out;
		origErr = System.err;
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

		// Lot C — pilote de tag à la source : trace d'initialisation taggée FEAT_035.
		ArcPluginLogger.logToView("FEAT_035", "Logger - Artec initialisé — filtre par feature/view actif (lot C)");

		// Exemple de log avec emoji
		logger.warn("2. Bonjour Informatif, depuis la Vue, son logger ! Voici un emoji : 👁.👁");

		// Exemple de sortie standard avec emoji
		System.out.println("3. Bonjour Informatif, depuis la Vue, mais via System.out ! Voici un emoji : 👁.👁");

		ExaPythonMain.main(null);
	}

	private static final DateTimeFormatter LOG_TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

	/**
	 * Lot C — panel de toggles par feature/view, sur une ligne au-dessus de la zone de logs.
	 * « Tous » (actif par défaut) désactive les toggles par feature ; le décocher les active pour
	 * ne montrer que les logs taggés des features cochées (conception C-a, tag à la source).
	 */
	private void createFeatureFilterBar(Composite parent) {
		Composite bar = new Composite(parent, SWT.NONE);
		bar.setLayout(new RowLayout(SWT.HORIZONTAL));
		bar.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));

		allFeaturesButton = new Button(bar, SWT.CHECK);
		allFeaturesButton.setText("Tous");
		allFeaturesButton.setSelection(true);
		allFeaturesButton.setToolTipText("Tous les logs, sans filtre par feature — #FEAT_035");
		allFeaturesButton.addListener(SWT.Selection, e -> {
			allFeaturesActive = allFeaturesButton.getSelection();
			updateFeatureButtonsState();
			rerender();
		});

		// Lot C — filtre dédié « Unfeatured » : lignes NON taggées (sans feature d'origine).
		Button unfeatured = new Button(bar, SWT.CHECK);
		unfeatured.setText("∅ Unfeatured");
		unfeatured.setToolTipText("Lignes sans tag de feature (non taggées à la source) — "
				+ "cocher pour les montrer quand « Tous » est décoché");
		unfeatured.setEnabled(false);
		unfeatured.addListener(SWT.Selection, ev -> {
			if (unfeatured.getSelection()) {
				activeFeatureTags.add(ArcLogTag.UNFEATURED);
			} else {
				activeFeatureTags.remove(ArcLogTag.UNFEATURED);
			}
			rerender();
		});
		featureButtons.put(ArcLogTag.UNFEATURED, unfeatured);

		for (ArtecViewDefinition view : ArtecViewDefinition.values()) {
			String feat = view.getFeature();
			if (feat == null || feat.isBlank()) {
				continue;
			}
			String tag = feat.startsWith("#") ? feat.substring(1) : feat;
			Button b = new Button(bar, SWT.CHECK);
			// Lot C — label synthétique lisible (pas la référence #FEAT_xxx, illisible) ; la
			// référence reste en tooltip pour la traçabilité.
			b.setText(view.getSymbol() + " " + view.shortLabel());
			b.setToolTipText(view.getLabel() + "  (" + feat + ") — ne montrer que les logs taggés " + feat);
			b.setEnabled(false); // grisés tant que « Tous » est actif
			b.addListener(SWT.Selection, ev -> {
				if (b.getSelection()) {
					activeFeatureTags.add(tag);
				} else {
					activeFeatureTags.remove(tag);
				}
				rerender();
			});
			featureButtons.put(tag, b);
		}
	}

	/** Grise/active les toggles par feature selon l'état du toggle « Tous ». */
	private void updateFeatureButtonsState() {
		for (Button b : featureButtons.values()) {
			b.setEnabled(!allFeaturesActive);
		}
	}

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
		if (ArcLogTag.passesFilter(timestamped, allFeaturesActive, activeFeatureTags, currentFilter)) {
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
					if (ArcLogTag.passesFilter(line, allFeaturesActive, activeFeatureTags, currentFilter)) {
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
		// Lot C (revue LOG-C2) : détacher le sink et le widget pour ne pas fuiter vers une vue disposée,
		// et restaurer les flux System.out/err d'origine (redirigés à la création).
		ArcPluginLogger.setViewSink(null);
		ArcPluginLogger.setTextWidget(null);
		if (origOut != null) {
			System.setOut(origOut);
		}
		if (origErr != null) {
			System.setErr(origErr);
		}
		if (palette != null) {
			palette.dispose();
		}
		super.dispose();
	}
}
