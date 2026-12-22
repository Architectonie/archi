package org.architectonie.archi.views.jshell.evolv;

import java.io.File;
import java.net.URL;
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * FEAT_030.1 — Construction du classpath des snippets JShell.
 *
 * <p>Le JShell embarqué (exécution « local ») charge les classes des snippets via un classloader
 * bâti à partir de l'option {@code -classpath} : sans cela, les classes des bundles OSGi
 * (dont {@link ModelBindings} et les API Archi) sont invisibles et les snippets sont rejetés.
 *
 * <p>Principe : pour chaque classe « ancre », on retrouve la racine de chargement
 * (répertoire {@code bin/} en lancement PDE, ou le jar du bundle en lancement produit)
 * via {@code Class.getResource}, puis on l'ajoute au classpath.
 * Classe volontairement indépendante de SWT.
 */
public final class SnippetClasspath {

    private SnippetClasspath() {
    }

    /**
     * @return le classpath complet pour la vue « JShell (Evolv.) » : bundle courant (ModelBindings),
     *         modèle Archi, éditeur, EMF, UI workbench et fat jar artec-archi (features).
     */
    public static String forEvolv() {
        return build(
                SnippetClasspath.class,                                          // bundle listener (bin/ ou jar)
                com.archimatetool.model.IArchimateModel.class,                   // com.archimatetool.model
                com.archimatetool.editor.model.IEditorModelManager.class,        // com.archimatetool.editor
                org.eclipse.emf.ecore.EObject.class,                             // EMF ecore
                org.eclipse.emf.common.notify.Notifier.class,                    // EMF common (dépendance d'ecore)
                org.eclipse.ui.PlatformUI.class,                                 // workbench UI
                org.eclipse.ui.IWorkbench.class,                                 // org.eclipse.ui
                org.eclipse.core.runtime.IAdaptable.class,                       // equinox common
                org.eclipse.swt.widgets.Display.class,                           // SWT (utile pour les snippets)
                org.artec.archi.model.feature.ArcFeatureId.class                 // fat jar artec-archi
        );
    }

    /**
     * Construit un classpath (séparateur {@link File#pathSeparator}) à partir des racines
     * de chargement des classes d'ancrage données.
     */
    public static String build(Class<?>... anchorClasses) {
        Set<String> entries = new LinkedHashSet<>();
        if (anchorClasses != null) {
            for (Class<?> anchor : anchorClasses) {
                addClassRootOf(anchor, entries);
                addBundleClasspathOf(anchor, entries);
            }
        }
        return String.join(File.pathSeparator, entries);
    }

    /** Ajoute la racine de chargement (dossier ou jar) d'où la classe a été chargée. */
    private static void addClassRootOf(Class<?> cls, Set<String> entries) {
        if (cls == null) {
            return;
        }
        try {
            String suffix = cls.getName().replace('.', '/') + ".class";
            URL url = cls.getResource(cls.getSimpleName() + ".class");
            if (url == null) {
                return;
            }
            // En OSGi, l'URL peut être bundleentry://... (jar imbriqué dans un bundle) :
            // FileLocator.resolve la convertit en URL file: réelle (jar extrait du cache OSGi).
            try {
                url = org.eclipse.core.runtime.FileLocator.resolve(url);
            } catch (Throwable ignored) {
                // si FileLocator indisponible, on tente telle quelle
            }
            String s = url.toString();
            if (!s.endsWith(suffix)) {
                return;
            }
            String root = s.substring(0, s.length() - suffix.length());
            if (root.startsWith("jar:")) {
                // jar:file:/chemin/bundle.jar!/ -> /chemin/bundle.jar
                int bang = root.indexOf("!/");
                if (bang < 0) {
                    return;
                }
                root = root.substring("jar:".length(), bang);
            }
            if (root.startsWith("file:")) {
                entries.add(new File(new java.net.URI(root)).getAbsolutePath());
            }
        } catch (Throwable ignored) {
            // une ancre indisponible ne doit pas empêcher le démarrage
        }
    }

    /**
     * Repli : ajoute les entrées Bundle-ClassPath du bundle OSGi de la classe d'ancrage
     * (résolues en URL file: via FileLocator), utile quand l'URL de ressource est exotique.
     */
    private static void addBundleClasspathOf(Class<?> cls, Set<String> entries) {
        try {
            org.osgi.framework.Bundle bundle = org.osgi.framework.FrameworkUtil.getBundle(cls);
            if (bundle == null) {
                return;
            }
            String cpHeader = bundle.getHeaders().get("Bundle-ClassPath");
            if (cpHeader == null || cpHeader.isBlank()) {
                cpHeader = ".";
            }
            for (String entry : cpHeader.split(",")) {
                entry = entry.trim();
                if (entry.isEmpty()) {
                    continue;
                }
                URL url = bundle.getEntry(entry);
                if (url == null) {
                    continue;
                }
                try {
                    url = org.eclipse.core.runtime.FileLocator.resolve(url);
                } catch (Throwable ignored) {
                }
                String s = url.toString();
                if (s.startsWith("file:")) {
                    entries.add(new File(new java.net.URI(s)).getAbsolutePath());
                }
            }
        } catch (Throwable ignored) {
            // idem
        }
    }
}
