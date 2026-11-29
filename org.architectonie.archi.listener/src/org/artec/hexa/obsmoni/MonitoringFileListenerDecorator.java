package org.artec.hexa.obsmoni;

import org.apache.commons.vfs2.FileChangeEvent;
import org.apache.commons.vfs2.FileListener;
import java.util.Set;

public class MonitoringFileListenerDecorator implements FileListener {

    private final FileListener delegate;
    private final IObservationBasedMonitoring monitoring;
    private final Set<String> targetedFiles;
    private final String artefactType;

    public MonitoringFileListenerDecorator(FileListener delegate,
                                           IObservationBasedMonitoring monitoring,
                                           Set<String> targetedFiles,
                                           String artefactType) {
        this.delegate = delegate;
        this.monitoring = monitoring;
        this.targetedFiles = targetedFiles;
        this.artefactType = artefactType;
    }

    @Override
    public void fileCreated(FileChangeEvent event) throws Exception {
        String path = event.getFileObject().getName().getURI();
        boolean isTargeted = targetedFiles.contains(path);
        monitoring.onFileCreated(path, isTargeted, artefactType);
        delegate.fileCreated(event);
    }

    @Override
    public void fileDeleted(FileChangeEvent event) throws Exception {
        String path = event.getFileObject().getName().getURI();
        boolean isTargeted = targetedFiles.contains(path);
        monitoring.onFileDeleted(path, isTargeted, artefactType);
        delegate.fileDeleted(event);
    }

    @Override
    public void fileChanged(FileChangeEvent event) throws Exception {
        String path = event.getFileObject().getName().getURI();
        boolean isTargeted = targetedFiles.contains(path);
        monitoring.onFileChanged(path, isTargeted, artefactType);
        delegate.fileChanged(event);
    }
}