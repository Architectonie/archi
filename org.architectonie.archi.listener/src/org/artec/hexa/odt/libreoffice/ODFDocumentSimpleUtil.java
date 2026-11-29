package org.artec.hexa.odt.libreoffice;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfContentDom;
import org.odftoolkit.odfdom.dom.element.text.TextPElement;
import org.odftoolkit.odfdom.dom.element.text.TextSectionElement;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.w3c.dom.DOMException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class ODFDocumentSimpleUtil {

    /**
     * Modifie un paragraphe par son ID personnalisé.
     * @param doc Le document ODF.
     * @param customId L'ID personnalisé du paragraphe.
     * @param newContent Le nouveau contenu du paragraphe.
     * @throws DOMException En cas d'erreur DOM.
     * @throws IOException 
     * @throws SAXException 
     */
    public static void modifyParagraphById(OdfTextDocument doc, String customId, String newContent)
            throws DOMException, SAXException, IOException {
        OdfContentDom contentDom = doc.getContentDom();
        NodeList paragraphNodes = contentDom.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "p"
        );

        for (int i = 0; i < paragraphNodes.getLength(); i++) {
            Node node = paragraphNodes.item(i);
            if (node instanceof TextPElement) {
                TextPElement paragraph = (TextPElement) node;
                String id = paragraph.getAttribute("data-custom-id");
                if (customId.equals(id)) {
                    paragraph.setTextContent(newContent);
                    break;
                }
            }
        }
    }

    /**
     * Crée une section simple avec un nom et un style.
     * @param doc Le document ODF.
     * @param sectionName Nom de la section.
     * @param styleName Style de la section.
     * @return L'élément section créé.
     * @throws DOMException En cas d'erreur DOM.
     * @throws IOException 
     * @throws SAXException 
     */
    public static TextSectionElement createSimpleSection(OdfTextDocument doc, String sectionName, String styleName)
            throws DOMException, SAXException, IOException {
        TextSectionElement section = (TextSectionElement) doc.getContentDom()
                .createElementNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:section");
        section.setAttribute("text:name", sectionName);
        if (styleName != null) {
            section.setAttribute("text:style-name", styleName);
        }
        return section;
    }

    /**
     * Ajoute un paragraphe à un conteneur.
     * @param doc Le document ODF.
     * @param container Conteneur parent (section ou document).
     * @param text Texte du paragraphe.
     * @param styleName Style du paragraphe.
     * @return Le paragraphe créé.
     * @throws Exception 
     */
    public static OdfTextParagraph addParagraph(OdfTextDocument doc, Element container, String text, String styleName)
            throws Exception {
        OdfTextParagraph paragraph = doc.newParagraph();
        paragraph.setTextContent(text);
        if (styleName != null) {
            paragraph.setStyleName(styleName);
        }
        container.appendChild(paragraph);
        return paragraph;
    }

    /**
     * Initialise les styles de base pour un document simple.
     * @param doc Le document ODF.
     * @throws Exception 
     */
    public static void initializeBasicStyles(OdfTextDocument doc)
            throws Exception {
        Map<String, String> titleProps = new HashMap<>();
        titleProps.put("fo:font-size", "18pt");
        titleProps.put("fo:font-weight", "bold");
        OdfStyleHelper.createAutomaticStyle(doc, "Titre principal", "paragraph", titleProps);

        Map<String, String> bodyProps = new HashMap<>();
        bodyProps.put("fo:font-size", "12pt");
        OdfStyleHelper.createAutomaticStyle(doc, "Corps de texte", "paragraph", bodyProps);
    }
}