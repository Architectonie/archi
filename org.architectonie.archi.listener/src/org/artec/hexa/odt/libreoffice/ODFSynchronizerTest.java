package org.artec.hexa.odt.libreoffice;

import org.artec.base.OrthoSynchro;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;

import org.odftoolkit.odfdom.doc.OdfTextDocument;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Date;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Classe de test unitaire pour ODFSynchronizer (Gen.3).
 * Teste les capacités avancées : SynchronizEd, HashEd, gestion des conflits, etc.
 */
public class ODFSynchronizerTest {

    private static final Logger LOGGER = Logger.getLogger(ODFSynchronizerTest.class.getName());
    private static final String TEST_DOC_NAME = "test_doc_sync";
    private ODFSynchronizer synchronizer;
    private Path tempFile;

    @BeforeEach
    void setUp() throws Exception {
        // Désactiver les logs pour les tests (optionnel)
        LOGGER.setLevel(Level.OFF);

        // Créer un fichier temporaire
        tempFile = Files.createTempFile("test_odf_sync_", ".odt");

        // Initialiser un document ODF valide et le sauvegarder dans le fichier temporaire
        OdfTextDocument doc = OdfTextDocument.newTextDocument();
        doc.save(tempFile.toString());

        // Initialiser ODFSynchronizer avec le fichier ODF valide
        synchronizer = new ODFSynchronizer(TEST_DOC_NAME, tempFile.toString());
    }

    @AfterEach
    void tearDown() throws Exception {
        // Supprimer le fichier temporaire après chaque test
        if (Files.exists(tempFile)) {
            Files.delete(tempFile);
        }
    }

    // --- Tests pour pushContent (SynchronizEd) ---
    @Test
    @DisplayName("Test pushContent : création d'un élément SynchronizEd")
    void testPushContent_CreatesSynchronizEdElement() throws Exception {
        String elementId = "test_element";
        String content = "Contenu initial";

        synchronizer.pushContent(elementId, content, true);

        Optional<ODFElement> elementOpt = synchronizer.getSynchronizEdElement(elementId);
        assertTrue(elementOpt.isPresent(), "L'élément doit exister dans le cache SynchronizEd");
        assertEquals(elementId, elementOpt.get().getId(), "L'ID de l'élément doit correspondre");
        assertTrue(elementOpt.get().getObservation().contains("écrasé"),
            "L'observation doit indiquer une création/écrasement");
    }

    @Test
    @DisplayName("Test pushContent : ajout de contenu (append)")
    void testPushContent_AppendsContent() throws Exception {
        String elementId = "append_test";
        String initialContent = "Contenu initial";
        String additionalContent = "Contenu ajouté";

        synchronizer.pushContent(elementId, initialContent, true);
        synchronizer.pushContent(elementId, additionalContent, false);

        Optional<String> pulledContent = synchronizer.pullContent(elementId);
        assertTrue(pulledContent.isPresent());
        assertEquals(initialContent + "\n" + additionalContent, pulledContent.get(),
            "Le contenu doit inclure les deux parties");
    }

    // --- Tests pour SynchronizEd ---
    @Test
    @DisplayName("Test SynchronizEd : récupération d'un élément")
    void testGetSynchronizEdElement() throws Exception {
        String elementId = "sync_element";
        String content = "Contenu synchronisé";

        synchronizer.pushContent(elementId, content, true);
        Optional<ODFElement> elementOpt = synchronizer.getSynchronizEdElement(elementId);

        assertTrue(elementOpt.isPresent());
        ODFElement element = elementOpt.get();
        assertEquals(elementId, element.getId());
        assertNotNull(element.getLastModified(), "La date de modification doit être définie");
        assertNotNull(element.getObservation(), "L'observation doit être définie");
    }

