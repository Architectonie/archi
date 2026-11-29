package org.artec.hexa.odt.libreoffice;

import org.artec.base.OrthoSynchro;
import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfContentDom;
import org.odftoolkit.odfdom.dom.element.text.TextSectionElement;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.odftoolkit.odfdom.dom.element.table.TableTableElement;
import org.odftoolkit.odfdom.dom.element.draw.DrawFrameElement;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;
import org.w3c.dom.Element;

import java.io.File;
import java.io.IOException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * FEAT_010 - Intégrer LibreOffice (Hexa Archi)
 * FEAT_011_1. - Génération simple de Document LibreOffice
 * 
 * Utilitaire pour synchroniser du contenu avec des éléments spécifiques (paragraphes, sections, tableaux, figures)
 * dans un document ODF (OpenDocument Text).
 *
 * Gen.0 : Version initiale avec gestion basique des éléments ODF.
 * Gen.1 : Ajout de la capacité GenerationEd pour suivre les versions.
 * Gen.2 : Intégration progressive des concepts OrthoSynchro (ElementEd, VersionEd, etc.).
 *         Préparation pour l'utilisation de ODFElement (Gen.3).
 *         Standardisation des logs avec java.util.logging.
 */
public class ODFDocumentSynchronizer implements OrthoSynchro.GenerationEd {

    private static final String GEN_TAG = "Gen.2";
    private static final Logger LOGGER = Logger.getLogger(ODFDocumentSynchronizer.class.getName());

    @Override
    public String getGenerational() {
        return GEN_TAG;
    }

    // --- Champs existants ---
    private final String documentPath;
    private final String documentName;
    private final Map<String, String> elementContentCache;
    private final Map<String, Date> elementLastModified;

    // Namespaces ODF
    private static final String TEXT_NS = "urn:oasis:names:tc:opendocument:xmlns:text:1.0";
    private static final String TABLE_NS = "urn:oasis:names:tc:opendocument:xmlns:table:1.0";
    private static final String DRAW_NS = "urn:oasis:names:tc:opendocument:xmlns:drawing:1.0";

    // --- Constructeur ---
    public ODFDocumentSynchronizer(String documentName, String documentPath) {
        this.documentName = documentName;
        this.documentPath = documentPath;
        this.elementContentCache = new HashMap<>();
        this.elementLastModified = new HashMap<>();
        LOGGER.info(String.format("[%s] Initialisation ODFDocumentSynchronizer", GEN_TAG));
    }

    // --- Méthodes principales ---
    public void pushContent(String elementId, String content, boolean isOverwrite) throws Exception {
        LOGGER.info(String.format("[%s] pushContent(%s)", GEN_TAG, elementId));
        OdfTextDocument doc = loadDocument();
        Node targetNode = findElementByCustomId(doc, elementId);

        if (targetNode == null) {
            OdfTextParagraph newParagraph = createParagraphWithId(doc, elementId, "Texte_Corps");
            targetNode = newParagraph;
        }

        String currentContent = targetNode.getTextContent();
        String newContent;

        if (isOverwrite) {
            overwriteElementContent(targetNode, content);
            newContent = content; // Le nouveau contenu est simplement `content`
        } else {
            appendToElementContent(targetNode, content);
            newContent = currentContent + "\n" + content; // Le nouveau contenu est l'ancien + le nouveau
        }

        // Mettre à jour le cache avec le contenu REAL du fichier
        elementContentCache.put(elementId, newContent);
        elementLastModified.put(elementId, new Date());
        doc.save(documentPath);
    }

    public Optional<String> pullContent(String elementId) throws Exception {
        LOGGER.info(String.format("[%s] pullContent(%s)", GEN_TAG, elementId));
        if (elementContentCache.containsKey(elementId)) {
            return Optional.of(elementContentCache.get(elementId));
        }

        OdfTextDocument doc = loadDocument();
        Node targetNode = findElementByCustomId(doc, elementId);

        if (targetNode != null) {
            String content = targetNode.getTextContent();
            elementContentCache.put(elementId, content);
            return Optional.of(content);
        }
        return Optional.empty();
    }

    public void syncContent(String elementId, String localContent, Date lastLocalModified) throws Exception {
        LOGGER.info(String.format("[%s] syncContent(%s)", GEN_TAG, elementId));
        Optional<String> remoteContentOpt = pullContent(elementId);
        Date remoteLastModified = elementLastModified.getOrDefault(elementId, new Date(0));

        if (!remoteContentOpt.isPresent()) {
            pushContent(elementId, localContent, true);
        } else {
            String remoteContent = remoteContentOpt.get();
            if (lastLocalModified.after(remoteLastModified)) {
                pushContent(elementId, localContent, true);
            } else if (!remoteContent.equals(localContent)) {
                LOGGER.warning(String.format(
                    "[%s] Conflit détecté pour l'élément : %s\nContenu local : %s\nContenu distant : %s",
                    GEN_TAG, elementId, localContent, remoteContent
                ));
            }
        }
    }

    // --- Méthodes internes ---
    OdfTextDocument loadDocument() throws Exception {
        File file = new File(documentPath);
        if (file.exists()) {
            return OdfTextDocument.loadDocument(file);
        } else {
            OdfTextDocument doc = OdfTextDocument.newTextDocument();
            doc.save(documentPath);
            return doc;
        }
    }

