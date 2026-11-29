package org.artec.hexa.libreoffice.tests;

import java.io.File;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfContentDom;
import org.odftoolkit.odfdom.dom.element.text.TextPElement;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

public class SimpleODFTest {

	public static void main(String[] args) throws Exception {
		// TODO Auto-generated method stub
		// 1. Créer un document
		OdfTextDocument doc = OdfTextDocument.newTextDocument();

		// 2. Créer un titre avec style
		OdfTextParagraph title = doc.newParagraph("Title");
		title.setTextContent("Mon Vrai Grand Titre");
		title.setStyleName("Titre principal"); // Style défini précédemment
		// Ajouter un attribut personnalisé pour l'identifier
		title.setAttribute("data-custom-id", "mon-titre-unique");
		
		// Récupérer le DOM du document
		OdfContentDom contentDom = doc.getContentDom();

		// Récupérer tous les éléments <text:p> (paragraphes)
		NodeList paragraphNodes = contentDom.getElementsByTagNameNS(
		    "urn:oasis:names:tc:opendocument:xmlns:text:1.0",  // Namespace ODF pour les paragraphes
		    "p"                                             // Nom de la balise
		);

		// Parcourir les paragraphes
		for (int i = 0; i < paragraphNodes.getLength(); i++) {
		    Node node = paragraphNodes.item(i);
		    if (node instanceof TextPElement) {
		        TextPElement paragraph = (TextPElement) node;
		        String id = paragraph.getAttribute("data-custom-id");
		        if ("mon-titre-unique".equals(id)) {
		            // Modifier le contenu du paragraphe
		            paragraph.setTextContent("Nouveau Titre");
		            break;
		        }
		    }
		}
		
		// 3. Créer un simple testxt
		OdfTextParagraph text = doc.newParagraph("Simple Text");
		text.setStyleName("Corps de texte");

		//		// 4. Créer une section
//		TextHElement section;
//		try {
//			section = new TextHElement(doc.get);
//		} catch (Exception e) {
//			// TODO Auto-generated catch block
//			e.printStackTrace();
//		}
//		section.setAttribute("text:name", "introduction");

		// 5. Ajouter la section au document
		// doc.getContentRoot().appendChild(section);

		// 6. Sauvegarder
		String homeDir = System.getProperty("user.home");
		String docPath = homeDir + File.separator + "mon_simple_document.odt";

		doc.save(docPath);
	}

}