    @Test
    @DisplayName("Test SynchronizEd : fusion de deux éléments")
    void testMergeElements() throws Exception {
        String elementId = "merge_test";
        String initialContent = "Contenu initial";
        String remoteContent = "Contenu distant";

        // Créer un élément local
        synchronizer.pushContent(elementId, initialContent, true);
        ODFElement localElement = (ODFElement) synchronizer.getSynchronizEdElement(elementId).orElseThrow();

        // Créer un élément distant (simulé)
        ODFElement remoteElement = synchronizer.createODFElement(
            localElement.getNode(), elementId
        );
        remoteElement.getNode().setTextContent(remoteContent);
        remoteElement.setLastModified(new Date(System.currentTimeMillis() + 1000)); // Plus récent

        // Fusionner
        boolean mergeResult = localElement.merge(remoteElement);
        assertTrue(mergeResult, "La fusion doit réussir");

        // Vérifier que le contenu local a été mis à jour
        assertEquals(remoteContent, localElement.getNode().getTextContent(),
            "Le contenu local doit être remplacé par le contenu distant");
    }

    // --- Tests pour HashEd ---
    @Test
    @DisplayName("Test HashEd : mise à jour et validation du hash")
    void testHashEd_UpdateAndValidate() throws Exception {
        String elementId = "hash_test";
        String content = "Contenu pour hash";

        synchronizer.pushContent(elementId, content, true);
        synchronizer.updateElementHash(elementId, "SHA-256");

        Optional<ODFElement> elementOpt = synchronizer.getSynchronizEdElement(elementId);
        assertTrue(elementOpt.isPresent());
        OrthoSynchro.HashEd hashEdElement = (OrthoSynchro.HashEd) elementOpt.get();

        // Vérifier que le hash est présent
        assertTrue(hashEdElement.getHash().isPresent(), "Le hash doit être présent");

        // Valider le hash
        boolean isValid = synchronizer.validateElementHash(elementId);
        assertTrue(isValid, "Le hash doit être valide");

        // Modifier le contenu et valider à nouveau (doit échouer)
        synchronizer.pushContent(elementId, "Nouveau contenu", true);
        isValid = synchronizer.validateElementHash(elementId);
        assertFalse(isValid, "Le hash ne doit plus être valide après modification");
    }

    @Test
    @DisplayName("Test HashEd : hash non valide pour un élément non hashé")
    void testHashEd_InvalidForNonHashedElement() throws Exception {
        String elementId = "non_hashed_element";
        String content = "Contenu non hashé";

        synchronizer.pushContent(elementId, content, true);

        // Ne pas mettre à jour le hash
        boolean isValid = synchronizer.validateElementHash(elementId);
        assertFalse(isValid, "Le hash doit être invalide si non mis à jour");
    }

    // --- Tests pour syncContent (conflits) ---
    @Test
    @DisplayName("Test syncContent : contenu local plus récent")
    void testSyncContent_LocalIsNewer() throws Exception {
        String elementId = "sync_local_newer";
        String initialContent = "Contenu initial";
        String localContent = "Contenu local mis à jour";
        Date futureDate = new Date(System.currentTimeMillis() + 10000); // Date dans le futur

        synchronizer.pushContent(elementId, initialContent, true);
        synchronizer.syncContent(elementId, localContent, futureDate);

        Optional<String> result = synchronizer.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(localContent, result.get(),
            "Le contenu doit être mis à jour avec le contenu local");
    }

    @Test
    @DisplayName("Test syncContent : contenu distant plus récent")
    void testSyncContent_RemoteIsNewer() throws Exception {
        String elementId = "sync_remote_newer";
        String remoteContent = "Contenu distant";
        Date pastDate = new Date(System.currentTimeMillis() - 10000); // Date dans le passé

        synchronizer.pushContent(elementId, remoteContent, true);
        synchronizer.syncContent(elementId, "Contenu local", pastDate);

        Optional<String> result = synchronizer.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(remoteContent, result.get(),
            "Le contenu distant doit être conservé");
    }

    @Test
    @DisplayName("Test syncContent : conflit détecté et fusion")
    void testSyncContent_ConflictAndMerge() throws Exception {
        String elementId = "sync_conflict";
        String remoteContent = "Contenu distant";
        String localContent = "Contenu local différent";
        Date sameDate = new Date(); // Même date pour forcer le conflit

        synchronizer.pushContent(elementId, remoteContent, true);

        // Simuler un conflit en appelant syncContent avec un contenu différent
        synchronizer.syncContent(elementId, localContent, sameDate);

        // Vérifier que le contenu distant est conservé (car même date)
        Optional<String> result = synchronizer.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(remoteContent, result.get(),
            "Le contenu distant doit être conservé en cas de conflit avec même date");
    }

