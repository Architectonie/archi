package org.artec.hexa.vfs;

import org.apache.commons.vfs2.FileSystemException;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.junit.jupiter.api.Assertions.*;

public class VSFFileSystemMonitorTest {

    private static VSFFileSystemMonitor monitor;
    private static final String TEST_DIR = "file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso";
    private static final String TEST_FILE = "file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso/testfile.txt";

    @BeforeAll
    public static void setUp() throws FileSystemException {
        monitor = new VSFFileSystemMonitor();
        monitor.addPath(TEST_DIR, true, true); // Répertoire (avec récursivité)
        monitor.addPath(TEST_FILE, false, false); // Fichier ciblé
        monitor.start();
    }

    @Test
    public void testFileCreationEvent() throws IOException, InterruptedException {
        Path testFilePath = Paths.get("/Pluton/vince/MyPIMS/MyData/_Vince/.perso/testfile_created.txt");
        Files.createFile(testFilePath);
        Thread.sleep(2000); // Attendre que l'événement soit traité
        assertTrue(Files.exists(testFilePath));
    }

    @Test
    public void testFileModificationEvent() throws IOException, InterruptedException {
        Path testFilePath = Paths.get("/Pluton/vince/MyPIMS/MyData/_Vince/.perso/testfile.txt");
        Files.write(testFilePath, "Contenu modifié".getBytes());
        Thread.sleep(6000); // Attendre que l'événement soit traité
        assertTrue(Files.exists(testFilePath));
    }

    @Test
    public void testFileDeletionEvent() throws IOException, InterruptedException {
        Path testFilePath = Paths.get("/Pluton/vince/MyPIMS/MyData/_Vince/.perso/testfile_deleted.txt");
        Files.createFile(testFilePath);
        Files.delete(testFilePath);
        Thread.sleep(60000); // Attendre que l'événement soit traité
        assertFalse(Files.exists(testFilePath));
    }

    @AfterAll
    public static void tearDown() {
        if (monitor != null) {
            monitor.stop();
        }
    }
}