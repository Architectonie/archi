package org.artec.hexa.obsmoni;

public class MonitoringEvent {
    private final String path;
    private final boolean isTargeted;
    private final String artefactType;

    public MonitoringEvent(String path, boolean isTargeted, String artefactType) {
        this.path = path;
        this.isTargeted = isTargeted;
        this.artefactType = artefactType;
    }

    // Getters
    public String getPath() { return path; }
    public boolean isTargeted() { return isTargeted; }
    public String getArtefactType() { return artefactType; }
}