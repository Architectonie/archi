package org.artec.hexa.odt.libreoffice;

import java.io.File;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;

public class ODFDocumentSimpleTest {
    public static void main(String[] args) throws Exception {
        try {
            // 1. Créer un document
            OdfTextDocument doc = OdfTextDocument.newTextDocument();

            // 2. Initialiser les styles de base
            ODFDocumentSimpleUtil.initializeBasicStyles(doc);

            // 3. Créer un titre avec style
            OdfTextParagraph title = doc.newParagraph("Title");
            title.setTextContent("Mon Vrai Grand Titre");
            title.setStyleName("Titre principal");
            title.setAttribute("data-custom-id", "mon-titre-unique");

            // 4. Créer un simple texte
            OdfTextParagraph text = doc.newParagraph("Simple Text");
            text.setStyleName("Corps de texte");

            // 5. Modifier le titre via son ID
            ODFDocumentSimpleUtil.modifyParagraphById(doc, "mon-titre-unique", "Nouveau Titre");

            // 6. Sauvegarder
            String homeDir = System.getProperty("user.home");
            String docPath = homeDir + File.separator + "mon_simple_document.odt";
            doc.save(docPath);

            System.out.println("Document simple généré : " + docPath);
        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }
}