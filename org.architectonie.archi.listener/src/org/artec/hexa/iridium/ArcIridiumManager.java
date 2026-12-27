package org.artec.hexa.iridium;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.atomic.AtomicInteger;

import org.iridium.proc.java.executor.IridExecutorManager;
import org.iridium.proc.java.executor.obs.ExecutionLogger;
import org.iridium.proc.java.executor.obs.ExecutionMetrics;
import org.iridium.proc.java.executor.obs.ExecutionMode;
import org.iridium.proc.java.executor.obs.LogbackExecutionLogger;

import ch.qos.logback.classic.Logger;

/**
 * Singleton thread-safe pour gérer l'instance unique de ArcIridiumManager.
 * Utilise l'idiome "Initialization-on-demand holder" pour une lazy initialization thread-safe.
 *
 * <p>FEAT_045 — expose un {@link IridiumMetricsSnapshot} complet (métriques
 * du pool de threads JUC + métriques custom ExecutionMetrics) pour la vue
 * de monitoring « Iridium - Artec ».</p>
 */
public class ArcIridiumManager {
    public static final String DEFAULT_ARCHICOOP_IRIDIUM = "((( ArchiCoop )))";
    private static final Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(ArcIridiumManager.class);

    /** Instance unique (lazy initialization via holder). */
    private static class Holder {
        static final ArcIridiumManager INSTANCE = new ArcIridiumManager();
    }

    private final IridExecutorManager executorManager;
    private final ExecutionMetrics threadPoolMetrics;

    /** Snapshot immuable des métriques Iridium — FEAT_045. */
    public record IridiumMetricsSnapshot(
            // Pool JUC (ThreadPoolExecutor)
            int activeThreads,
            int corePoolSize,
            int maximumPoolSize,
            int currentPoolSize,
            int largestPoolSize,
            long completedTasksJUC,
            long totalTasksScheduled,
            // Métriques custom ExecutionMetrics
            int activeTasksCustom,
            int completedTasksCustom,
            int failedTasksCustom,
            long totalExecutionTimeMs,
            double averageExecutionTimeMs,
            String executionMode,
            // État
            boolean shutdown,
            boolean terminated,
            String poolName
    ) {}

    // Constructeur privé
    private ArcIridiumManager() {
        this.threadPoolMetrics = new ExecutionMetrics(ExecutionMode.THREAD_POOL.name());
        ExecutionLogger threadPoolLogger = new LogbackExecutionLogger();

        logger.info(DEFAULT_ARCHICOOP_IRIDIUM + " [Iridium Agent] is in creation...");

        this.executorManager = IridExecutorManager.newFixedThreadPool(
                DEFAULT_ARCHICOOP_IRIDIUM, threadPoolMetrics, threadPoolLogger);

        logger.info(DEFAULT_ARCHICOOP_IRIDIUM + " [Iridium Agent] was created !!!");
    }

    /** @return l'instance unique (thread-safe et lazy). */
    public static ArcIridiumManager getInstance() {
        return Holder.INSTANCE;
    }

    protected Object readResolve() {
        return getInstance();
    }

    public void startAutoTest() {
        executorManager.autoTest();
    }

    public void stopAutoTest() {
        executorManager.stopAutoTest();
    }

    public IridExecutorManager getExecutorManager() {
        return this.executorManager;
    }

    /**
     * FEAT_045 — @return un snapshot immuable des métriques Iridium
     * (pool JUC + métriques custom ExecutionMetrics). Thread-safe :
     * lecture atomique des compteurs.
     */
    public IridiumMetricsSnapshot getMetricsSnapshot() {
        // Métriques custom (toujours disponibles via getMetrics())
        ExecutionMetrics m = executorManager.getMetrics();
        int activeCustom = m.getActiveTasks();
        int completedCustom = m.getCompletedTasks();
        int failedCustom = m.getFailedTasks();
        long totalTime = m.getTotalExecutionTime();
        double avgTime = m.getAverageExecutionTime();
        String mode = m.getExecutionMode();

        // Pool JUC : accès par réflexion sur le champ privé executorService
        // (IridExecutorManager ne l'expose pas publiquement)
        int activeThreads = -1;
        int corePoolSize = -1;
        int maxPoolSize = -1;
        int currentPoolSize = -1;
        int largestPoolSize = -1;
        long completedJUC = -1;
        long scheduledJUC = -1;
        try {
            java.lang.reflect.Field f = IridExecutorManager.class.getDeclaredField("executorService");
            f.setAccessible(true);
            ExecutorService es = (ExecutorService) f.get(executorManager);
            if (es instanceof ThreadPoolExecutor tpe) {
                activeThreads = tpe.getActiveCount();
                corePoolSize = tpe.getCorePoolSize();
                maxPoolSize = tpe.getMaximumPoolSize();
                currentPoolSize = tpe.getPoolSize();
                largestPoolSize = tpe.getLargestPoolSize();
                completedJUC = tpe.getCompletedTaskCount();
                scheduledJUC = tpe.getTaskCount();
            }
        } catch (ReflectiveOperationException e) {
            logger.warn("Impossible d'accéder aux métriques du pool JUC : {}", e.getMessage());
        }

        return new IridiumMetricsSnapshot(
                activeThreads, corePoolSize, maxPoolSize, currentPoolSize,
                largestPoolSize, completedJUC, scheduledJUC,
                activeCustom, completedCustom, failedCustom,
                totalTime, avgTime, mode,
                executorManager.isShutdown(), executorManager.isTerminated(),
                executorManager.getName());
    }
}
