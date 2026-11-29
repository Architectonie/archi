package org.artec.view;

import org.eclipse.swt.widgets.Display;
import org.iridium.proc.java.executor.obs.*;
import java.util.function.Supplier;
import java.util.function.Consumer;

/**
 * Utilitaire pour exécuter du code sur le thread UI d'Eclipse (SWT).
 * Permet d'éviter les erreurs "Invalid thread access" en délégant les opérations
 * sensibles au thread UI via Display.syncExec() ou Display.asyncExec().
 * Intègre l'instrumentation avec ExecutionMetrics et ExecutionLogger.
 */
public class ArcArchiDisplayUtil {
    // Métriques et logger pour le thread UI
    private static ExecutionMetrics uiThreadMetrics = new ExecutionMetrics(ExecutionMode.UI_THREAD.name());
    private static ExecutionLogger uiThreadLogger = new LogbackExecutionLogger();
    private static InstrumentedTask uiThreadInstrumentedTask = new InstrumentedTask(uiThreadMetrics, uiThreadLogger);

    /**
     * Vérifie si le thread courant est le thread UI (Display thread) d'Eclipse.
     * @return true si on est sur le thread UI, false sinon.
     */
    public static boolean isDisplayThread() {
        Display display = Display.getDefault();
        return display != null && Thread.currentThread() == display.getThread();
    }

    // --- Méthodes pour exécuter du code sur le thread UI ---

    /**
     * Exécute un Runnable sur le thread UI de manière synchrone.
     * Bloque le thread appelant jusqu'à ce que le Runnable soit exécuté.
     * @param runnable Le code à exécuter sur le thread UI.
     */
    public static void runInDisplayThread(Runnable runnable) {
        if (runnable == null) {
            return;
        }

        // Instrumenter la tâche
        Runnable instrumentedRunnable = uiThreadInstrumentedTask.wrap(runnable);

        Display display = Display.getDefault();
        if (display == null || isDisplayThread()) {
            // Pas de Display disponible ou déjà sur le thread UI
            instrumentedRunnable.run();
        } else {
            display.syncExec(instrumentedRunnable);
        }
    }

    /**
     * Exécute un Runnable sur le thread UI de manière asynchrone.
     * Ne bloque pas le thread appelant.
     * @param runnable Le code à exécuter sur le thread UI.
     */
    public static void runInDisplayThreadAsync(Runnable runnable) {
        if (runnable == null) {
            return;
        }

        // Instrumenter la tâche
        Runnable instrumentedRunnable = uiThreadInstrumentedTask.wrap(runnable);

        Display display = Display.getDefault();
        if (display == null || isDisplayThread()) {
            // Pas de Display disponible ou déjà sur le thread UI
            instrumentedRunnable.run();
        } else {
            display.asyncExec(instrumentedRunnable);
        }
    }

    /**
     * Exécute un Supplier sur le thread UI de manière synchrone et retourne le résultat.
     * Bloque le thread appelant jusqu'à ce que le Supplier soit exécuté.
     * @param supplier Le code à exécuter sur le thread UI.
     * @param <T> Le type du résultat.
     * @return Le résultat du Supplier, ou null si une exception est levée.
     */
    public static <T> T runInDisplayThread(Supplier<T> supplier) {
        if (supplier == null) {
            return null;
        }

        Display display = Display.getDefault();
        if (display == null || isDisplayThread()) {
            // Pas de Display disponible ou déjà sur le thread UI
            return supplier.get();
        } else {
            // Utilise un conteneur pour stocker le résultat
            final T[] result = (T[]) new Object[1];
            final Throwable[] error = new Throwable[1];

            // Instrumenter la tâche
            Runnable instrumentedRunnable = uiThreadInstrumentedTask.wrap(() -> {
                try {
                    result[0] = supplier.get();
                } catch (Throwable t) {
                    error[0] = t;
                }
            });

            display.syncExec(instrumentedRunnable);

            if (error[0] != null) {
                throw new RuntimeException("Erreur lors de l'exécution sur le thread UI", error[0]);
            }
            return result[0];
        }
    }

    /**
     * Exécute un Supplier sur le thread UI de manière asynchrone.
     * Utilise un callback pour retourner le résultat ou une erreur.
     * @param supplier Le code à exécuter sur le thread UI.
     * @param onSuccess Callback appelé avec le résultat en cas de succès.
     * @param onError Callback appelé avec l'exception en cas d'erreur.
     * @param <T> Le type du résultat.
     */
    public static <T> void runInDisplayThreadAsync(
        Supplier<T> supplier,
        Consumer<T> onSuccess,
        Consumer<Throwable> onError) {

        if (supplier == null) {
            return;
        }

        Display display = Display.getDefault();
        if (display == null || isDisplayThread()) {
            // Pas de Display disponible ou déjà sur le thread UI
            try {
                T result = supplier.get();
                if (onSuccess != null) {
                    onSuccess.accept(result);
                }
            } catch (Throwable t) {
                if (onError != null) {
                    onError.accept(t);
                }
            }
        } else {
            // Instrumenter la tâche avec callbacks
            Runnable instrumentedRunnable = uiThreadInstrumentedTask.wrap(() -> {
                try {
                    T result = supplier.get();
                    if (onSuccess != null) {
                        onSuccess.accept(result);
                    }
                } catch (Throwable t) {
                    if (onError != null) {
                        onError.accept(t);
                    }
                }
            });

            display.asyncExec(instrumentedRunnable);
        }
    }

    // --- Méthodes pour accéder aux métriques ---
    public static ExecutionMetrics getUiThreadMetrics() {
        return uiThreadMetrics;
    }

    public static void resetUiThreadMetrics() {
        uiThreadMetrics.reset();
    }
}