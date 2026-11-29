package org.artec.hexa.odt.libreoffice;

import org.artec.base.OrthoSynchro;
import org.w3c.dom.Node;
import java.util.Date;
import java.util.Optional;

/**
 * Représente un élément ODF (paragraphe, section, tableau, etc.) avec des capacités
 * de synchronisation, versionnage, observation, fusion, génération, et politique.
 * Implémente les interfaces d'OrthoSynchro pour une intégration modulaire.
 */
public class ODFElement implements
    OrthoSynchro.ElementEd,
    OrthoSynchro.VersionEd,
    OrthoSynchro.ObservEd,
    OrthoSynchro.MergEd,
    OrthoSynchro.GenerationEd,
    OrthoSynchro.PolicyEd,
    OrthoSynchro.HashEd {

    private final String id;               // data-custom-id
    private final Node node;               // Noeud DOM ODF
    private Date lastModified;             // Date de dernière modification
    private String observation;            // Trace standardisée de l'observation
    private String generationalLabel;      // Label de version (ex: "v1.0")
    private OrthoSynchro.SecureHashEd secureHash; // Hash sécurisé des données
    private OrthoSynchro.SecureHashEd policyHash; // Hash de la politique (contexte complet)

    // Constructeur
    public ODFElement(String id, Node node, Date lastModified) {
        this.id = id;
        this.node = node;
        this.lastModified = lastModified;
        this.observation = "Initialisé";
        this.generationalLabel = "v1.0";
        this.secureHash = null;
        this.policyHash = null;
    }

    // --- Implémentation de ElementEd ---
    @Override
    public String getId() {
        return id;
    }

    @Override
    public Optional<String> getProvenanceId() {
        // Exemple : retourner l'ID du document parent si disponible
        return Optional.empty();
    }

    // --- Implémentation de VersionEd ---
    @Override
    public Date getLastModified() {
        return lastModified;
    }

    // --- Implémentation de ObservEd ---
    @Override
    public String getObservation() {
        return observation;
    }

    // --- Implémentation de MergEd ---
    @Override
    public boolean merge(OrthoSynchro.ElementEd remoteElement) {
        if (!(remoteElement instanceof ODFElement)) {
            return false;
        }
        ODFElement remote = (ODFElement) remoteElement;

        // Logique de fusion : ici, on écrase simplement le contenu local par le contenu distant
        // (à adapter selon vos besoins métiers)
        String remoteContent = remote.node.getTextContent();
        this.node.setTextContent(remoteContent);
        this.lastModified = new Date(); // Mise à jour de la date
        this.observation = "Fusionné avec " + remote.getId();
        return true;
    }

    // --- Implémentation de GenerationEd ---
    @Override
    public String getGenerational() {
        return generationalLabel;
    }

    // --- Implémentation de PolicyEd ---
    @Override
    public OrthoSynchro.SecureHashEd getPolicyHash() {
        if (policyHash == null) {
            // Calculer le policyHash à partir du hash des données + métadonnées
            String globalData = (secureHash != null ? secureHash.getHexValue() : "") +
                               lastModified.toString() +
                               id;
            policyHash = OrthoSynchro.SecureHashEd.of("SHA-256", globalData);
        }
        return policyHash;
    }

    // --- Implémentation de HashEd ---
    @Override
    public Optional<OrthoSynchro.SecureHashEd> getHash() {
        return Optional.ofNullable(secureHash);
    }

    @Override
    public void updateHash(String algorithm) {
        String data = node.getTextContent();
        this.secureHash = OrthoSynchro.SecureHashEd.of(algorithm, data);
        this.policyHash = null; // Invalider le policyHash pour forcer un recalcul
        this.observation = "Hash mis à jour avec " + algorithm;
    }

    @Override
    public boolean validateHash() {
        if (secureHash == null) {
            return false;
        }
        String currentData = node.getTextContent();
        return secureHash.matches(currentData);
    }

    // --- Méthodes utilitaires ---
    public Node getNode() {
        return node;
    }

    public void setLastModified(Date lastModified) {
        this.lastModified = lastModified;
    }

    public void setObservation(String observation) {
        this.observation = observation;
    }

    public void setGenerationalLabel(String label) {
        this.generationalLabel = label;
    }
}