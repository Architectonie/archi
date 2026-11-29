package org.artec.com.zeromq;

import java.util.function.IntPredicate;
import java.util.stream.IntStream;

import org.osgi.framework.BundleContext;
import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;
import org.zeromq.ZMQException;

public class ZeroMqStreamService implements EventStreamAble {
    private static final String TCP_127_0_0_1 = "tcp://127.0.0.1:";
	protected ZContext context;
    protected ZMQ.Socket publisher;
    protected BundleContext bundleContext;

    public static IntPredicate safe(IntPredicate predicate) {
        return n -> {
            try {
                return predicate.test(n);
            } catch (Exception e) {
                // Option 1 : Ignorer et retourner false
                return false;
                // Option 2 : Logger l'erreur
                // System.err.println("Exception pour n=" + n + ": " + e.getMessage());
                // return false;
            }
        };
    }
    
    @Override
    public void startStream() {
        context = new ZContext();
        publisher = context.createSocket(SocketType.PUB);
        
        // range rover :-)
        int startPort = 25500;
        int endPort = 25599;
        IntPredicate isBindingSucess = n -> {
        	try {
        		return publisher.bind(TCP_127_0_0_1+ n);
        	}
        	catch (ZMQException ex) {
        		if (ex.getErrorCode()==48) {
        			return false;
        		}
        		else throw ex;
        	}
        	
        };
        
        
        int electedPort = IntStream.rangeClosed(startPort, endPort)
        .filter(isBindingSucess)
        .findFirst()
        .orElse(-1);
        
        // publisher.bind("tcp://127.0.0.1:5556");
        System.out.println("ZeroMQ PUB lié au port :" + electedPort);
    }

    @Override
    public void emit(long timestamp, String topic, String value) {
        // Format du message : [topic][timestamp][value]
    	
        System.out.println("[ZeroMQ] Émission en cours : Topic=" + topic +
                ", Timestamp=" + timestamp +
                ", Value=" + value);
		publisher.sendMore(topic);
		publisher.sendMore(String.valueOf(timestamp));
		publisher.send(value);
		System.out.println("[ZeroMQ] Donnée émise avec succès.");
		
		// Création et démarrage du thread
        Thread echoThread = new Thread(new EchoRunnable(publisher));
        echoThread.start();
    }

    class EchoRunnable implements Runnable {
    	private ZMQ.Socket publisher = null;

        public EchoRunnable(ZMQ.Socket pPublisher) {
        	this.publisher = pPublisher;
        }

        @Override
        public void run() {
            try {
                while (true) {
                	
                	long timestamp = System.currentTimeMillis();
                	String topic = "ZeroMQ/Alive";
                	String value = "Alive.";
                    System.out.println("[ZeroMQ] Émission en cours : Topic=" + topic +
                            ", Timestamp=" + timestamp +
                            ", Value=" + value);
            		publisher.sendMore(topic);
            		publisher.sendMore(String.valueOf(timestamp));
            		publisher.send(value);
            		System.out.println("[ZeroMQ] Donnée émise avec succès.");
                    Thread.sleep(60000); // Émet un log toutes les 60 secondes
                }
            } catch (InterruptedException e) {
            	System.err.println("Thread interrompu : " + e.getMessage());
                Thread.currentThread().interrupt();
            }
        }
    }
    @Override
    public void stopStream() {
        if (context != null) {
            context.destroy();
            System.out.println("ZeroMQ arrêté.");
        }
    }

    // Méthode pour injecter le BundleContext (optionnel, si besoin d'accéder aux services OSGi)
    public void setBundleContext(BundleContext bundleContext) {
        this.bundleContext = bundleContext;
    }
}
