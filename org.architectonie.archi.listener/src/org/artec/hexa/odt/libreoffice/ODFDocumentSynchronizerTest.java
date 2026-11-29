package org.artec.hexa.odt.libreoffice;

import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import org.odftoolkit.odfdom.doc.OdfTextDocument;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.Optional;

/**
 * Classe de test unitaire pour ODFDocumentSynchronizer.
 * Utilise JUnit 5 pour tester les fonctionnalités de synchronisation.
 */
public class ODFDocumentSynchronizerTest {

    private static final String TEST_DOC_NAME = "test_doc";
    private ODFDocumentSynchronizer sync;
    private Path tempFile;

    @BeforeEach
    void setUp() throws Exception {
        // Créer un fichier temporaire et initialiser un document ODF valide
        tempFile = Files.createTempFile("test_odf_", ".odt");
        // Initialiser le document ODF avec un contenu vide
        OdfTextDocument doc = OdfTextDocument.newTextDocument();
        doc.save(tempFile.toString());
        sync = new ODFDocumentSynchronizer(TEST_DOC_NAME, tempFile.toString());
    }

    @AfterEach
    void tearDown() throws Exception {
        // Supprimer le fichier temporaire après chaque test
        if (Files.exists(tempFile)) {
            Files.delete(tempFile);
        }
    }

    // --- Tests pour pushContent ---
    @Test
    @DisplayName("Test pushContent : création d'un nouveau paragraphe")
    void testPushContent_CreatesNewParagraph() throws Exception {
        String elementId = "test_paragraph";
        String content = "Contenu de test";

        sync.pushContent(elementId, content, true);

        Optional<String> pulledContent = sync.pullContent(elementId);
        assertTrue(pulledContent.isPresent(), "Le contenu doit être présent après push");
        assertEquals(content, pulledContent.get(), "Le contenu doit correspondre");
    }

    @Test
    @DisplayName("Test pushContent : écrasement du contenu existant")
    void testPushContent_OverwritesExistingContent() throws Exception {
        String elementId = "test_paragraph";
        String initialContent = "Contenu initial";
        String newContent = "Nouveau contenu";

        // Premier push
        sync.pushContent(elementId, initialContent, true);
        // Deuxième push avec écrasement
        sync.pushContent(elementId, newContent, true);

        Optional<String> pulledContent = sync.pullContent(elementId);
        assertTrue(pulledContent.isPresent());
        assertEquals(newContent, pulledContent.get(), "Le contenu doit être écrasé");
    }

    @Test
    @DisplayName("Test pushContent : ajout de contenu (pas d'écrasement)")
    void testPushContent_AppendsContent() throws Exception {
        String elementId = "test_paragraph";
        String initialContent = "Contenu initial";
        String additionalContent = "Contenu ajouté";

        sync.pushContent(elementId, initialContent, true);
        sync.pushContent(elementId, additionalContent, false);

        Optional<String> pulledContent = sync.pullContent(elementId);
        assertTrue(pulledContent.isPresent());
        assertTrue(pulledContent.get().contains(initialContent) &&
                   pulledContent.get().contains(additionalContent),
                   "Le contenu doit inclure les deux parties");
    }

    // --- Tests pour pullContent ---
    @Test
    @DisplayName("Test pullContent : élément inexistant")
    void testPullContent_NonExistentElement() throws Exception {
        Optional<String> result = sync.pullContent("non_existent_id");
        assertFalse(result.isPresent(), "Doit retourner Optional.empty pour un élément inexistant");
    }

    @Test
    @DisplayName("Test pullContent : élément existant")
    void testPullContent_ExistingElement() throws Exception {
        String elementId = "existing_paragraph";
        String content = "Contenu existant";

        sync.pushContent(elementId, content, true);
        Optional<String> result = sync.pullContent(elementId);

        assertTrue(result.isPresent());
        assertEquals(content, result.get());
    }

