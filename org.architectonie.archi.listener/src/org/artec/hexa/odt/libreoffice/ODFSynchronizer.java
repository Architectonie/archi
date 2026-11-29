package org.artec.hexa.odt.libreoffice;

import org.artec.base.OrthoSynchro;
import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.incubator.doc.text.OdfTextParagraph;
import org.w3c.dom.Node;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * FEAT_010 - Intégrer LibreOffice (Hexa Archi)
 * FEAT_010_2. - Génération de Document LibreOffice basée sur OrthoSynchro
 *
 * Spécialisation de ODFDocumentSynchronizer pour utiliser les interfaces OrthoSynchro.
 * Cette classe gère les éléments ODF comme des entités SynchronizEd, avec support pour
 * les capacités de versionnage, observation, fusion, génération, et politique.
 *
 * Gen.3 : Utilisation de ODFElement (implémentant SynchronizEd) pour une gestion
 *         modulaire et extensible des éléments ODF.
 */
public class ODFSynchronizer extends ODFDocumentSynchronizer implements OrthoSynchro.GenerationEd {

    private static final String GEN_TAG = "Gen.3";
    private static final Logger LOGGER = Logger.getLogger(ODFSynchronizer.class.getName());

    // Cache des éléments ODF en tant qu'entités SynchronizEd
    private final Map<String, ODFElement> synchronizEdElementsCache;

    @Override
    public String getGenerational() {
        return GEN_TAG;
    }

    // --- Constructeur ---
    public ODFSynchronizer(String documentName, String documentPath) {
        super(documentName, documentPath);
        this.synchronizEdElementsCache = new HashMap<>();
        LOGGER.info(String.format("[%s] Initialisation ODFSynchronizer", GEN_TAG));
    }

    // --- Méthodes principales basées sur SynchronizEd ---

    /**
     * Pousse du contenu dans un élément ODF en utilisant le protocole SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @param content Contenu à insérer.
     * @param isOverwrite Si true, écrase le contenu existant. Sinon, ajoute le contenu.
     * @throws Exception En cas d'erreur d'accès au document.
     */
    @Override
    public void pushContent(String elementId, String content, boolean isOverwrite) throws Exception {
        LOGGER.info(String.format("[%s] pushContent (SynchronizEd) : %s", GEN_TAG, elementId));
        OdfTextDocument doc = loadDocument();
        ODFElement element = getOrCreateSynchronizEdElement(doc, elementId);

        if (isOverwrite) {
            element.getNode().setTextContent(content);
            element.setObservation("Contenu écrasé via SynchronizEd");
        } else {
            String currentContent = element.getNode().getTextContent();
            element.getNode().setTextContent(currentContent + "\n" + content);
            element.setObservation("Contenu ajouté via SynchronizEd");
        }

        element.setLastModified(new Date());
        doc.save(getDocumentPath());
    }

    /**
     * Récupère le contenu d'un élément ODF en utilisant le protocole SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @return Optional contenant le contenu, ou vide si l'élément n'existe pas.
     * @throws Exception En cas d'erreur d'accès au document.
     */
    @Override
    public Optional<String> pullContent(String elementId) throws Exception {
        LOGGER.info(String.format("[%s] pullContent (SynchronizEd) : %s", GEN_TAG, elementId));
        ODFElement element = synchronizEdElementsCache.get(elementId);

        if (element == null) {
            OdfTextDocument doc = loadDocument();
            Node targetNode = findElementByCustomId(doc, elementId);
            if (targetNode != null) {
                element = createODFElement(targetNode, elementId);
                synchronizEdElementsCache.put(elementId, element);
            }
        }

        if (element != null) {
            String content = element.getNode().getTextContent();
            return Optional.ofNullable(content.isEmpty() ? null : content);
        }
        return Optional.empty();
    }

