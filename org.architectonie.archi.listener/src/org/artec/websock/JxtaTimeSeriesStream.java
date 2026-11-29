//package org.artec.websock;
//import net.jxta.discovery.DiscoveryService;
//import net.jxta.peer.PeerID;
//
//public class JxtaTimeSeriesStream implements TimeSeriesStream {
//    private DiscoveryService discoveryService;
//    private Map<String, TimeSeriesHandler> handlers = new ConcurrentHashMap<>();
//
//    @Override
//    public void start() {
//        // Initialisation de JXTA (cf. documentation officielle)
//        NetworkManager manager = new NetworkManager(NetworkManager.ConfigMode.ADHOC);
//        manager.startNetwork();
//        discoveryService = manager.getDiscoveryService();
//
//        // Écoute des annonces de séries temporelles
//        discoveryService.addDiscoveryListener(event -> {
//            String topic = event.getResponse().getString("topic");
//            long timestamp = event.getResponse().getLong("timestamp");
//            String value = event.getResponse().getString("value");
//            handlers.getOrDefault(topic, (ts, t, v) -> {}).onData(timestamp, topic, value);
//        });
//    }
//
//    @Override
//    public void emit(long timestamp, String topic, Object value) {
//        // Diffusion via JXTA (simplifié)
//        discoveryService.publish(new DiscoveryResponse(
//            "TimeSeries", "topic=" + topic + "&timestamp=" + timestamp + "&value=" + value
//        ));
//    }
//
//    @Override
//    public void subscribe(String topic, TimeSeriesHandler handler) {
//        handlers.put(topic, handler);
//        discoveryService.getRemoteAdvertisements(null, DiscoveryService.ADV, "Name", topic, 10);
//    }
//
//    @Override
//    public void stop() {
//        // Arrêt propre de JXTA
//    }
//}
