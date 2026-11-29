package org.artec.com.resp.zeromq;

import org.artec.com.resp.cor.TimeSeriesHandler;
import org.artec.com.resp.cor.TimeSeriesStreamAble;
import org.artec.com.zeromq.ZeroMqStreamService;
import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class ZeroMqTimeSeriesStreamService extends ZeroMqStreamService implements TimeSeriesStreamAble {

	protected ZMQ.Socket subscriber;
    protected TimeSeriesHandler firstHandler;  // Premier maillon de la chaîne

    public ZeroMqTimeSeriesStreamService() {
    	super();
    }
    
    @Override
    public void startStream() {
        super.context = new ZContext();
        publisher = context.createSocket(SocketType.PUB);
        publisher.bind("tcp://*:5556");

        // Socket SUB pour recevoir les données (si nécessaire)
        subscriber = context.createSocket(SocketType.SUB);
        subscriber.bind("tcp://*:5557");  // Port différent pour éviter les conflits
        subscriber.subscribe("".getBytes(ZMQ.CHARSET));

        // Thread d'écoute des données entrantes
        new Thread(() -> {
            while (!Thread.currentThread().isInterrupted()) {
                String topic = subscriber.recvStr();
                String timestampStr = subscriber.recvStr();
                String value = subscriber.recvStr();
                long timestamp = Long.parseLong(timestampStr);
                if (firstHandler != null) {
                    firstHandler.handle(timestamp, topic, value);
                }
            }
        }).start();
    }

    @Override
    public void subscribe(TimeSeriesHandler firstHandler) {
        this.firstHandler = firstHandler;
    }

    // ... (autres méthodes inchangées)
}