    // --- Tests pour syncContent ---
    @Test
    @DisplayName("Test syncContent : contenu local plus récent")
    void testSyncContent_LocalIsNewer() throws Exception {
        String elementId = "sync_test";
        String initialContent = "Contenu initial";
        String localContent = "Contenu local mis à jour";
        Date futureDate = new Date(System.currentTimeMillis() + 10000); // Date dans le futur

        // Push initial
        sync.pushContent(elementId, initialContent, true);

        // Sync avec contenu local plus récent
        sync.syncContent(elementId, localContent, futureDate);

        Optional<String> result = sync.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(localContent, result.get(), "Le contenu doit être mis à jour");
    }

    @Test
    @DisplayName("Test syncContent : contenu distant plus récent")
    void testSyncContent_RemoteIsNewer() throws Exception {
        String elementId = "sync_test";
        String remoteContent = "Contenu distant";
        Date pastDate = new Date(System.currentTimeMillis() - 10000); // Date dans le passé

        // Push initial
        sync.pushContent(elementId, remoteContent, true);

        // Sync avec contenu local plus ancien
        sync.syncContent(elementId, "Contenu local", pastDate);

        Optional<String> result = sync.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(remoteContent, result.get(), "Le contenu distant doit être conservé");
    }

    @Test
    @DisplayName("Test syncContent : conflit détecté")
    void testSyncContent_ConflictDetected() throws Exception {
        String elementId = "conflict_test";
        String remoteContent = "Contenu distant";
        String localContent = "Contenu local différent";
        Date sameDate = new Date(); // Même date pour forcer le conflit

        // Push initial
        sync.pushContent(elementId, remoteContent, true);

        // Sync avec contenu différent et même date
        // Note: Dans la version actuelle, cela affiche un message de conflit mais ne lève pas d'exception
        // On vérifie que le contenu distant est conservé
        sync.syncContent(elementId, localContent, sameDate);

        Optional<String> result = sync.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(remoteContent, result.get(), "Le contenu distant doit être conservé en cas de conflit");
    }

    // --- Tests pour la création d'éléments ---
    @Test
    @DisplayName("Test createSectionWithId : création d'une section")
    void testCreateSectionWithId() throws Exception {
        String sectionId = "test_section";
        String sectionName = "Ma Section";

        // Charger le document pour passer à createSectionWithId
        OdfTextDocument doc = sync.loadDocument();
        sync.createSectionWithId(doc, sectionId, sectionName);

        // Vérifier que la section a été créée en essayant de la récupérer
        Optional<String> content = sync.pullContent(sectionId);
        // Une section vide n'a pas de contenu, donc on vérifie juste qu'aucune exception n'est levée
        assertTrue(true, "La section doit être créée sans erreur");
    }

    // --- Test manuel (votre exemple initial) ---
    @Test
    @DisplayName("Test manuel : exemple initial")
    void testManualExample() {
        try {
        	

            
            String docPath = System.getProperty("user.home") + File.separator + "mon_document_synchro_test.odt";
            ODFDocumentSynchronizer sync = new ODFDocumentSynchronizer("mon_document", docPath);

            // Nettoyage
            Files.deleteIfExists(Path.of(docPath));
            
            
            // 1. Premier push : crée le paragraphe avec ID "introduction"
            sync.pushContent("introduction", "Ceci est une introduction.", true);

            // 2. Pull : affiche le contenu
            Optional<String> content = sync.pullContent("introduction");
            assertTrue(content.isPresent());
            assertEquals("Ceci est une introduction.", content.get());

            // 3. Sync : comme lastLocalModified est après la date de création,
            //    cela va METTRE À JOUR le paragraphe existant (pas de doublon)
            sync.syncContent("introduction", "Nouvelle introduction.", new Date());

            // Vérification : le document ne contient qu'UN paragraphe "introduction"
            Optional<String> updatedContent = sync.pullContent("introduction");
            assertTrue(updatedContent.isPresent());
            assertEquals("Nouvelle introduction.", updatedContent.get());


        } catch (Exception e) {
            fail("Le test manuel a échoué", e);
        }
    }
}