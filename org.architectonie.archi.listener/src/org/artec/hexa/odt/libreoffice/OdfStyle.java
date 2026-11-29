package org.artec.hexa.odt.libreoffice;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.w3c.dom.DOMException;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.util.Map;

/**
 * Utilitaire pour créer des styles dans un document ODF.
 */
public class OdfStyle {

    /**
     * Crée un style dans le document.
     * @param document Le document ODF.
     * @param styleName Le nom du style.
     * @param family La famille du style (ex: "paragraph", "table-cell").
     * @param properties Les propriétés du style (clé: nom de la propriété, valeur: valeur).
     * @throws IOException 
     * @throws SAXException 
     * @throws DOMException 
     */
    public static void createStyle(OdfTextDocument document, String styleName, String family, Map<String, String> properties) throws DOMException, SAXException, IOException {
        // Récupérer l'élément <office:document-styles>
        Element documentStyles = document.getDocumentStyles();

        // Récupérer ou créer <office:styles> dans <office:document-styles>
        NodeList stylesList = documentStyles.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "styles");

        Element stylesElement;
        if (stylesList.getLength() > 0) {
            stylesElement = (Element) stylesList.item(0);
        } else {
            // Créer <office:styles>
            stylesElement = document.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:styles");
            documentStyles.appendChild(stylesElement);
        }

        // Créer l'élément de style
        Element styleElement = document.getContentDom().createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:style");
        styleElement.setAttribute("style:name", styleName);
        styleElement.setAttribute("style:family", family);

        // Ajouter les propriétés
        Element styleProperties = document.getContentDom().createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:" + family + "-properties");

        for (Map.Entry<String, String> entry : properties.entrySet()) {
            String propName = entry.getKey();
            String propValue = entry.getValue();

            // Déterminer le namespace et le nom local
            String namespace;
            String localName;

            if (propName.startsWith("fo:")) {
                namespace = "urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0";
                localName = propName.substring(3);
            } else if (propName.startsWith("style:")) {
                namespace = "urn:oasis:names:tc:opendocument:xmlns:style:1.0";
                localName = propName.substring(7);
            } else if (propName.startsWith("table:")) {
                namespace = "urn:oasis:names:tc:opendocument:xmlns:table:1.0";
                localName = propName.substring(7);
            } else {
                // Par défaut, on utilise le namespace FO
                namespace = "urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0";
                localName = propName;
            }

            Element propElement = document.getContentDom().createElementNS(namespace, localName);
            propElement.setTextContent(propValue);
            styleProperties.appendChild(propElement);
        }

        styleElement.appendChild(styleProperties);
        stylesElement.appendChild(styleElement);
    }
}