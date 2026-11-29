package org.artec.hexa.obsmoni;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;

import io.micrometer.core.instrument.Tags;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;

public class MicrometerObservationMonitoring implements IObservationBasedMonitoring {

    private final MeterRegistry registry;

    public MicrometerObservationMonitoring() {
        this.registry = new SimpleMeterRegistry();
    }

    @Override
    public void onFileCreated(String path, boolean isTargeted, String artefactType) {
        Counter.builder("vfs.file.created")
               .tags(Tags.of("targeted", String.valueOf(isTargeted), "artefactType", artefactType))
               .register(registry)
               .increment();
    }

    @Override
    public void onFileDeleted(String path, boolean isTargeted, String artefactType) {
        Counter.builder("vfs.file.deleted")
               .tags(Tags.of("targeted", String.valueOf(isTargeted), "artefactType", artefactType))
               .register(registry)
               .increment();
    }

    @Override
    public void onFileChanged(String path, boolean isTargeted, String artefactType) {
        Counter.builder("vfs.file.changed")
               .tags(Tags.of("targeted", String.valueOf(isTargeted), "artefactType", artefactType))
               .register(registry)
               .increment();
    }

    @Override
    public MeterRegistry getRegistry() {
        return registry;
    }
}