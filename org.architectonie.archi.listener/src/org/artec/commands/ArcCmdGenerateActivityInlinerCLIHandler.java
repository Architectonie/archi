package org.artec.commands;

import org.apache.commons.logging.Log;
import org.architectonie.archi.proprio.commander.MyCustomUserPropertiesSection;
import org.artec.activators.ArcPluginLogger;
import org.artec.editor.commands.ArcAbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Platform;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;


import java.io.File;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;

/**
 * FEAT_009_1.1 - Envoyer la commande CLI ActivityInliner avec classpath au terminal local.
 * FEAT_009_1.1 - Mettre à dispo le CLI d'Activité au travers de la Console de Archi-Coop.
 * 
 * Gère à la fois le mode RCP Eclipse et le mode standalone.
 * En mode RCP, ajoute /target/classes/ au classpath.
 */
public class ArcCmdGenerateActivityInlinerCLIHandler extends ArcAbstractHandler {

    static Log LOGGER = ArcPluginLogger.getLogger(ArcCmdGenerateActivityInlinerCLIHandler.class);

    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        try {
            LOGGER.info("Shortcut: Ctrl+Shift+S exécuté pour ActivityInlinerCLI!");

            String command = buildFullJavaCommand();
            MyCustomUserPropertiesSection.sendTextToTerminal(command);
            LOGGER.info("Commande envoyée au terminal: " + command);

            return command;
        } catch (Exception e) {
            LOGGER.error("Erreur dans la construction de la commande: " + e.getMessage(), e);
            throw new ExecutionException("Erreur lors de la construction de la commande", e);
        }
    }

    private String buildFullJavaCommand() throws Exception {
        StringBuilder command = new StringBuilder();
        command.append(getJavaExecutablePath()).append(" ");
        command.append("-cp \"").append(buildClasspath()).append("\" ");
        command.append("org.artec.hexa.inliner.ActivityInlinerCLI");
        return command.toString();
    }

    private String getJavaExecutablePath() {
        String javaHome = System.getProperty("java.home");
        String os = System.getProperty("os.name").toLowerCase();
        return new File(javaHome, os.contains("win") ? "bin/java.exe" : "bin/java").getAbsolutePath();
    }

    private String buildClasspath() throws Exception {
        List<String> classpathEntries = new ArrayList<>();

        if (isRunningInEclipseRCP()) {
            buildClasspathFromBundles(classpathEntries);
        } else {
            buildClasspathFromClasspath(classpathEntries);
        }

        return String.join(System.getProperty("path.separator"), classpathEntries);
    }

    private boolean isRunningInEclipseRCP() {
        return Platform.getBundle("org.eclipse.core.runtime") != null;
    }

    private void buildClasspathFromBundles(List<String> classpathEntries) throws Exception {
        Bundle currentBundle = FrameworkUtil.getBundle(this.getClass());
        if (currentBundle == null) {
            throw new ExecutionException("Impossible de trouver le bundle courant.");
        }

        File bundleFile = getBundleFile(currentBundle);
        classpathEntries.add(bundleFile.getAbsolutePath());

        // Ajouter /target/classes/ en mode RCP (développement)
        File targetClassesDir = new File(bundleFile, "target/classes");
        if (targetClassesDir.exists()) {
            classpathEntries.add(targetClassesDir.getAbsolutePath());
        }

        // Ajouter les JARs dans lib/
        File libDir = new File(bundleFile, "lib");
        if (libDir.exists() && libDir.isDirectory()) {
            File[] jars = libDir.listFiles((dir, name) -> name.endsWith(".jar"));
            if (jars != null) {
                for (File jar : jars) {
                    classpathEntries.add(jar.getAbsolutePath());
                }
            }
        }

        addEclipseBundlesToClasspath(classpathEntries);
    }

    private void buildClasspathFromClasspath(List<String> classpathEntries) {
        String classpath = System.getProperty("java.class.path");
        if (classpath != null && !classpath.isEmpty()) {
            for (String entry : classpath.split(File.pathSeparator)) {
                classpathEntries.add(entry);
            }
        }
    }

    private void addEclipseBundlesToClasspath(List<String> classpathEntries) {
        addBundleToClasspath(classpathEntries, "org.apache.commons.logging");
    }

    private void addBundleToClasspath(List<String> classpathEntries, String bundleId) {
        try {
            Bundle bundle = Platform.getBundle(bundleId);
            if (bundle != null) {
                File bundleFile = getBundleFile(bundle);
                if (bundleFile.exists()) {
                    classpathEntries.add(bundleFile.getAbsolutePath());
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Impossible d'ajouter le bundle " + bundleId + ": " + e.getMessage());
        }
    }

    private File getBundleFile(Bundle bundle) throws Exception {
        URL bundleUrl = FileLocator.resolve(bundle.getEntry("/"));
        if (bundleUrl != null) {
            return new File(bundleUrl.getFile());
        }

        String location = bundle.getLocation();
        if (location.startsWith("reference:file:")) {
            return new File(location.substring("reference:file:".length()));
        } else if (location.startsWith("file:")) {
            return new File(new URL(location).getFile());
        } else {
            return new File(location);
        }
    }
}