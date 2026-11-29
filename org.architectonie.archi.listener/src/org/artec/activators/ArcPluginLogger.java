package org.artec.activators;

import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.eclipse.swt.widgets.Text;
import org.osgi.framework.BundleContext;

import java.io.ByteArrayOutputStream;

public class ArcPluginLogger {

    private static Text textWidget;

    public static void setTextWidget(Text textWidget) {
        ArcPluginLogger.textWidget = textWidget;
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