    /**
     * Synchronise le contenu d'un élément local avec sa version distante en utilisant SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @param localContent Contenu local à synchroniser.
     * @param lastLocalModified Date de dernière modification locale.
     * @throws Exception En cas d'erreur d'accès au document.
     */
    @Override
    public void syncContent(String elementId, String localContent, Date lastLocalModified) throws Exception {
        LOGGER.info(String.format("[%s] syncContent (SynchronizEd) : %s", GEN_TAG, elementId));
        ODFElement element = getOrCreateSynchronizEdElement(loadDocument(), elementId);
        Date remoteLastModified = element.getLastModified();

        if (lastLocalModified.after(remoteLastModified)) {
            // Le contenu local est plus récent : pousser les changements
            element.getNode().setTextContent(localContent);
            element.setLastModified(lastLocalModified);
            element.setObservation("Synchronisé : contenu local plus récent");
        } else if (!element.getNode().getTextContent().equals(localContent)) {
            // Conflit détecté : utiliser la capacité MergEd de l'élément
            ODFElement remoteElement = createODFElement(element.getNode(), elementId);
            remoteElement.setLastModified(remoteLastModified);
            if (!element.merge(remoteElement)) {
                LOGGER.warning(String.format(
                    "[%s] Conflit non résolu pour l'élément : %s\nContenu local : %s\nContenu distant : %s",
                    GEN_TAG, elementId, localContent, element.getNode().getTextContent()
                ));
            }
        }
        loadDocument().save(getDocumentPath());
    }

    // --- Méthodes utilitaires pour SynchronizEd ---
    /**
     * Récupère ou crée un élément ODF en tant qu'entité SynchronizEd.
     */
    private ODFElement getOrCreateSynchronizEdElement(OdfTextDocument doc, String elementId) throws Exception {
        if (synchronizEdElementsCache.containsKey(elementId)) {
            return synchronizEdElementsCache.get(elementId);
        }

        Node targetNode = findElementByCustomId(doc, elementId);
        if (targetNode == null) {
            OdfTextParagraph newParagraph = createParagraphWithId(doc, elementId, "Texte_Corps");  
            targetNode = newParagraph;
        }

        ODFElement element = createODFElement(targetNode, elementId);
        synchronizEdElementsCache.put(elementId, element);
        return element;
    }

    // --- Méthodes pour exploiter les capacités OrthoSynchro ---
    /**
     * Récupère un élément ODF en tant qu'entité SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @return Optional contenant l'élément SynchronizEd, ou vide si non trouvé.
     */
    public Optional<ODFElement> getSynchronizEdElement(String elementId) throws Exception {
        ODFElement element = synchronizEdElementsCache.get(elementId);
        if (element == null) {
            OdfTextDocument doc = loadDocument();
            Node targetNode = findElementByCustomId(doc, elementId);
            if (targetNode != null) {
                element = createODFElement(targetNode, elementId);
                synchronizEdElementsCache.put(elementId, element);
            }
        }
        return Optional.ofNullable(element);
    }

    /**
     * Met à jour le hash d'un élément SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @param algorithm Algorithme de hachage (ex: "SHA-256").
     */
    public void updateElementHash(String elementId, String algorithm) throws Exception {
        Optional<ODFElement> elementOpt = getSynchronizEdElement(elementId);
        if (elementOpt.isPresent() && elementOpt.get() instanceof OrthoSynchro.HashEd) {
            OrthoSynchro.HashEd hashEdElement = (OrthoSynchro.HashEd) elementOpt.get();
            hashEdElement.updateHash(algorithm);
        } else {
            LOGGER.warning(String.format("[%s] L'élément %s n'implémente pas HashEd", GEN_TAG, elementId));
        }
    }

    /**
     * Valide le hash d'un élément SynchronizEd.
     * @param elementId ID unique de l'élément.
     * @return true si le hash est valide, false sinon.
     */
    public boolean validateElementHash(String elementId) throws Exception {
        Optional<ODFElement> elementOpt = getSynchronizEdElement(elementId);
        if (elementOpt.isPresent() && elementOpt.get() instanceof OrthoSynchro.HashEd) {
            OrthoSynchro.HashEd hashEdElement = (OrthoSynchro.HashEd) elementOpt.get();
            return hashEdElement.validateHash();
        }
        return false;
    }

    // --- Getters supplémentaires ---
    public Map<String, ODFElement> getSynchronizEdElementsCache() {
        return synchronizEdElementsCache;
    }
}