package org.artec.hexa.iridium;


import org.iridium.proc.java.executor.IridExecutorManager;
import org.iridium.proc.java.executor.obs.ExecutionLogger;
import org.iridium.proc.java.executor.obs.ExecutionMetrics;
import org.iridium.proc.java.executor.obs.ExecutionMode;
import org.iridium.proc.java.executor.obs.InstrumentedTask;
import org.iridium.proc.java.executor.obs.LogbackExecutionLogger;

import ch.qos.logback.classic.Logger;

/**
 * Singleton thread-safe pour gérer l'instance unique de ArcIridiumManager.
 * Utilise l'idiome "Initialization-on-demand holder" pour une lazy initialization thread-safe.
 */
public class ArcIridiumManager {
    public static final String DEFAULT_ARCHICOOP_IRIDIUM = "((( ArchiCoop )))";
    private static final Logger logger = (Logger) org.slf4j.LoggerFactory.getLogger(ArcIridiumManager.class);

    /** Instance unique (lazy initialization via holder)
      "Initialization-on-demand holder" (recommandé par Joshua Bloch dans Effective Java)
    **/
    private static class Holder {
        static final ArcIridiumManager INSTANCE = new ArcIridiumManager();
    }

    // Champ final pour garantir l'immuabilité après initialisation
    private final IridExecutorManager executorManager;

    // Constructeur privé
    private ArcIridiumManager() {
    	
        ExecutionMetrics threadPoolMetrics = new ExecutionMetrics(ExecutionMode.THREAD_POOL.name());
        ExecutionLogger threadPoolLogger = new LogbackExecutionLogger();
        InstrumentedTask threadPoolInstrumentedTask = new InstrumentedTask(threadPoolMetrics, threadPoolLogger);

        ExecutionMetrics uiThreadMetrics = new ExecutionMetrics(ExecutionMode.UI_THREAD.name());
        ExecutionLogger uiThreadLogger = new LogbackExecutionLogger();
        InstrumentedTask uiThreadInstrumentedTask = new InstrumentedTask(uiThreadMetrics, uiThreadLogger);
    	
    	
        logger.info(DEFAULT_ARCHICOOP_IRIDIUM + " [Iridium Agent] is in creation...");
        
        
        // Utilisation avec IridExecutorManager
//        try (IridExecutorManager executor = IridExecutorManager.newFixedThreadPool("TestExecutor")) {
//            executor.execute(threadPoolInstrumentedTask.wrap(() -> {
//                System.out.println("Task 1 running in thread pool");
//                try { Thread.sleep(100); } catch (InterruptedException e) {}
//            }));
//        
        
        this.executorManager = IridExecutorManager.newFixedThreadPool(DEFAULT_ARCHICOOP_IRIDIUM,threadPoolMetrics,threadPoolLogger);
        this.executorManager.execute(threadPoolInstrumentedTask.wrap(() -> {
            System.out.println("Task 1 running in thread pool");
            try { Thread.sleep(100); } catch (InterruptedException e) {}
        }));
        
        logger.info(DEFAULT_ARCHICOOP_IRIDIUM + " [Iridium Agent] was created !!!");
        
    }

    // Méthode pour obtenir l'instance (thread-safe et lazy)
    public static ArcIridiumManager getInstance() {
        return Holder.INSTANCE;
    }

    // Empêche la création d'instances via la réflexion
    protected Object readResolve() {
        return getInstance();
    }
    
    // Méthode pour démarrer l'autotest
    public void startAutoTest() {
        executorManager.autoTest();
    }

    // Méthode pour arrêter l'autotest
    public void stopAutoTest() {
        executorManager.stopAutoTest();
    }
    
    public IridExecutorManager getExecutorManager() {
    	return this.executorManager;
    }
}