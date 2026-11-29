package org.artec.hexa.vfs;



import org.apache.commons.vfs2.FileChangeEvent;
import org.apache.commons.vfs2.FileListener;
import org.apache.commons.vfs2.FileSystemManager;
import org.apache.commons.vfs2.VFS;
import org.apache.commons.vfs2.impl.DefaultFileMonitor;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

public class VFSFileSystemManagerTest {

    // Chemin statique du répertoire à surveiller
    private static final String WATCHED_DIR = "file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso";

    private static FileSystemManager fsManager;
    private static DefaultFileMonitor fileMonitor;

    @BeforeAll
    public static void setUp() throws Exception {
        // Initialisation du gestionnaire de système de fichiers
        fsManager = VFS.getManager();

        // Création d'un écouteur personnalisé
        FileListener fileListener = new FileListener() {
            @Override
            public void fileCreated(FileChangeEvent event) throws Exception {
                System.out.println("[Événement] Fichier créé : " + event.getFile().getName().getURI());
            }

            @Override
            public void fileDeleted(FileChangeEvent event) throws Exception {
                System.out.println("[Événement] Fichier supprimé : " + event.getFile().getName().getURI());
            }

            @Override
            public void fileChanged(FileChangeEvent event) throws Exception {
                System.out.println("[Événement] Fichier modifié : " + event.getFile().getName().getURI());
            }
        };

        // Configuration du moniteur de fichiers
        fileMonitor = new DefaultFileMonitor(fileListener);
        fileMonitor.setRecursive(true); // Surveiller récursivement les sous-répertoires
        fileMonitor.addFile(fsManager.resolveFile(WATCHED_DIR));
        fileMonitor.start();
    }

    @Test
    public void testFileSystemMonitoring() throws InterruptedException {
        // Laissez le test s'exécuter pendant 60 secondes pour observer les événements
        System.out.println("Surveillance en cours du répertoire : " + WATCHED_DIR);
        Thread.sleep(60000); // 60 secondes
    }

    @AfterAll
    public static void tearDown() {
        // Arrêt du moniteur
        if (fileMonitor != null) {
            fileMonitor.stop();
        }
    }
}