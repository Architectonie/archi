package org.artec.com.resp.cor;
public abstract class AbstractTimeSeriesHandler implements TimeSeriesHandler {
    private TimeSeriesHandler next;

    @Override
    public void setNext(TimeSeriesHandler next) {
        this.next = next;
    }

    @Override
    public boolean handle(long timestamp, String topic, String value) {
        boolean shouldContinue = process(timestamp, topic, value);
        if (shouldContinue && next != null) {
            return next.handle(timestamp, topic, value);
        }
        return false;
    }

    /**
     * Méthode à implémenter par chaque maillon pour traiter la donnée.
     */
    protected abstract boolean process(long timestamp, String topic, String value);
}
