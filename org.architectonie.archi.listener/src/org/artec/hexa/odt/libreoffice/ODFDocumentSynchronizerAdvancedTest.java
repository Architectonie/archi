package org.artec.hexa.odt.libreoffice;

import java.io.File;
import java.util.Arrays;
import java.util.List;

import org.odftoolkit.odfdom.doc.OdfTextDocument;

public class ODFDocumentSynchronizerAdvancedTest {
    public static void main(String[] args) {
        String homeDir = System.getProperty("user.home");
        String docPath = homeDir + File.separator + "document_hermes_avance.odt";

        try {
            // 1. Créer un document avec styles
            OdfTextDocument doc = ODFDocumentAdvancedUtil.createDocumentWithStyles(docPath);

            // 2. Ajouter un titre
            ODFDocumentAdvancedUtil.addTitle(doc, "Document Projet Hermes - Architecture Logicielle - SDD --- ");

            // 3. Ajouter une section de métadonnées
            ODFDocumentAdvancedUtil.addMetadataSection(
                doc,
                "PRJ-2026-001",
                "Ministère de la Transformation Numérique",
                "Direction Générale des Systèmes d'Information",
                "Jean Dupont",
                "Marie Martin"
            );

            // 4. Ajouter une table des matières
            ODFDocumentAdvancedUtil.addTableOfContents(doc);

            // 5. Ajouter une introduction
            ODFDocumentAdvancedUtil.addIntroduction(
                doc,
                "Ce document décrit l'architecture logicielle du projet Hermes. " +
                "Il couvre les aspects techniques, les choix technologiques et les bonnes pratiques à suivre."
            );

            // 6. Ajouter des sections principales
            ODFDocumentAdvancedUtil.addMainSection(
                doc,
                "Architecture Globale",
                "L'architecture globale du système repose sur une approche modulaire, " +
                "avec une séparation claire entre les couches présentation, métier et données."
            );

            ODFDocumentAdvancedUtil.addMainSection(
                doc,
                "Couche Métier",
                "La couche métier contient la logique applicative et les règles de gestion. " +
                "Elle est implémentée en Java avec Spring Boot."
            );

            // 7. Ajouter une annexe
            ODFDocumentAdvancedUtil.addAnnex(
                doc,
                "Glossaire",
                "Ce glossaire définit les termes techniques utilisés dans ce document. " +
                "Exemple : ODF (OpenDocument Format), API (Application Programming Interface)."
            );

            // 8. Ajouter une table des modifications
            List<String> modifications = Arrays.asList(
                "2026-05-01 | Création du document | Jean Dupont",
                "2026-05-02 | Ajout de la section Architecture Globale | Marie Martin",
                "2026-05-03 | Révision de l'introduction | Jean Dupont"
            );
            ODFDocumentAdvancedUtil.addModificationTable(doc, modifications);

            // 9. Ajouter un pied de page
            ODFDocumentAdvancedUtil.addFooter(doc, "Hermes - Architecture Logicielle");

            // 10. Sauvegarder le document
            doc.save(new File(docPath));

            System.out.println("Document Hermès avancé généré avec succès : " + docPath);

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}