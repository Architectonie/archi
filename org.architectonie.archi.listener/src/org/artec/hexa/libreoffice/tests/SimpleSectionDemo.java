package org.artec.hexa.libreoffice.tests;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfContentDom;
import org.odftoolkit.odfdom.dom.element.text.TextSectionElement;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.odftoolkit.odfdom.pkg.OdfElement;
import org.w3c.dom.Element;

import java.io.File;

public class SimpleSectionDemo {
    public static void main(String[] args) {
        try {
            String homeDir = System.getProperty("user.home");
            String docPath = homeDir + File.separator + "simple_section.odt";
            
            
            // 1. Créer un nouveau document
            OdfTextDocument doc = null;
            
            try { 
            	doc = OdfTextDocument.loadDocument(docPath);
            }
            catch (Exception ex) {
            	doc = OdfTextDocument.newTextDocument();
            }

            // 2. Créer la section EXACTEMENT comme dans ton exemple            
            OdfContentDom contentDom = doc.getContentDom();

            // 3. Créer <text:section> AVEC LE PRÉFIXE "text:"
            Element section = contentDom.createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0",
                "text:section"  // <-- Ici, on inclut le préfixe dans le nom local
            );
            section.setAttributeNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0",
                "text:name",
                "Ma Section"
            );
            section.setAttributeNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0",
                "text:style-name",
                "Sect1"
            );


            // 5. Ajouter la section au document
            doc.getContentRoot().appendChild(section);
            
            // 3. Créer le paragraphe avec le style P1
            OdfTextParagraph paragraph = doc.newParagraph();
            paragraph.setTextContent("Test");
            paragraph.setStyleName("P1");

            // 4. Ajouter le paragraphe à la section
            section.appendChild(paragraph);



            // 6. Ajouter un paragraphe Standard après la section (comme dans ton exemple)
            OdfTextParagraph standardParagraph = doc.newParagraph("Paragraphe hors section");
            standardParagraph.setStyleName("Standard");
            doc.getContentRoot().appendChild(standardParagraph);

            // 7. Sauvegarder le document

            doc.save(new File(docPath));

            System.out.println("Document généré : " + docPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}