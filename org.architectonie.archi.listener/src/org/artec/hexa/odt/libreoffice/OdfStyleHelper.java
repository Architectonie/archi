package org.artec.hexa.odt.libreoffice;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.w3c.dom.DOMException;
import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

public class OdfStyleHelper {

    // Mapping des propriétés sans préfixe vers leur version préfixée
    private static final Map<String, String> PROPERTY_PREFIX_MAP = new HashMap<>();

    static {
        // Propriétés FO (XSL-FO)
        PROPERTY_PREFIX_MAP.put("background-color", "fo:background-color");
        PROPERTY_PREFIX_MAP.put("font-size", "fo:font-size");
        PROPERTY_PREFIX_MAP.put("font-weight", "fo:font-weight");
        PROPERTY_PREFIX_MAP.put("font-style", "fo:font-style");
        PROPERTY_PREFIX_MAP.put("font-family", "fo:font-family");
        PROPERTY_PREFIX_MAP.put("margin-top", "fo:margin-top");
        PROPERTY_PREFIX_MAP.put("margin-bottom", "fo:margin-bottom");
        PROPERTY_PREFIX_MAP.put("margin-left", "fo:margin-left");
        PROPERTY_PREFIX_MAP.put("margin-right", "fo:margin-right");
        PROPERTY_PREFIX_MAP.put("text-align", "fo:text-align");
        PROPERTY_PREFIX_MAP.put("text-indent", "fo:text-indent");
        PROPERTY_PREFIX_MAP.put("break-before", "fo:break-before");
        PROPERTY_PREFIX_MAP.put("tab-stop", "fo:tab-stop");
        PROPERTY_PREFIX_MAP.put("color", "fo:color");
        PROPERTY_PREFIX_MAP.put("padding", "fo:padding");

        // Propriétés style:
        PROPERTY_PREFIX_MAP.put("editable", "style:editable");
        PROPERTY_PREFIX_MAP.put("dont-balance-text-columns", "text:dont-balance-text-columns");
        PROPERTY_PREFIX_MAP.put("parent-style-name", "style:parent-style-name");
        PROPERTY_PREFIX_MAP.put("family", "style:family");
        PROPERTY_PREFIX_MAP.put("border-model", "table:border-model");
        PROPERTY_PREFIX_MAP.put("border", "table:border");
        PROPERTY_PREFIX_MAP.put("rel-width", "style:rel-width");
        PROPERTY_PREFIX_MAP.put("start-indent", "fo:start-indent");
        PROPERTY_PREFIX_MAP.put("end-indent", "fo:end-indent");
        PROPERTY_PREFIX_MAP.put("column-count", "fo:column-count");
        PROPERTY_PREFIX_MAP.put("column-gap", "fo:column-gap");
    }

    /**
     * Crée un style dans <office:document-styles> (styles globaux).
     * @param doc Le document ODF.
     * @param styleName Nom du style.
     * @param family Famille du style (ex: "paragraph", "section", "table").
     * @param properties Propriétés du style (clé: nom avec ou sans préfixe, ex: "fo:font-size" ou "font-size").
     * @throws IOException En cas d'erreur d'E/S.
     * @throws SAXException En cas d'erreur de parsing XML.
     */
    public static void createDocumentStyle(OdfTextDocument doc, String styleName, String family, Map<String, String> properties)
            throws IOException, SAXException {
        try {
            Element stylesElement = getOrCreateDocumentStyles(doc);
            createStyleElement(doc, stylesElement, styleName, family, properties);
        } catch (DOMException e) {
            throw new RuntimeException("Erreur DOM lors de la création du style", e);
        }
    }

    /**
     * Crée un style dans <office:automatic-styles> (styles automatiques).
     * @param doc Le document ODF.
     * @param styleName Nom du style.
     * @param family Famille du style (ex: "paragraph", "section").
     * @param properties Propriétés du style (clé: nom avec ou sans préfixe).
     * @throws IOException En cas d'erreur d'E/S.
     * @throws SAXException En cas d'erreur de parsing XML.
     */
    public static void createAutomaticStyle(OdfTextDocument doc, String styleName, String family, Map<String, String> properties)
            throws IOException, SAXException {
        try {
            Element automaticStyles = getOrCreateAutomaticStyles(doc);
            createStyleElement(doc, automaticStyles, styleName, family, properties);
        } catch (DOMException e) {
            throw new RuntimeException("Erreur DOM lors de la création du style", e);
        }
    }

