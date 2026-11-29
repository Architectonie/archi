package org.artec.com.resp.cor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AggregationHandler extends AbstractTimeSeriesHandler {
    private final Map<String, List<Double>> buffer = new HashMap<>();
    private final long windowSizeMs;  // Fenêtre d’aggrégation (ex: 5000 ms)

    public AggregationHandler(long windowSizeMs) {
        this.windowSizeMs = windowSizeMs;
    }

    @Override
    protected boolean process(long timestamp, String topic, String value) {
        double numericValue = Double.parseDouble(value);
        buffer.computeIfAbsent(topic, k -> new ArrayList<>()).add(numericValue);

        // Agrégation si la fenêtre est écoulée
        if (timestamp % windowSizeMs == 0) {
            buffer.forEach((key, values) -> {
                double avg = values.stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
                System.out.println("[AggregationHandler] Agrégation pour " + key +
                                   " (moyenne=" + avg + ") sur " + values.size() + " valeurs");
            });
            buffer.clear();
        }
        return true;  // Poursuit toujours la chaîne
    }
}
