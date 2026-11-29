package org.artec.hexa.odt.libreoffice.intests;

import org.artec.hexa.odt.libreoffice.service.OdtDocumentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfStylesDom;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;

import java.io.File;
import java.io.IOException;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;


/**
 * Tests unitaires pour la classe OdtDocumentService.
 * Vérifie la création de documents ODT avec les tailles de page A4/A5,
 * la gestion des erreurs, et la validation du contenu.
 */
public class ODFDomTest2 {

    @TempDir
    Path tempDir; // Répertoire temporaire pour les tests

    private OdtDocumentService odtService;

    @BeforeEach
    public void setUp() {
        odtService = new OdtDocumentService();
    }

    @AfterEach
    public void tearDown() throws IOException {
        // Nettoie les fichiers créés pendant les tests
    	// @TODO 
//        Files.walk(tempDir)
//                .filter(Path::toFile)
//                .forEach(file -> file.toFile().delete());
    }

    // ==================== Tests de création de documents ====================

    @Test
    public void testCreateOdtDocument_A4() throws Exception {
        String filePath = tempDir.resolve("TestA4.odt").toString();
        odtService.createOdtDocument("Test A4 Document", filePath, "A4");

        File outputFile = new File(filePath);
        assertTrue(outputFile.exists(), "Le fichier ODT A4 doit exister.");
        assertTrue(filePath.endsWith(".odt"), "Le fichier doit avoir l'extension .odt");
        // @TODO assertGreaterThan(0, outputFile.length(), "Le fichier ODT A4 ne doit pas être vide.");

        // Vérifie le contenu du fichier
        try (OdfTextDocument odt = OdfTextDocument.loadDocument(outputFile)) {
            String content = odt.getContentDom().getTextContent();
            assertTrue(content.contains("Test A4 Document"), "Le document doit contenir le texte spécifié.");
        }

        // Vérifie la taille de page
        assertEquals("A4", odtService.getPageSize(filePath), "Le document doit être au format A4.");
    }

    @Test
    public void testCreateOdtDocument_A5() throws Exception {
        String filePath = tempDir.resolve("TestA5.odt").toString();
        odtService.createOdtDocument("Test A5 Document", filePath, "A5");

        File outputFile = new File(filePath);
        assertTrue(outputFile.exists(), "Le fichier ODT A5 doit exister.");
        assertEquals("A5", odtService.getPageSize(filePath), "Le document doit être au format A5.");
    }

    @Test
    public void testCreateOdtDocument_DefaultPageSize() throws Exception {
        String filePath = tempDir.resolve("TestDefault.odt").toString();
        odtService.createOdtDocument("Test Default Document", filePath, "INVALID_SIZE");
        assertEquals("A4", odtService.getPageSize(filePath), "Le document doit être au format A4 par défaut.");
    }

    // ==================== Tests de validation des tailles de page ====================

    @Test
    public void testGetPageSize_A4() throws Exception {
        String filePath = tempDir.resolve("PageSizeA4.odt").toString();
        odtService.createOdtDocument("Test", filePath, "A4");
        assertEquals("A4", odtService.getPageSize(filePath), "La taille de page doit être A4.");
    }

    @Test
    public void testGetPageSize_A5() throws Exception {
        String filePath = tempDir.resolve("PageSizeA5.odt").toString();
        odtService.createOdtDocument("Test", filePath, "A5");
        assertEquals("A5", odtService.getPageSize(filePath), "La taille de page doit être A5.");
    }

    @Test
    public void testGetPageSize_Unknown() throws IOException {
        // Crée un document manuellement sans taille de page définie (cas rare)
        String filePath = tempDir.resolve("PageSizeUnknown.odt").toString();
        OdfTextDocument odt;
		try {
			odt = OdfTextDocument.newTextDocument();
	        odt.newParagraph("Test");
	        odt.save(new File(filePath));
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

        try {
			assertEquals("UNKNOWN", odtService.getPageSize(filePath), "La taille de page doit être UNKNOWN.");
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
    }

    // ==================== Tests de validation des entrées ====================

    @Test
    public void testCreateOdtDocument_NullText() {
        assertThrows(IllegalArgumentException.class, () -> {
            odtService.createOdtDocument(null, tempDir.resolve("null.odt").toString(), "A4");
        }, "Doit lever une exception pour un texte null.");
    }

    @Test
    public void testCreateOdtDocument_EmptyText() {
        assertThrows(IllegalArgumentException.class, () -> {
            odtService.createOdtDocument("", tempDir.resolve("empty.odt").toString(), "A4");
        }, "Doit lever une exception pour un texte vide.");
    }

    @Test
    public void testCreateOdtDocument_NullOutputPath() {
        assertThrows(IllegalArgumentException.class, () -> {
            odtService.createOdtDocument("Test", null, "A4");
        }, "Doit lever une exception pour un chemin null.");
    }

    @Test
    public void testGetPageSize_NullFilePath() {
        assertThrows(IllegalArgumentException.class, () -> {
            odtService.getPageSize(null);
        }, "Doit lever une exception pour un chemin null.");
    }

    @Test
    public void testGetPageSize_InvalidFile() {
        assertThrows(IOException.class, () -> {
            odtService.getPageSize(tempDir.resolve("nonexistent.odt").toString());
        }, "Doit lever une IOException pour un fichier inexistant.");
    }

    // ==================== Tests de vérification du DOM ====================

    @Test
    public void testPageLayoutExistsInDOM() throws Exception {
        String filePath = tempDir.resolve("DOMCheck.odt").toString();
        odtService.createOdtDocument("Test DOM", filePath, "A4");

        // Charge le document et vérifie que le nœud <style:page-layout> existe
        try (OdfTextDocument odt = OdfTextDocument.loadDocument(filePath)) {
            OdfStylesDom stylesDom = odt.getStylesDom();
            Element stylesRoot = stylesDom.getRootElement();
            NodeList pageLayouts = stylesRoot.getElementsByTagNameNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
                "page-layout"
            );
            assertTrue(pageLayouts.getLength() > 0, "Le document doit contenir un nœud <style:page-layout>.");

            // Vérifie que le layout a les bonnes dimensions
            Element pageLayout = (Element) pageLayouts.item(0);
            assertEquals("210mm", pageLayout.getAttribute("fo:page-width"), "La largeur doit être 210mm pour A4.");
            assertEquals("297mm", pageLayout.getAttribute("fo:page-height"), "La hauteur doit être 297mm pour A4.");
        }
    }

    @Test
    public void testMasterPageExistsInDOM() throws Exception {
        String filePath = tempDir.resolve("MasterPageCheck.odt").toString();
        odtService.createOdtDocument("Test Master Page", filePath, "A5");

        // Charge le document et vérifie que le nœud <style:master-page> existe
        try (OdfTextDocument odt = OdfTextDocument.loadDocument(filePath)) {
            OdfStylesDom stylesDom = odt.getStylesDom();
            Element stylesRoot = stylesDom.getRootElement();
            NodeList masterPages = stylesRoot.getElementsByTagNameNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
                "master-page"
            );
            assertTrue(masterPages.getLength() > 0, "Le document doit contenir un nœud <style:master-page>.");

            // Vérifie que la page maître utilise le layout "PM1"
            Element masterPage = (Element) masterPages.item(0);
            assertEquals("PM1", masterPage.getAttribute("style:page-layout-name"), "La page maître doit utiliser PM1.");
        }
    }
}