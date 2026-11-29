package org.artec.hexa.odt.libreoffice.intests;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import java.io.File;

public class ODFDomTest {

    public static void main(String[] args) {
        try {
            // Crée un nouveau document texte ODF
            OdfTextDocument odt = OdfTextDocument.newTextDocument();
            odt.addText("This is my very first ODF test (ODT Format)");

            // Chemin vers le répertoire home + nom du fichier
            String homeDir = System.getProperty("user.home");
            String filePath = homeDir + File.separator + "TestUnits" + File.separator  + "MyFilename.odt";

            // Sauvegarde le document
            odt.save(filePath);
            System.out.println("Fichier sauvegardé dans : " + filePath);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}