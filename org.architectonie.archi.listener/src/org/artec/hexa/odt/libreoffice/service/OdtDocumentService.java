package org.artec.hexa.odt.libreoffice.service;

import java.io.File;
import java.io.IOException;

import org.odftoolkit.odfdom.doc.OdfTextDocument;
import org.odftoolkit.odfdom.dom.OdfStylesDom;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Service pour créer et manipuler des documents ODT (OpenDocument Text).
 * Utilise les classes incubator d'odfdom-java 0.13 pour une gestion avancée des
 * styles.
 */
public class OdtDocumentService {

	/**
	 * Crée un document ODT avec du texte et le sauvegarde à l'emplacement spécifié.
	 *
	 * @param text       Texte à ajouter au document (ne peut pas être null).
	 * @param outputPath Chemin de sortie pour sauvegarder le fichier (doit être
	 *                   valide).
	 * @param pageSize   Taille de la page ("A4" ou "A5"). Si invalide, utilise A4
	 *                   par défaut.
	 * @throws IllegalArgumentException Si text ou outputPath est null/vide.
	 * @throws IOException              Si une erreur survient lors de la
	 *                                  sauvegarde.
	 */
	public void createOdtDocument(String text, String outputPath, String pageSize) throws IOException {
		// Validation des entrées
		if (text == null || text.trim().isEmpty()) {
			throw new IllegalArgumentException("Le texte ne peut pas être null ou vide.");
		}
		if (outputPath == null || outputPath.trim().isEmpty()) {
			throw new IllegalArgumentException("Le chemin de sortie ne peut pas être null ou vide.");
		}

		// Crée un nouveau document texte ODF
		OdfTextDocument odt;
		try {
			odt = OdfTextDocument.newTextDocument();

			// Ajoute le texte au document (le paragraphe est automatiquement ajouté au DOM)
			odt.newParagraph(text);

			// Applique le style de page (A4 ou A5)
			applyPageSize(odt, pageSize);

			// Sauvegarde le document
			File outputFile = new File(outputPath);
			if (!outputFile.getParentFile().exists() && !outputFile.getParentFile().mkdirs()) {
				throw new IOException(
						"Impossible de créer le répertoire : " + outputFile.getParentFile().getAbsolutePath());
			}
			odt.save(outputFile);

		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
	}

    /**
     * Applique la taille de page (A4 ou A5) au document en modifiant directement le DOM XML.
     * Alternative à OdfStylePageLayout, plus simple et plus fiable.
     *
     * @param odt      Document ODT (non null).
     * @param pageSize Taille de la page ("A4" ou "A5"). Si invalide, utilise A4 par défaut.
     * @throws IOException 
     * @throws SAXException 
     * @throws IllegalArgumentException Si odt est null.
     */
    private void applyPageSize(OdfTextDocument odt, String pageSize) throws SAXException, IOException {
        if (odt == null) {
            throw new IllegalArgumentException("Le document ne peut pas être null.");
        }

        // 1. Récupère le DOM des styles
        OdfStylesDom stylesDom = odt.getStylesDom();
        Element stylesRoot = stylesDom.getRootElement();

        // 2. Trouve ou crée le nœud <style:page-layout> avec l'ID "PM1"
        NodeList pageLayouts = stylesRoot.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
            "page-layout"
        );

        Element pageLayout = null;
        for (int i = 0; i < pageLayouts.getLength(); i++) {
            Element layout = (Element) pageLayouts.item(i);
            if ("PM1".equals(layout.getAttribute("style:name"))) {
                pageLayout = layout;
                break;
            }
        }

        // Si "PM1" n'existe pas, crée un nouveau nœud <style:page-layout>
        if (pageLayout == null) {
            pageLayout = stylesDom.createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
                "style:page-layout"
            );
            pageLayout.setAttribute("style:name", "PM1");
            stylesRoot.appendChild(pageLayout);
        }

        // 3. Définit les dimensions en fonction de la taille de page
        if ("A5".equalsIgnoreCase(pageSize)) {
            pageLayout.setAttribute("fo:page-width", "148mm");
            pageLayout.setAttribute("fo:page-height", "210mm");
        } else {
            // Format A4 par défaut
            pageLayout.setAttribute("fo:page-width", "210mm");
            pageLayout.setAttribute("fo:page-height", "297mm");
        }

        // 4. Associe le layout à la page maître par défaut
        NodeList masterPages = stylesRoot.getElementsByTagNameNS(
            "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
            "master-page"
        );

        Element masterPage = null;
        for (int i = 0; i < masterPages.getLength(); i++) {
            Element page = (Element) masterPages.item(i);
            if ("Standard".equals(page.getAttribute("style:name"))) {
                masterPage = page;
                break;
            }
        }

        // Si "Standard" n'existe pas, crée un nouveau nœud <style:master-page>
        if (masterPage == null) {
            masterPage = stylesDom.createElementNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
                "style:master-page"
            );
            masterPage.setAttribute("style:name", "Standard");
            masterPage.setAttribute("style:page-layout-name", "PM1");
            stylesRoot.appendChild(masterPage);
        } else {
            // Associe le layout "PM1" à la page maître "Standard"
            masterPage.setAttribute("style:page-layout-name", "PM1");
        }
    }

    /**
     * Récupère la taille de page d'un document ODT existant.
     *
     * @param filePath Chemin vers le fichier ODT (doit être valide).
     * @return La taille de page ("A4", "A5", ou "UNKNOWN" si non déterminable).
     * @throws Exception 
     * @throws IllegalArgumentException Si filePath est null/vide.
     */
    public String getPageSize(String filePath) throws Exception {
        if (filePath == null || filePath.trim().isEmpty()) {
            throw new IllegalArgumentException("Le chemin du fichier ne peut pas être null ou vide.");
        }

        try (OdfTextDocument odt = OdfTextDocument.loadDocument(filePath)) {
            OdfStylesDom stylesDom = odt.getStylesDom();
            Element stylesRoot = stylesDom.getRootElement();

            // Trouve le nœud <style:page-layout> avec l'ID "PM1"
            NodeList pageLayouts = stylesRoot.getElementsByTagNameNS(
                "urn:oasis:names:tc:opendocument:xmlns:style:1.0",
                "page-layout"
            );

            for (int i = 0; i < pageLayouts.getLength(); i++) {
                Element layout = (Element) pageLayouts.item(i);
                if ("PM1".equals(layout.getAttribute("style:name"))) {
                    String width = layout.getAttribute("fo:page-width");
                    String height = layout.getAttribute("fo:page-height");
                    if ("148mm".equals(width) && "210mm".equals(height)) {
                        return "A5";
                    } else if ("210mm".equals(width) && "297mm".equals(height)) {
                        return "A4";
                    }
                }
            }
        }
        return "UNKNOWN";
    }
}