package org.artec.com.resp.cor;
public class StorageHandler extends AbstractTimeSeriesHandler {
    @Override
    protected boolean process(long timestamp, String topic, String value) {
        System.out.println("[StorageHandler] Stockage de : " + timestamp +
                           " | " + topic + " = " + value);
        // Logique de stockage (ex: base de données, fichier)
        return false;  // Termine la chaîne
    }
}