    /**
     * Crée un style de section avec des colonnes dans <office:automatic-styles>.
     * @param doc Le document ODF.
     * @param styleName Nom du style.
     * @param editable Si la section est éditable.
     * @param backgroundColor Couleur de fond (ex: "#2a6099" ou null).
     * @param columns Nombre de colonnes.
     * @param columnGap Espacement entre les colonnes (ex: "0.497cm").
     * @param columnWidths Largeurs relatives des colonnes (ex: ["32767*", "32768*"]).
     * @param columnIndents Indents des colonnes (ex: [["0cm", "0.248cm"], ["0.248cm", "0cm"]]).
     * @throws IOException En cas d'erreur d'E/S.
     * @throws SAXException En cas d'erreur de parsing XML.
     * @throws DOMException En cas d'erreur DOM.
     */
    public static void createSectionStyleWithColumns(
        OdfTextDocument doc,
        String styleName,
        boolean editable,
        String backgroundColor,
        int columns,
        String columnGap,
        String[] columnWidths,
        String[][] columnIndents
    ) throws IOException, SAXException, DOMException {
        Document dom = doc.getContentDom();
        Element automaticStyles = getOrCreateAutomaticStyles(doc);

        Element style = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:style");
        style.setAttribute("style:name", styleName);
        style.setAttribute("style:family", "section");

        Element sectionProps = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:section-properties");
        sectionProps.setAttribute("style:editable", String.valueOf(editable));
        if (backgroundColor != null) {
            sectionProps.setAttribute("fo:background-color", backgroundColor);
        }
        sectionProps.setAttribute("text:dont-balance-text-columns", "false");

        if (columns > 0) {
            Element columnsElement = dom.createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:columns");
            columnsElement.setAttribute("fo:column-count", String.valueOf(columns));
            columnsElement.setAttribute("fo:column-gap", columnGap);

            for (int i = 0; i < columns; i++) {
                Element column = dom.createElementNS(
                    "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:column");
                column.setAttribute("style:rel-width", columnWidths[i]);
                column.setAttribute("fo:start-indent", columnIndents[i][0]);
                column.setAttribute("fo:end-indent", columnIndents[i][1]);
                columnsElement.appendChild(column);
            }
            sectionProps.appendChild(columnsElement);
        }

        Element bgImage = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:background-image");
        sectionProps.appendChild(bgImage);

        style.appendChild(sectionProps);
        automaticStyles.appendChild(style);
    }

    // =============================================
    // Méthodes privées
    // =============================================

    /**
     * Crée un élément de style et l'ajoute à un conteneur.
     * @throws IOException 
     * @throws SAXException 
     */
    private static void createStyleElement(
        OdfTextDocument doc,
        Element containerElement,
        String styleName,
        String family,
        Map<String, String> properties
    ) throws DOMException, SAXException, IOException {
        Document dom = doc.getContentDom();
        Element styleElement = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0", "style:style");
        styleElement.setAttribute("style:name", styleName);
        styleElement.setAttribute("style:family", family);

        // Créer les propriétés (ex: <style:paragraph-properties>)
        Element styleProps = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
            "style:" + family + "-properties"
        );

        // Ajouter chaque propriété avec son préfixe
        for (Map.Entry<String, String> entry : properties.entrySet()) {
            String propName = entry.getKey();
            String propValue = entry.getValue();

            // Ajouter le préfixe si nécessaire
            String qualifiedPropName = PROPERTY_PREFIX_MAP.getOrDefault(propName, propName);

            String[] parts = qualifiedPropName.split(":", 2);
            String prefix = parts[0];
            String localName = parts.length > 1 ? parts[1] : parts[0];

            Element propElement = dom.createElementNS(
                getNamespaceForPrefix(prefix),
                localName
            );
            propElement.setTextContent(propValue);
            styleProps.appendChild(propElement);
        }

        styleElement.appendChild(styleProps);
        containerElement.appendChild(styleElement);
    }

    private static Element getOrCreateDocumentStyles(OdfTextDocument doc) throws DOMException, SAXException, IOException {
        Document dom = doc.getContentDom();
        Element root = dom.getDocumentElement();

        NodeList documentStylesList = root.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:document-styles");

        if (documentStylesList.getLength() > 0) {
            return (Element) documentStylesList.item(0);
        }

        Element documentStyles = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:document-styles");
        root.appendChild(documentStyles);
        return documentStyles;
    }

    private static Element getOrCreateAutomaticStyles(OdfTextDocument doc) throws DOMException, SAXException, IOException {
        Document dom = doc.getContentDom();
        Element root = dom.getDocumentElement();

        NodeList automaticStylesList = root.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:automatic-styles");

        if (automaticStylesList.getLength() > 0) {
            return (Element) automaticStylesList.item(0);
        }

        Element automaticStyles = dom.createElementNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:automatic-styles");

        Node fontFaceDecls = root.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:font-face-decls").item(0);

        if (fontFaceDecls != null) {
            root.insertBefore(automaticStyles, fontFaceDecls.getNextSibling());
        } else {
            Node body = root.getElementsByTagNameNS(
                "urn:oasis:names:tc:opendocument:xmlns:office:1.0", "office:body").item(0);
            if (body != null) {
                root.insertBefore(automaticStyles, body);
            } else {
                root.appendChild(automaticStyles);
            }
        }
        return automaticStyles;
    }

    private static String getNamespaceForPrefix(String prefix) {
        switch (prefix) {
            case "fo": return "urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0";
            case "style": return "urn:oasis:names:tc:opendocument:xmlns:style:1.0";
            case "table": return "urn:oasis:names:tc:opendocument:xmlns:table:1.0";
            case "text": return "urn:oasis:names:tc:opendocument:xmlns:text:1.0";
            case "loext": return "urn:org:documentfoundation:names:experimental:office:xmlns:loext:1.0";
            default: return "urn:oasis:names:tc:opendocument:xmlns:xsl-fo-compatible:1.0";
        }
    }
}