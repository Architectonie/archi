package org.artec.com.resp.cor;

import java.util.function.Predicate;

public class FilterHandler extends AbstractTimeSeriesHandler {
    private final Predicate<String> predicate;  // Ex: valeur > seuil

    public FilterHandler(Predicate<String> predicate) {
        this.predicate = predicate;
    }

    @Override
    protected boolean process(long timestamp, String topic, String value) {
        boolean shouldContinue = predicate.test(value);
        System.out.println("[FilterHandler] " + topic + "=" + value +
                           " → " + (shouldContinue ? "ACCEPTÉ" : "REJETÉ"));
        return shouldContinue;
    }
}
