package org.artec.com.zeromq;
import org.zeromq.SocketType;
import org.zeromq.ZContext;
import org.zeromq.ZMQ;

public class ZeroMqTestClient {
    public static void main(String[] args) {
        ZContext context = new ZContext();
        ZMQ.Socket subscriber = context.createSocket(SocketType.SUB);
        subscriber.connect("tcp://127.0.0.1:5556");
        subscriber.subscribe("".getBytes(ZMQ.CHARSET));

        System.out.println("Client Java en écoute sur tcp://localhost:5556...");

        while (!Thread.currentThread().isInterrupted()) {
            String topic = subscriber.recvStr();
            String timestamp = subscriber.recvStr();
            String value = subscriber.recvStr();
            System.out.printf("Reçu : Topic=%s, Timestamp=%s, Value=%s%n", topic, timestamp, value);
        }

        subscriber.close();
        context.close();
    }
}
