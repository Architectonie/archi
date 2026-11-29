//package org.artec.websock;
//public abstract class AbstractTimeSeriesStream implements TimeSeriesStream {
//    protected TimeSeriesHandler firstHandler;
//
//    @Override
//    public void subscribe(TimeSeriesHandler firstHandler) {
//        this.firstHandler = firstHandler;
//    }
//
//    /**
//     * Méthode template pour traiter une donnée reçue.
//     */
//    protected void onDataReceived(long timestamp, String topic, Object value) {
//        if (firstHandler != null) {
//            firstHandler.handle(timestamp, topic, value);
//        }
//    }
//}
