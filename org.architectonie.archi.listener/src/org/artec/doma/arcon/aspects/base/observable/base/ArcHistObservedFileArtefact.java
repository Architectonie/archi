package org.artec.doma.arcon.aspects.base.observable.base;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.ObservationEvent;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimatePackage;

public class ArcHistObservedFileArtefact extends ArcFileArterfact implements IArcResourceHistObservable {

	public final static String ARC_TYPE = "ArcObservedFileArterfact";
	public final static int ARC_TYPE__ID = IArchimatePackage.ARTIFACT; // 47 (* 1000 + 1; // 98001

    // Constantes pour les propriétés Jira
    public static final String PROPERTY_PERIODIC = "Observation.period";
    
    
	public ArcHistObservedFileArtefact(IArchimateElement archimateElement) {
		super(archimateElement);

	}

	private final List<ObservationEvent> observationHistory = new CopyOnWriteArrayList<>();
	private boolean wantsObservation = true;

	@Override
	public boolean wantsToBeObserved() {
		return wantsObservation;
	}

	@Override
	public void notifyObservationEvent(ObservationEvent event) {
		observationHistory.add(event);
	}

	@Override
	public List<ObservationEvent> getObservationHistory() {
		return Collections.unmodifiableList(observationHistory);
	}

	@Override
	public Optional<ObservationEvent> getLastObservation() {
		return observationHistory.isEmpty() ? Optional.empty()
				: Optional.of(observationHistory.get(observationHistory.size() - 1));
	}

	@Override
	public double getMeasure(ObservationMetric metricType) {
		switch (metricType) {
		case EVENT_COUNT:
			return observationHistory.size();
		case AVG_INTERVAL_MS:
			if (observationHistory.size() < 2)
				return 0;
			long totalInterval = 0;
			for (int i = 1; i < observationHistory.size(); i++) {
				totalInterval += getIntervalBetween(observationHistory.get(i - 1), observationHistory.get(i));
			}
			return (double) totalInterval / (observationHistory.size() - 1);
		case LAST_EVENT_AGE_MS:
			return getLastObservation().map(event -> Instant.now().toEpochMilli() - event.getTimestamp().toEpochMilli())
					.orElse(0L);
		default:
			return 0;
		}
	}
}
