package org.architectonie.archi.mcp;

import java.io.File;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.artec.archi.model.io.ArchiModelXmlExporter;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.artec.mcp.port.out.ModelPort;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModel;

/**
 * Adaptateur (out) du port {@link ModelPort} : accès aux modèles ArchiMate réellement ouverts
 * dans Archi ({@link IEditorModelManager}), au travers du plugin Architectonie.
 *
 * Supporte une session multi-modèles : {@link #listModels()} énumère les modèles connus,
 * {@link #forModel(String)} borne l'adaptateur à un modèle donné.
 */
public class ArcModelAdapter implements ModelPort {

    private final IArchimateModel model; // null = modèle courant (fallback)

    public ArcModelAdapter() {
        this.model = null;
    }

    private ArcModelAdapter(IArchimateModel model) {
        this.model = model;
    }

    private IArchimateModel current() {
        if (model != null) {
            return model;
        }
        // modèle courant : premier modèle ouvert (fallback simple, déterministe)
        List<IArchimateModel> models = IEditorModelManager.INSTANCE.getModels();
        return models.isEmpty() ? null : models.get(0);
    }

    @Override
    public List<Map<String, Object>> listModels() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (IArchimateModel m : IEditorModelManager.INSTANCE.getModels()) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", m.getId());
            entry.put("name", m.getName());
            out.add(entry);
        }
        return out;
    }

    @Override
    public ModelPort forModel(String modelId) {
        for (IArchimateModel m : IEditorModelManager.INSTANCE.getModels()) {
            if (m.getId().equals(modelId)) {
                return new ArcModelAdapter(m);
            }
        }
        return this; // repli : modèle courant
    }

    @Override
    public String modelXml() {
        IArchimateModel m = current();
        if (m == null) {
            return "<archimate:model/>";
        }
        try {
            File tmp = File.createTempFile("artec-mcp-model-", ".archimate");
            tmp.deleteOnExit();
            ArchiModelXmlExporter.INSTANCE.exportToArchiFile(m, tmp);
            // le .archimate est un zip : on ne renvoie ici que l'enveloppe (le XML complet
            // est exposé via resources côté serveur embarqué dans le plugin)
            return "<archimate:model id=\"" + m.getId() + "\" name=\"" + m.getName() + "\" file=\"" + tmp.getName() + "\"/>";
        } catch (Exception e) {
            return "<archimate:model id=\"" + m.getId() + "\" name=\"" + m.getName() + "\" error=\"" + e.getMessage() + "\"/>";
        }
    }

    @Override
    public String modelSummary() {
        IArchimateModel m = current();
        if (m == null) {
            return "{\"name\":null,\"elements\":0,\"relations\":0,\"views\":0}";
        }
        ArchiModelIdentifiedAdapter wrap = ArchiModelIdentifiedAdapter.wrapIdentified(m);
        int elements = wrap.getAllElements().size();
        int relations = wrap.getAllRelationships().size();
        int views = m.getDiagramModels().size();
        return "{\"id\":\"" + m.getId() + "\",\"name\":\"" + m.getName()
                + "\",\"elements\":" + elements + ",\"relations\":" + relations + ",\"views\":" + views + "}";
    }

    @Override
    public List<Map<String, Object>> listElements(String typeFilter) {
        IArchimateModel m = current();
        List<Map<String, Object>> out = new ArrayList<>();
        if (m == null) {
            return out;
        }
        for (IArchimateElement e : ArchiModelIdentifiedAdapter.wrapIdentified(m).getAllElements()) {
            String type = e.eClass().getName();
            if (typeFilter == null || typeFilter.isBlank() || type.contains(typeFilter)) {
                Map<String, Object> entry = new LinkedHashMap<>();
                entry.put("id", e.getId());
                entry.put("name", e.getName());
                entry.put("type", type);
                out.add(entry);
            }
        }
        return out;
    }

    @Override
    public Map<String, Object> getElement(String id) {
        IArchimateModel m = current();
        if (m == null || id == null) {
            return null;
        }
        ArchiModelIdentifiedAdapter wrap = ArchiModelIdentifiedAdapter.wrapIdentified(m);
        IArchimateElement e = wrap.findElementById(id);
        if (e == null) {
            // les relations ne sont pas des éléments
            for (IArchimateRelationship r : wrap.getAllRelationships()) {
                if (id.equals(r.getId())) {
                    Map<String, Object> entry = new LinkedHashMap<>();
                    entry.put("id", r.getId());
                    entry.put("name", r.getName());
                    entry.put("type", r.eClass().getName());
                    return entry;
                }
            }
            return null;
        }
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("id", e.getId());
        entry.put("name", e.getName());
        entry.put("type", e.eClass().getName());
        return entry;
    }

    @Override
    public List<Map<String, Object>> listViews() {
        IArchimateModel m = current();
        List<Map<String, Object>> out = new ArrayList<>();
        if (m == null) {
            return out;
        }
        m.getDiagramModels().forEach(v -> {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("id", v.getId());
            entry.put("name", v.getName());
            out.add(entry);
        });
        return out;
    }

    @Override
    public String getViewXml(String viewId) {
        IArchimateModel m = current();
        if (m == null || viewId == null) {
            return null;
        }
        return m.getDiagramModels().stream().filter(v -> viewId.equals(v.getId())).findFirst()
                .map(v -> "<view id=\"" + v.getId() + "\" name=\"" + v.getName() + "\"/>").orElse(null);
    }

    @Override
    public List<Map<String, Object>> search(String query) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (Map<String, Object> e : listElements(null)) {
            Object name = e.get("name");
            if (name != null && name.toString().toLowerCase().contains(query.toLowerCase())) {
                out.add(e);
            }
        }
        return out;
    }
}
