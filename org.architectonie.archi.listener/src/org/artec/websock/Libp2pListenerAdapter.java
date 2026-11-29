//package org.artec.websock;
//import io.libp2p.core.Libp2p;
//import io.libp2p.core.multistream.Protocol;
//
//public class Libp2pListenerAdapter implements PeerToPeerAdapter {
//    private Libp2p node;
//    private Map<String, MessageHandler> handlers = new ConcurrentHashMap<>();
//
//    @Override
//    public void start() {
//        // Configuration du nœud en mode écoute
//        node = new Libp2pBuilder()
//            .listen("/ip4/0.0.0.0/tcp/0")  // Port dynamique (0 = OS choisit)
//            .withDiscovery(new MdnsDiscovery())  // Découverte locale (LAN)
//            .build();
//
//        // Gestion des messages entrants
//        node.handle(new Protocol("/vbo/listen/1.0"), (stream) -> {
//            Object message = readMessage(stream);  // Désérialisation
//            handlers.values().forEach(h -> h.handle("p2p", message));
//        });
//
//        node.start();
//        System.out.println("Nœud P2P en écoute sur : " + node.getListenAddresses());
//    }
//
//    @Override
//    public void subscribe(String topic, MessageHandler handler) {
//        handlers.put(topic, handler);
//    }
//
//    // ... (autres méthodes de PeerToPeerAdapter)
//}
