package org.artec.hexa.vfs;

import org.apache.commons.vfs2.*;
import org.apache.commons.vfs2.impl.DefaultFileMonitor;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class VSFFileSystemMonitor {

    private final FileSystemManager fsManager;
    private final DefaultFileMonitor fileMonitor;
    private final Set<String> monitoredPaths = ConcurrentHashMap.newKeySet();
    private final Set<String> targetedFiles = ConcurrentHashMap.newKeySet();

    public VSFFileSystemMonitor() throws FileSystemException {
        this.fsManager = VFS.getManager();
        this.fileMonitor = new DefaultFileMonitor(new GlobalFileListener());
    }

    /**
     * Ajoute un fichier ou répertoire à surveiller.
     * @param path Chemin du fichier ou répertoire (ex: "file:///chemin/vers/fichier")
     * @param isDirectory Indique si le chemin est un répertoire
     * @param recursive Si le chemin est un répertoire, indique si la surveillance doit être récursive
     */
    public void addPath(String path, boolean isDirectory, boolean recursive) throws FileSystemException {
        if (monitoredPaths.contains(path)) {
            return; // Déjà surveillé
        }

        FileObject fileObject = fsManager.resolveFile(path);
        fileMonitor.addFile(fileObject);

        if (isDirectory) {
            fileMonitor.setRecursive(recursive);
        } else {
            targetedFiles.add(path);
        }

        monitoredPaths.add(path);
    }

    /**
     * Démarre la surveillance.
     */
    public void start() {
        fileMonitor.start();
    }

    /**
     * Arrête la surveillance.
     */
    public void stop() {
        fileMonitor.stop();
    }

    /**
     * Écouteur global pour tous les fichiers/répertoires.
     */
    private class GlobalFileListener implements FileListener {
        @Override
        public void fileCreated(FileChangeEvent event) throws Exception {
            String path = event.getFileObject().getName().getURI();
            if (targetedFiles.contains(path)) {
                System.out.println("[Fichier ciblé] Créé : " + path);
            } else {
                System.out.println("[Répertoire] Créé : " + path);
            }
        }

        @Override
        public void fileDeleted(FileChangeEvent event) throws Exception {
            String path = event.getFileObject().getName().getURI();
            if (targetedFiles.contains(path)) {
                System.out.println("[Fichier ciblé] Supprimé : " + path);
            } else {
                System.out.println("[Répertoire] Supprimé : " + path);
            }
        }

        @Override
        public void fileChanged(FileChangeEvent event) throws Exception {
            String path = event.getFileObject().getName().getURI();
            if (targetedFiles.contains(path)) {
                System.out.println("[Fichier ciblé] Modifié : " + path);
            } else {
                System.out.println("[Répertoire] Modifié : " + path);
            }
        }
    }
}