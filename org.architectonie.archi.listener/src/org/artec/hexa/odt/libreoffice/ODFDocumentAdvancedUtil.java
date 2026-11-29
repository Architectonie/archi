package org.artec.hexa.odt.libreoffice;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.element.text.TextBookmarkEndElement;
import org.odftoolkit.odfdom.dom.element.text.TextBookmarkStartElement;
import org.odftoolkit.odfdom.dom.element.text.TextSectionElement;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.w3c.dom.DOMException;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ODFDocumentAdvancedUtil {

    // =============================================
    // Méthodes statiques pour créer un document
    // =============================================

    /**
     * Crée un nouveau document ODF avec les styles de base.
     * @param docPath Chemin pour sauvegarder le document.
     * @return Le document ODF initialisé.
     * @throws Exception 
     */
    public static OdfTextDocument createDocumentWithStyles(String docPath)
            throws Exception {
        OdfTextDocument doc = OdfTextDocument.newTextDocument();
        initializeStyles(doc);
        doc.save(new File(docPath));
        return doc;
    }

    /**
     * Initialise les styles pour un document avancé.
     * @param doc Le document ODF.
     * @throws Exception 
     */
    private static void initializeStyles(OdfTextDocument doc)
            throws IOException, SAXException, DOMException {
        // Styles pour les sections
        Map<String, String> sect1Props = new HashMap<>();
        sect1Props.put("fo:background-color", "#99ccff");  // Préfixe fo: ajouté
        sect1Props.put("style:editable", "false");
        OdfStyleHelper.createAutomaticStyle(doc, "Sect1", "section", sect1Props);

        Map<String, String> sect2Props = new HashMap<>();
        sect2Props.put("style:editable", "false");
        OdfStyleHelper.createAutomaticStyle(doc, "Sect2", "section", sect2Props);

        Map<String, String> sect3Props = new HashMap<>();
        sect3Props.put("fo:background-color", "#dee7e5");  // Préfixe fo: ajouté
        sect3Props.put("text:dont-balance-text-columns", "false");
        sect3Props.put("style:editable", "false");
        OdfStyleHelper.createAutomaticStyle(doc, "Sect3", "section", sect3Props);

        // Styles pour les paragraphes
        OdfStyleHelper.createAutomaticStyle(doc, "P1", "paragraph", new HashMap<>());

        Map<String, String> p2Props = new HashMap<>();
        p2Props.put("fo:tab-stop", "16.997cm right dotted .");
        OdfStyleHelper.createAutomaticStyle(doc, "P2", "paragraph", p2Props);

        Map<String, String> p3Props = new HashMap<>();
        p3Props.put("fo:break-before", "page");
        OdfStyleHelper.createAutomaticStyle(doc, "P3", "paragraph", p3Props);

        Map<String, String> p5Props = new HashMap<>();
        p5Props.put("fo:break-before", "page");
        OdfStyleHelper.createAutomaticStyle(doc, "P5", "paragraph", p5Props);

        OdfStyleHelper.createAutomaticStyle(doc, "P6", "paragraph", new HashMap<>());

        // Style pour le titre principal
        Map<String, String> heading1Props = new HashMap<>();
        heading1Props.put("fo:font-size", "18pt");
        heading1Props.put("fo:font-weight", "bold");
        heading1Props.put("fo:margin-top", "0.5cm");
        heading1Props.put("fo:margin-bottom", "0.3cm");
        OdfStyleHelper.createAutomaticStyle(doc, "Heading_20_1", "paragraph", heading1Props);

        // Style pour les sous-titres
        Map<String, String> heading2Props = new HashMap<>();
        heading2Props.put("fo:font-size", "14pt");
        heading2Props.put("fo:font-weight", "bold");
        heading2Props.put("fo:margin-top", "0.4cm");
        heading2Props.put("fo:margin-bottom", "0.2cm");
        OdfStyleHelper.createAutomaticStyle(doc, "Heading_2", "paragraph", heading2Props);

        // Style Standard
        Map<String, String> standardProps = new HashMap<>();
        standardProps.put("fo:font-size", "12pt");
        OdfStyleHelper.createAutomaticStyle(doc, "Standard", "paragraph", standardProps);

        // Styles pour la TOC
        OdfStyleHelper.createAutomaticStyle(doc, "Contents_20_Heading", "paragraph", new HashMap<>());
        OdfStyleHelper.createAutomaticStyle(doc, "Contents_20_1", "paragraph", new HashMap<>());
        OdfStyleHelper.createAutomaticStyle(doc, "Index_20_Link", "text", new HashMap<>());

        // Style pour les cellules de tableau
        Map<String, String> tableHeaderProps = new HashMap<>();
        tableHeaderProps.put("fo:background-color", "#f0f0f0");
        tableHeaderProps.put("fo:font-weight", "bold");
        tableHeaderProps.put("table:border-model", "collapsing");
        tableHeaderProps.put("table:border", "0.002cm solid #000000");
        tableHeaderProps.put("fo:padding", "0.1cm");
        OdfStyleHelper.createAutomaticStyle(doc, "Cellule_En-tête", "table-cell", tableHeaderProps);

        Map<String, String> tableCellProps = new HashMap<>();
        tableCellProps.put("table:border-model", "collapsing");
        tableCellProps.put("table:border", "0.002cm solid #000000");
        tableCellProps.put("fo:padding", "0.1cm");
        OdfStyleHelper.createAutomaticStyle(doc, "Cellule_Données", "table-cell", tableCellProps);

        // Style pour le pied de page
        Map<String, String> footerProps = new HashMap<>();
        footerProps.put("fo:font-size", "10pt");
        footerProps.put("fo:font-style", "italic");
        footerProps.put("fo:text-align", "center");
        footerProps.put("fo:margin-top", "0.5cm");
        OdfStyleHelper.createAutomaticStyle(doc, "Pied_de_Page", "paragraph", footerProps);
    }
    // =============================================
    // Méthodes statiques pour ajouter du contenu
    // =============================================

    /**
     * Ajoute un titre au document.
     * @param doc Le document ODF.
     * @param title Texte du titre.
     * @throws Exception 
     */
    public static void addTitle(OdfTextDocument doc, String title)
            throws Exception {
        TextSectionElement section = createSectionWithBookmark(doc, "Section_0_Entête", "Sect1", title, "Heading_20_1");
        doc.getContentRoot().appendChild(section);
    }

    /**
     * Ajoute une section de métadonnées au document.
     * @param doc Le document ODF.
     * @param projectNumber Numéro du projet.
     * @param client Client.
     * @param sponsor Sponsor.
     * @param projectManager Chef de projet.
     * @param architect Architecte.
     * @throws Exception 
     */
    public static void addMetadataSection(OdfTextDocument doc, String projectNumber, String client,
            String sponsor, String projectManager, String architect)
            throws Exception {
        TextSectionElement metadataSection = (TextSectionElement) doc.getContentDom()
                .createElementNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:section");
        metadataSection.setAttribute("text:style-name", "Sect3");
        metadataSection.setAttribute("text:name", "Section_Metadata");
        metadataSection.setAttribute("data-custom-id", "metadata_section");

        addEmptyParagraph(doc, metadataSection, "Standard");
        addParagraph(doc, metadataSection, "Document Projet Hermes - Architecture Logicielle --- ", "P6");
        addParagraph(doc, metadataSection, "Métadonnées du ProjetTable des Matières", "P6");
        addEmptyParagraph(doc, metadataSection, "P6");

        Element table = createMetadataTable(doc, projectNumber, client, sponsor, projectManager, architect);
        metadataSection.appendChild(table);

        doc.getContentRoot().appendChild(metadataSection);
    }

    /**
     * Ajoute une table des matières au document.
     * @param doc Le document ODF.
     * @throws Exception 
     */
    public static void addTableOfContents(OdfTextDocument doc)
            throws Exception {
        removeExistingTOC(doc);

        Element toc = createTableOfContentsElement(doc);
        insertTOCAfterFirstElement(doc, toc);
    }

    /**
     * Ajoute une introduction au document.
     * @param doc Le document ODF.
     * @param content Contenu de l'introduction.
     * @throws Exception 
     */
    public static void addIntroduction(OdfTextDocument doc, String content)
            throws Exception {
        TextSectionElement section = createSectionWithBookmark(doc, "Introduction", "Sect3", "Introduction", "P1");
        addParagraph(doc, section, content, "Standard");
        doc.getContentRoot().appendChild(section);
    }

    /**
     * Ajoute une section principale au document.
     * @param doc Le document ODF.
     * @param title Titre de la section.
     * @param content Contenu de la section.
     * @throws Exception 
     */
    public static void addMainSection(OdfTextDocument doc, String title, String content)
            throws Exception {
        String sectionId = "section_" + title.toLowerCase().replace(" ", "_");
        TextSectionElement section = createSectionWithBookmark(doc, title, "Sect3", title, "Heading_2");
        section.setAttribute("data-custom-id", sectionId);
        addParagraph(doc, section, content, "Standard");
        doc.getContentRoot().appendChild(section);
    }

    /**
     * Ajoute une annexe au document.
     * @param doc Le document ODF.
     * @param title Titre de l'annexe.
     * @param content Contenu de l'annexe.
     * @throws Exception 
     */
    public static void addAnnex(OdfTextDocument doc, String title, String content)
            throws Exception {
        String annexId = "annex_" + title.toLowerCase().replace(" ", "_");
        TextSectionElement section = createSectionWithBookmark(doc, "Annexe : " + title, "Sect3", "Annexe : " + title, "Heading_2");
        section.setAttribute("data-custom-id", annexId);
        addParagraph(doc, section, content, "Standard");
        doc.getContentRoot().appendChild(section);
    }

    /**
     * Ajoute un tableau des modifications au document.
     * @param doc Le document ODF.
     * @param modifications Liste des modifications.
     * @throws Exception 
     */
    public static void addModificationTable(OdfTextDocument doc, List<String> modifications)
            throws Exception {
        Element table = createModificationTable(doc, modifications);
        doc.getContentRoot().appendChild(table);
    }

    /**
     * Ajoute un pied de page au document.
     * @param doc Le document ODF.
     * @param projectName Nom du projet.
     * @throws Exception 
     */
    public static void addFooter(OdfTextDocument doc, String projectName)
            throws Exception {
        String footerContent = createFooterContent(projectName);
        OdfTextParagraph footerParagraph = doc.newParagraph();
        footerParagraph.setTextContent(footerContent);
        footerParagraph.setStyleName("Pied_de_Page");
        footerParagraph.setAttribute("data-custom-id", "footer");
        doc.getContentRoot().appendChild(footerParagraph);
    }

    // =============================================
    // Méthodes privées (factorisées)
    // =============================================

    /**
     * Crée une section avec un bookmark et un titre.
     * @param doc Le document ODF.
     * @param sectionName Nom de la section.
     * @param styleName Style de la section.
     * @param titleText Texte du titre.
     * @param titleStyle Style du titre.
     * @return La section créée.
     * @throws Exception 
     */
    private static TextSectionElement createSectionWithBookmark(OdfTextDocument doc, String sectionName,
            String styleName, String titleText, String titleStyle) throws Exception {
        TextSectionElement section = (TextSectionElement) doc.getContentDom()
                .createElementNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:section");
        section.setAttribute("text:style-name", styleName);
        section.setAttribute("text:name", sectionName);

        String bookmarkName = "__RefHeading___Toc" + UUID.randomUUID().toString().replace("-", "_");
        TextBookmarkStartElement bookmarkStart = (TextBookmarkStartElement) doc.getContentDom()
                .createElementNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:bookmark-start");
        bookmarkStart.setAttribute("text:name", bookmarkName);

        OdfTextParagraph titleParagraph = doc.newParagraph();
        titleParagraph.setTextContent(titleText);
        titleParagraph.setStyleName(titleStyle);

        TextBookmarkEndElement bookmarkEnd = (TextBookmarkEndElement) doc.getContentDom()
                .createElementNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:bookmark-end");
        bookmarkEnd.setAttribute("text:name", bookmarkName);

        section.appendChild(bookmarkStart);
        section.appendChild(titleParagraph);
        section.appendChild(bookmarkEnd);

        return section;
    }

    /**
     * Ajoute un paragraphe vide à un conteneur.
     * @param doc Le document ODF.
     * @param container Conteneur parent.
     * @param styleName Style du paragraphe.
     * @throws Exception 
     */
    private static void addEmptyParagraph(OdfTextDocument doc, Element container, String styleName) throws Exception {
        OdfTextParagraph paragraph = doc.newParagraph();
        paragraph.setStyleName(styleName);
        container.appendChild(paragraph);
    }

    /**
     * Ajoute un paragraphe avec du texte à un conteneur.
     * @param doc Le document ODF.
     * @param container Conteneur parent.
     * @param text Texte du paragraphe.
     * @param styleName Style du paragraphe.
     * @throws Exception 
     */
    private static void addParagraph(OdfTextDocument doc, Element container, String text, String styleName) throws Exception {
        OdfTextParagraph paragraph = doc.newParagraph();
        paragraph.setTextContent(text);
        paragraph.setStyleName(styleName);
        container.appendChild(paragraph);
    }

    /**
     * Crée le tableau des métadonnées.
     * @param doc Le document ODF.
     * @param projectNumber Numéro du projet.
     * @param client Client.
     * @param sponsor Sponsor.
     * @param projectManager Chef de projet.
     * @param architect Architecte.
     * @return L'élément tableau créé.
     * @throws Exception 
     */
    private static Element createMetadataTable(OdfTextDocument doc, String projectNumber, String client,
            String sponsor, String projectManager, String architect) throws Exception {
        Element table = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table");
        table.setAttribute("table:name", "Tableau2");
        table.setAttribute("table:style-name", "Tableau2");

        Element column = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-column");
        column.setAttribute("table:style-name", "Tableau2.A");
        table.appendChild(column);

        Element headerRow = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-row");
        String[] headers = {"Champ", "Valeur"};
        for (String header : headers) {
            Element cell = doc.getContentDom().createElementNS(
                    "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-cell");
            cell.setAttribute("table:style-name", "Cellule_En-tête");
            OdfTextParagraph cellParagraph = doc.newParagraph();
            cellParagraph.setTextContent(header);
            cellParagraph.setStyleName("Standard");
            cell.appendChild(cellParagraph);
            headerRow.appendChild(cell);
        }
        table.appendChild(headerRow);

        String[][] metadata = {
            {"N° Projet", projectNumber},
            {"Mandant", client},
            {"Sponsor", sponsor},
            {"Chef de Projet", projectManager},
            {"Architecte", architect}
        };

        for (String[] rowData : metadata) {
            Element row = doc.getContentDom().createElementNS(
                    "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-row");
            for (String cellData : rowData) {
                Element cell = doc.getContentDom().createElementNS(
                        "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-cell");
                cell.setAttribute("table:style-name", "Cellule_Données");
                OdfTextParagraph cellParagraph = doc.newParagraph();
                cellParagraph.setTextContent(cellData);
                cellParagraph.setStyleName("Standard");
                cell.appendChild(cellParagraph);
                row.appendChild(cell);
            }
            table.appendChild(row);
        }

        return table;
    }

    /**
     * Crée l'élément <text:table-of-content> complet.
     * @param doc Le document ODF.
     * @return L'élément TOC créé.
     * @throws Exception 
     */
    private static Element createTableOfContentsElement(OdfTextDocument doc) throws Exception {
        Element toc = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:table-of-content");
        toc.setAttribute("text:style-name", "Sect2");
        toc.setAttribute("text:protected", "true");
        toc.setAttribute("text:name", "Table des matières1");
        toc.setAttribute("data-custom-id", "toc");

        Element tocSource = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:table-of-content-source");
        tocSource.setAttribute("text:outline-level", "10");

        Element tocTitleTemplate = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-title-template");
        tocTitleTemplate.setAttribute("text:style-name", "Contents_20_Heading");
        tocTitleTemplate.setTextContent("Table des matières");
        tocSource.appendChild(tocTitleTemplate);

        for (int level = 1; level <= 10; level++) {
            Element entryTemplate = createTOCEntryTemplate(doc, level);
            tocSource.appendChild(entryTemplate);
        }
        toc.appendChild(tocSource);

        Element tocBody = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-body");

        Element tocTitleSection = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:section");
        tocTitleSection.setAttribute("text:style-name", "Sect2");
        tocTitleSection.setAttribute("text:name", "Table des matières1_Head");
        tocTitleSection.setAttribute("text:protected", "true");

        OdfTextParagraph tocTitleParagraph = doc.newParagraph();
        tocTitleParagraph.setTextContent("Table des matières");
        tocTitleParagraph.setStyleName("P3");
        tocTitleSection.appendChild(tocTitleParagraph);

        tocBody.appendChild(tocTitleSection);
        toc.appendChild(tocBody);

        return toc;
    }

    /**
     * Crée un template pour une entrée de TOC.
     * @param doc Le document ODF.
     * @param level Niveau de l'entrée.
     * @return L'élément template créé.
     * @throws DOMException En cas d'erreur DOM.
     * @throws IOException 
     * @throws SAXException 
     */
    private static Element createTOCEntryTemplate(OdfTextDocument doc, int level) throws DOMException, SAXException, IOException {
        Element entryTemplate = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:table-of-content-entry-template");
        entryTemplate.setAttribute("text:outline-level", String.valueOf(level));
        entryTemplate.setAttribute("text:style-name", "Contents_20_" + level);

        Element linkStart = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-link-start");
        linkStart.setAttribute("text:style-name", "Index_20_Link");

        Element chapter = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-chapter");
        Element text = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-text");
        Element tabStop = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-tab-stop");
        tabStop.setAttribute("style:type", "right");
        tabStop.setAttribute("style:leader-char", ".");

        Element pageNumber = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-page-number");
        Element linkEnd = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:index-entry-link-end");

        entryTemplate.appendChild(linkStart);
        entryTemplate.appendChild(chapter);
        entryTemplate.appendChild(text);
        entryTemplate.appendChild(tabStop);
        entryTemplate.appendChild(pageNumber);
        entryTemplate.appendChild(linkEnd);

        return entryTemplate;
    }

    /**
     * Insère la TOC après le premier élément de <office:text>.
     * @param doc Le document ODF.
     * @param toc Élément TOC à insérer.
     * @throws Exception 
     */
    private static void insertTOCAfterFirstElement(OdfTextDocument doc, Element toc) throws Exception {
        Node firstChild = doc.getContentRoot().getFirstChild();
        if (firstChild != null) {
            doc.getContentRoot().insertBefore(toc, firstChild.getNextSibling());
        } else {
            doc.getContentRoot().appendChild(toc);
        }
    }

    /**
     * Supprime les TOC existantes.
     * @param doc Le document ODF.
     * @throws Exception 
     */
    private static void removeExistingTOC(OdfTextDocument doc) throws Exception {
        NodeList tocList = doc.getContentDom()
                .getElementsByTagNameNS("urn:oasis:names:tc:opendocument:xmlns:text:1.0", "text:table-of-content");
        for (int i = 0; i < tocList.getLength(); i++) {
            Node toc = tocList.item(i);
            doc.getContentRoot().removeChild(toc);
        }
    }

    /**
     * Crée le tableau des modifications.
     * @param doc Le document ODF.
     * @param modifications Liste des modifications.
     * @return L'élément tableau créé.
     * @throws Exception 
     */
    private static Element createModificationTable(OdfTextDocument doc, List<String> modifications) throws Exception {
        Element table = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table");
        table.setAttribute("table:name", "Tableau2");
        table.setAttribute("table:style-name", "Tableau2");

        Element column = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-column");
        column.setAttribute("table:style-name", "Tableau2.A");
        table.appendChild(column);

        Element headerRow = doc.getContentDom().createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-row");
        String[] headers = {"Date", "Description", "Auteur"};
        for (String header : headers) {
            Element cell = doc.getContentDom().createElementNS(
                    "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-cell");
            cell.setAttribute("office:value-type", "string");
            OdfTextParagraph cellParagraph = doc.newParagraph();
            cellParagraph.setTextContent(header);
            cellParagraph.setStyleName("Standard");
            cell.appendChild(cellParagraph);
            headerRow.appendChild(cell);
        }
        table.appendChild(headerRow);

        for (String mod : modifications) {
            String[] parts = mod.split("\\|");
            Element row = doc.getContentDom().createElementNS(
                    "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-row");
            for (String part : parts) {
                Element cell = doc.getContentDom().createElementNS(
                        "urn:oasis:names:tc:opendocument:xmlns:table:1.0", "table:table-cell");
                cell.setAttribute("office:value-type", "string");
                OdfTextParagraph cellParagraph = doc.newParagraph();
                cellParagraph.setTextContent(part.trim());
                cellParagraph.setStyleName("Standard");
                cell.appendChild(cellParagraph);
                row.appendChild(cell);
            }
            table.appendChild(row);
        }

        return table;
    }

    /**
     * Crée le contenu du pied de page.
     * @param projectName Nom du projet.
     * @return Contenu du pied de page.
     */
    private static String createFooterContent(String projectName) {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy");
        return String.format("Projet : %s | Date : %s", projectName, dateFormat.format(new Date()));
    }
}