    protected Node findElementByCustomId(OdfTextDocument doc, String customId) throws SAXException, IOException {
        OdfContentDom contentDom = doc.getContentDom();

        // Chercher dans les paragraphes, sections, tableaux, figures
        String[][] elementTypes = {
            {TEXT_NS, "p"},
            {TEXT_NS, "section"},
            {TABLE_NS, "table"},
            {DRAW_NS, "frame"}
        };

        for (String[] elementType : elementTypes) {
            NodeList nodes = contentDom.getElementsByTagNameNS(elementType[0], elementType[1]);
            for (int i = 0; i < nodes.getLength(); i++) {
                Node node = nodes.item(i);
                if (node.getNodeType() == Node.ELEMENT_NODE) {
                    Element element = (Element) node;
                    if (customId.equals(element.getAttribute("data-custom-id"))) {
                        return node;
                    }
                }
            }
        }
        return null;
    }

    protected OdfTextParagraph createParagraphWithId(OdfTextDocument doc, String customId, String styleName) throws Exception {
        OdfTextParagraph paragraph = doc.newParagraph();
        paragraph.setAttribute("data-custom-id", customId);
        paragraph.setStyleName(styleName);
        return paragraph;
    }

    private void overwriteElementContent(Node element, String newContent) {
        if ("text:p".equals(element.getNodeName())) {
            OdfTextParagraph paragraph = (OdfTextParagraph) element;
            paragraph.setTextContent(newContent);
        } else {
            NodeList children = element.getChildNodes();
            for (int i = 0; i < children.getLength(); i++) {
                Node child = children.item(i);
                if ("text:p".equals(child.getNodeName())) {
                    OdfTextParagraph paragraph = (OdfTextParagraph) child;
                    paragraph.setTextContent(newContent);
                    return;
                }
            }
            element.setTextContent(newContent);
        }
    }

    private void appendToElementContent(Node element, String additionalContent) {
        if ("text:p".equals(element.getNodeName())) {
            OdfTextParagraph paragraph = (OdfTextParagraph) element;
            String currentContent = paragraph.getTextContent();
            paragraph.setTextContent(currentContent + "\n" + additionalContent);
        } else {
            String currentContent = element.getTextContent();
            element.setTextContent(currentContent + "\n" + additionalContent);
        }
    }

    // --- Méthodes utilitaires pour les sections, tableaux, etc. ---
    public TextSectionElement createSectionWithId(OdfTextDocument doc, String customId, String name) throws Exception {
        TextSectionElement section = (TextSectionElement) doc.getContentDom()
                .createElementNS(TEXT_NS, "text:section");
        section.setAttribute("data-custom-id", customId);
        section.setAttribute("text:name", name);
        doc.getContentRoot().appendChild(section);
        LOGGER.info(String.format("[%s] Section créée : %s", GEN_TAG, customId));
        return section;
    }

    public void createParagraphInSection(OdfTextDocument doc, String sectionId, String customId, String styleName, String text) throws Exception {
        Node sectionNode = findElementByCustomId(doc, sectionId);
        if (sectionNode == null || !(sectionNode instanceof TextSectionElement)) {
            throw new IllegalArgumentException("Section introuvable : " + sectionId);
        }
        TextSectionElement section = (TextSectionElement) sectionNode;

        OdfTextParagraph paragraph = doc.newParagraph();
        paragraph.setAttribute("data-custom-id", customId);
        paragraph.setStyleName(styleName);
        paragraph.setTextContent(text);

        Node parent = paragraph.getParentNode();
        if (parent != null) {
            parent.removeChild(paragraph);
        }
        section.appendChild(paragraph);
        LOGGER.info(String.format("[%s] Paragraphe créé dans la section %s : %s", GEN_TAG, sectionId, customId));
    }

    public TableTableElement createTableWithId(OdfTextDocument doc, String customId, String name) throws Exception {
        TableTableElement table = (TableTableElement) doc.getContentDom()
                .createElementNS(TABLE_NS, "table:table");
        table.setAttribute("data-custom-id", customId);
        table.setAttribute("table:name", name);
        doc.getContentRoot().appendChild(table);
        LOGGER.info(String.format("[%s] Tableau créé : %s", GEN_TAG, customId));
        return table;
    }

    public DrawFrameElement createFrameWithId(OdfTextDocument doc, String customId, String name) throws Exception {
        DrawFrameElement frame = (DrawFrameElement) doc.getContentDom()
                .createElementNS(DRAW_NS, "draw:frame");
        frame.setAttribute("data-custom-id", customId);
        frame.setAttribute("draw:name", name);
        doc.getContentRoot().appendChild(frame);
        LOGGER.info(String.format("[%s] Frame créé : %s", GEN_TAG, customId));
        return frame;
    }

    // --- Getters ---
    public String getDocumentName() {
        return documentName;
    }

    public String getDocumentPath() {
        return documentPath;
    }

    // --- Méthode de transition pour Gen.3 ---
    /**
     * Méthode de transition pour créer un ODFElement à partir d'un Node existant.
     * Cette méthode sera utilisée dans la Gen.3 pour remplacer progressivement
     * les Maps<String, String> et Maps<String, Date> par des ODFElement.
     */
    protected ODFElement createODFElement(Node node, String elementId) {
        LOGGER.info(String.format("[%s] Création d'un ODFElement : %s", GEN_TAG, elementId));
        return new ODFElement(elementId, node, new Date());
    }
}