package org.artec.activators;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.eclipse.swt.widgets.Text;
import org.osgi.framework.BundleContext;

import java.io.ByteArrayOutputStream;

public class ArcPluginLogger {

    private static Text textWidget;
    /** Sink vers la vue « Logger - Artec » (concept ArcConsole) : les traces y sont bufferisées et filtrables. */
    private static java.util.function.Consumer<String> viewSink;
    /** Buffer des lignes émises AVANT l'ouverture de Mon Logger (capture précoce via tee System.out/err). */
    private static final java.util.List<String> earlyLines =
            java.util.Collections.synchronizedList(new java.util.ArrayList<>());
    private static boolean teeInstalled;

    /** Lot 4H.1 (R2) — format d'horodatage des early lines, capturé à l'ÉMISSION. */
    private static final java.time.format.DateTimeFormatter EARLY_TIME_FORMAT =
            java.time.format.DateTimeFormatter.ofPattern("HH:mm:ss");

    /**
     * Lot 4H.1 (R2) — historise une early line en la préfixant de l'heure d'ÉMISSION
     * (et non de l'ouverture de la vue, qui rendrait les horodatages trompeurs).
     * La vue détecte ce préfixe et ne re-horodate pas (voir SimpleListenerView).
     */
    private static void addEarlyLine(String line) {
        earlyLines.add(EARLY_TIME_FORMAT.format(java.time.LocalTime.now()) + " " + line);
    }

    /**
     * Installe un tee sur System.out/System.err : chaque ligne est à la fois écrite sur le flux
     * d'origine (console Eclipse) ET historisée dans {@link #earlyLines}. Appelé au tout début
     * du démarrage du plugin pour capturer les logs les plus précoces (init features, ZeroMQ…).
     */
    public static synchronized void installEarlyTee() {
        if (teeInstalled) {
            return;
        }
        teeInstalled = true;
        java.io.PrintStream origOut = System.out;
        java.io.PrintStream origErr = System.err;
        System.setOut(new java.io.PrintStream(new TeeOutputStream(origOut), true, java.nio.charset.StandardCharsets.UTF_8));
        System.setErr(new java.io.PrintStream(new TeeOutputStream(origErr), true, java.nio.charset.StandardCharsets.UTF_8));
    }

    /** @return les lignes capturées depuis le démarrage (et les retire du buffer). */
    public static java.util.List<String> drainEarlyLines() {
        synchronized (earlyLines) {
            java.util.List<String> copy = new java.util.ArrayList<>(earlyLines);
            earlyLines.clear();
            return copy;
        }
    }

    /** Tee : écrit sur le flux d'origine + historise chaque ligne complète dans earlyLines. */
    private static class TeeOutputStream extends java.io.OutputStream {
        private final java.io.PrintStream target;
        private final StringBuilder line = new StringBuilder();

        TeeOutputStream(java.io.PrintStream target) {
            this.target = target;
        }

        @Override
        public void write(int b) {
            target.write(b);
            char c = (char) b;
            if (c == '\n') {
                addEarlyLine(line.toString());
                line.setLength(0);
            } else {
                line.append(c);
            }
        }

        @Override
        public void write(byte[] b, int off, int len) {
            target.write(b, off, len);
            for (int i = off; i < off + len; i++) {
                char c = (char) b[i];
                if (c == '\n') {
                    addEarlyLine(line.toString());
                    line.setLength(0);
                } else {
                    line.append(c);
                }
            }
        }
    }

    public static void setTextWidget(Text textWidget) {
        ArcPluginLogger.textWidget = textWidget;
    }

    public static void setViewSink(java.util.function.Consumer<String> sink) {
        ArcPluginLogger.viewSink = sink;
    }

    /**
     * Trace visible dans la vue « Mon Logger » (bufferisée + filtrable), indépendamment du
     * logger commons-logging dont le flux System.err peut avoir été capturé avant la redirection.
     */
    public static void logToView(String msg) {
        logToView(null, msg);
    }

    /**
     * Lot C — trace taggée par son <b>origine</b> (clé de feature, ex. {@code "FEAT_024"}), pour
     * permettre le filtrage par feature/view dans « Logger - Artec » (conception C-a). Le tag est
     * préfixé via {@link ArcLogTag#format(String, String)}.
     *
     * @param tag clé de feature sans « # » (ex. {@code "FEAT_024"}) ; null/blank = non taggé
     * @param msg le message
     */
    public static void logToView(String tag, String msg) {
        String line = ArcLogTag.format(tag, msg);
        java.util.function.Consumer<String> sink = viewSink;
        if (sink != null) {
            // Vue ouverte : on alimente le sink SANS historiser — sinon earlyLines, drainé une seule
            // fois à l'ouverture, croîtrait sans borne (fuite mémoire, réserve revue groupée LOG-C1).
            sink.accept(line);
        } else {
            // Vue pas encore ouverte : historiser pour rejouer à l'ouverture (borné par le drain).
            addEarlyLine(line);
            Text w = textWidget;
            if (w != null && !w.isDisposed()) {
                org.eclipse.swt.widgets.Display.getDefault().asyncExec(() -> {
                    if (!w.isDisposed()) {
                        w.append(line + "\n");
                    }
                });
            }
        }
    }

    public static void start(BundleContext context) {

        // Log un message de démarrage
        System.out.println("0. Central Logger is started.");
        
        // Rediriger System.out et System.err vers Commons Logging
        //System.setOut(new PrintStream(new LoggingOutputStream(false)));
        //System.setErr(new PrintStream(new LoggingOutputStream(true)));

        // Log un message de démarrage
        System.out.println("1. Central Logger is started... but should redirect on the Logging View...");


    }

    public static Log getLogger(Class<?> pClass) {
        return LogFactory.getLog(pClass);
    }

    // Classe interne pour rediriger les flux standard vers Commons Logging
    private static class LoggingOutputStream extends ByteArrayOutputStream {
        private final boolean isError;

        public LoggingOutputStream(boolean isError) {
            this.isError = isError;
        }

        @Override
        public void flush() throws java.io.IOException {
            String message = this.toString();
            super.reset();
            if (!message.trim().isEmpty()) {
                Log logger = LogFactory.getLog(ArcPluginLogger.class);
                if (isError) {
                    logger.error(message.trim());
                } else {
                    logger.info(message.trim());
                }
            }
        }
    }

    
    public static void stop(BundleContext context) {
        Log logger = LogFactory.getLog(ArcPluginLogger.class);
        logger.info("Central Logger is started.");
    	
    }
    
}