    // --- Tests pour PolicyEd ---
    @Test
    @DisplayName("Test PolicyEd : récupération du policyHash")
    void testPolicyEd_GetPolicyHash() throws Exception {
        String elementId = "policy_test";
        String content = "Contenu pour politique";

        synchronizer.pushContent(elementId, content, true);
        Optional<ODFElement> elementOpt = synchronizer.getSynchronizEdElement(elementId);

        assertTrue(elementOpt.isPresent());
        OrthoSynchro.PolicyEd policyEdElement = (OrthoSynchro.PolicyEd) elementOpt.get();
        OrthoSynchro.SecureHashEd policyHash = policyEdElement.getPolicyHash();

        assertNotNull(policyHash, "Le policyHash doit être non null");
        assertNotNull(policyHash.getAlgorithm(), "L'algorithme du policyHash doit être défini");
        assertNotNull(policyHash.getHexValue(), "La valeur hexadécimale du policyHash doit être définie");
    }

    // --- Test complexe : scénario complet de synchronisation ---
    @Test
    @DisplayName("Test complexe : scénario complet avec hash et synchronisation")
    void testComplexScenario_FullSyncWithHash() throws Exception {
        String elementId = "complex_test";
        String initialContent = "Contenu initial";
        String updatedContent = "Contenu mis à jour";

        // 1. Créer un élément et pousser du contenu
        synchronizer.pushContent(elementId, initialContent, true);

        // 2. Mettre à jour le hash
        synchronizer.updateElementHash(elementId, "SHA-256");
        assertTrue(synchronizer.validateElementHash(elementId),
            "Le hash doit être valide après mise à jour");

        // 3. Synchroniser avec un contenu local plus récent
        Date futureDate = new Date(System.currentTimeMillis() + 10000);
        synchronizer.syncContent(elementId, updatedContent, futureDate);

        // 4. Vérifier que le contenu a été mis à jour
        Optional<String> result = synchronizer.pullContent(elementId);
        assertTrue(result.isPresent());
        assertEquals(updatedContent, result.get(),
            "Le contenu doit être mis à jour");

        // 5. Vérifier que le hash n'est plus valide
        assertFalse(synchronizer.validateElementHash(elementId),
            "Le hash ne doit plus être valide après mise à jour du contenu");

        // 6. Mettre à jour le hash avec le nouveau contenu
        synchronizer.updateElementHash(elementId, "SHA-256");
        assertTrue(synchronizer.validateElementHash(elementId),
            "Le hash doit être valide après nouvelle mise à jour");
    }

    // --- Test manuel (exemple d'utilisation) ---
    @Test
    @DisplayName("Test manuel : exemple complet avec SynchronizEd")
    void testManualExample_WithSynchronizEd() {
        try {
        	

            
            String docPath = System.getProperty("user.home") + File.separator + "test_manual_sync.odt";
            ODFSynchronizer sync = new ODFSynchronizer("test_manual", docPath);


            // Nettoyage
            Files.deleteIfExists(Path.of(docPath));
            
            
            // 1. Pousser du contenu
            sync.pushContent("introduction", "Ceci est une introduction.", true);

            // 2. Récupérer l'élément en tant que SynchronizEd
            Optional<ODFElement> elementOpt = sync.getSynchronizEdElement("introduction");
            assertTrue(elementOpt.isPresent());
            ODFElement element = elementOpt.get();
            assertEquals("introduction", element.getId());

            // 3. Mettre à jour le hash
            sync.updateElementHash("introduction", "SHA-256");
            assertTrue(sync.validateElementHash("introduction"));

            // 4. Synchroniser avec un contenu mis à jour
            sync.syncContent("introduction", "Nouvelle introduction. avec un hash " + element.getHash().toString(), new Date());

            // 5. Vérifier que le contenu a été mis à jour
            Optional<String> content = sync.pullContent("introduction");
            assertTrue(content.isPresent());
            assertEquals("Nouvelle introduction. avec un hash " + element.getHash().toString(), content.get());

        } catch (Exception e) {
            fail("Le test manuel a échoué", e);
        }
    }
}