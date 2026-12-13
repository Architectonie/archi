package org.architectonie.archi.mcp;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;

import org.artec.archi.model.ArcArchiModelRegistry;
import org.artec.archi.model.feature.ArcFeatureId;
import org.artec.archi.model.feature.ArcFeatures;
import org.artec.mcp.McpServer;
import org.artec.mcp.adapter.in.mcp.McpHttpAdapter;
import org.artec.mcp.adapter.out.security.KeyringSecurityAdapter;
import org.artec.mcp.session.McpSessionManager;
import org.eclipse.equinox.security.storage.ISecurePreferences;
import org.eclipse.equinox.security.storage.SecurePreferencesFactory;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;

/**
 * Cycle de vie du serveur MCP embarqué (FEAT_032 / FEAT_032.1) dans le plugin Architectonie.
 *
 * <ul>
 *   <li>Démarre/arrête le serveur HTTP loopback ({@link McpHttpAdapter}) selon le toggle
 *       {@link ArcFeatureId#FEAT_032_MCP_ACP} ;</li>
 *   <li><b>Entretient le registre d'ensembles de modèles</b> ({@link ArcArchiModelRegistry}, FEAT_033) :
 *       un {@link PropertyChangeListener} sur {@link IEditorModelManager} ajoute les modèles à
 *       l'ouverture ({@code PROPERTY_MODEL_OPENED}) et les retire à la fermeture
 *       ({@code PROPERTY_MODEL_REMOVED}) — les « bonnes commandes » de retrait sont donc posées
 *       ici, au même endroit que l'ajout ;</li>
 *   <li>{@link #resync()} resynchronise le registre avec les modèles réellement connus d'Archi.</li>
 * </ul>
 *
 * Secret du compte privilégié : lu au keyring via {@code SecurePreferences} (Equinox), jamais en dur.
 */
public class ArcMcpServerLifecycle {

    private static final class Holder {
        static final ArcMcpServerLifecycle INSTANCE = new ArcMcpServerLifecycle();
    }

    public static ArcMcpServerLifecycle getInstance() {
        return Holder.INSTANCE;
    }

    private final ArcArchiModelRegistry modelRegistry = new ArcArchiModelRegistry("archimate-model-set", "Ensemble modèles Archi");
    private McpHttpAdapter httpAdapter;
    private McpSessionManager sessionManager;
    private int port = -1;
    private PropertyChangeListener modelListener;

    private ArcMcpServerLifecycle() {
    }

    /** @return le registre d'ensembles de modèles entretenu par ce lifecycle */
    public ArcArchiModelRegistry getModelRegistry() {
        return modelRegistry;
    }

    /** @return le port loopback du serveur MCP, ou -1 s'il n'est pas démarré */
    public int getPort() {
        return port;
    }

    /** Démarre le serveur MCP si la feature FEAT_032 est active ; pose les listeners de modèles. */
    public synchronized void start() {
        if (!ArcFeatures.isActive(ArcFeatureId.FEAT_032_MCP_ACP)) {
            return;
        }
        if (httpAdapter != null) {
            return; // déjà démarré
        }
        try {
            // Contrat keyring partagé (artec-mcp) : node "architectonie/mcp", clé "privilegedToken".
            ISecurePreferences node = SecurePreferencesFactory.getDefault()
                    .node(org.artec.mcp.adapter.out.security.McpSecurityConstants.KEYRING_NODE);
            KeyringSecurityAdapter security = new KeyringSecurityAdapter(
                    () -> {
                        try {
                            String t = node.get(org.artec.mcp.adapter.out.security.McpSecurityConstants.KEYRING_KEY_PRIVILEGED_TOKEN, null);
                            if (t != null && !t.isBlank()) {
                                return t;
                            }
                        } catch (Exception ignored) {
                        }
                        // Fallback : keyring OS (libsecret) via secret-tool — même entrée que le CLI.
                        return org.artec.mcp.adapter.out.security.OsKeyringTokenReader.readToken();
                    }, org.artec.mcp.adapter.out.security.McpSecurityConstants.PRIVILEGED_SUBJECT);
            sessionManager = new McpSessionManager(security);
            // Journal partagé ET persisté (JSONL) : relu à la réouverture de la vue / au restart.
            String journalPath = System.getProperty("artec.mcp.journal.file",
                    org.artec.mcp.McpInteractionJournal.DEFAULT_JOURNAL_FILE);
            org.artec.mcp.McpInteractionJournal journal = new org.artec.mcp.McpInteractionJournal(
                    org.artec.mcp.McpInteractionJournal.MAX_ENTRIES, new java.io.File(journalPath));
            McpServer server = new McpServer(new ArcModelAdapter(), journal);
            httpAdapter = new McpHttpAdapter(server, security, journal);
            try {
                port = httpAdapter.start(org.artec.mcp.adapter.out.security.McpSecurityConstants.MCP_PORT); // 20100 stabilisé
            } catch (java.io.IOException portOccupe) {
                // repli : port éphémère si 20100 est déjà pris (la vue lit de toute façon getPort())
                port = httpAdapter.start(0);
            }

            // Listeners d'entretien du registre : ajout à l'ouverture, retrait à la fermeture.
            modelListener = this::onModelEvent;
            IEditorModelManager.INSTANCE.addPropertyChangeListener(modelListener);
            resync();
        } catch (Exception e) {
            stop();
            throw new IllegalStateException("démarrage serveur MCP impossible: " + e.getMessage(), e);
        }
    }

    /** Arrête le serveur et retire les listeners (bonnes commandes de retrait). */
    public synchronized void stop() {
        if (modelListener != null) {
            IEditorModelManager.INSTANCE.removePropertyChangeListener(modelListener);
            modelListener = null;
        }
        if (httpAdapter != null) {
            httpAdapter.stop();
            httpAdapter = null;
            port = -1;
        }
        sessionManager = null;
    }

    /** Resynchronise le registre avec les modèles réellement connus d'Archi. */
    public ArcArchiModelRegistry.ResyncReport resync() {
        return modelRegistry.resync(IEditorModelManager.INSTANCE.getModels());
    }

    private void onModelEvent(PropertyChangeEvent event) {
        if (IEditorModelManager.PROPERTY_MODEL_OPENED.equals(event.getPropertyName())
                || IEditorModelManager.PROPERTY_MODEL_LOADED.equals(event.getPropertyName())
                || IEditorModelManager.PROPERTY_MODEL_CREATED.equals(event.getPropertyName())) {
            if (event.getNewValue() instanceof IArchimateModel m) {
                modelRegistry.addModel(m);
            }
        } else if (IEditorModelManager.PROPERTY_MODEL_REMOVED.equals(event.getPropertyName())) {
            if (event.getOldValue() instanceof IArchimateModel m) {
                modelRegistry.removeModel(m); // retrait à la fermeture du modèle
            }
        }
    }
}
