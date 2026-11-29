package org.artec.hexa.obsmoni;

import io.micrometer.core.instrument.MeterRegistry;

public interface IObservationBasedMonitoring {

    void onFileCreated(String path, boolean isTargeted, String artefactType);
    void onFileDeleted(String path, boolean isTargeted, String artefactType);
    void onFileChanged(String path, boolean isTargeted, String artefactType);

    MeterRegistry getRegistry();
}