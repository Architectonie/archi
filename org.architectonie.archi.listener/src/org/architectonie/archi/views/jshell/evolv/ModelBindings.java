package org.architectonie.archi.views.jshell.evolv;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.emf.common.util.TreeIterator;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IFolder;
import com.archimatetool.model.IIdentifier;
import com.archimatetool.model.INameable;

/**
 * FEAT_030.1 — Pont statique entre le JShell embarqué et le modèle Archi courant.
 *
 * <p>Cette classe est volontairement <b>indépendante de SWT</b> : elle est appelée depuis
 * les snippets JShell (mémoire RCP partagée) pour pré-charger la variable {@code model} :
 * <pre>
 *   import org.architectonie.archi.views.jshell.evolv.ModelBindings;
 *   var model = ModelBindings.currentModel();
 *   ModelBindings.describe(model)
 * </pre>
 */
public final class ModelBindings {

    private ModelBindings() {
    }

    /**
     * @return le modèle Archi « courant » : celui de l'éditeur de diagramme actif de la fenêtre
     *         active (même si une vue comme la console JShell a le focus), sinon le dernier
     *         éditeur de diagramme ouvert dans n'importe quelle fenêtre/page (Views/perspectives),
     *         sinon le premier modèle ouvert du {@link IEditorModelManager}, sinon {@code null}.
     */
    public static IArchimateModel currentModel() {
        // 1) éditeur de diagramme actif de la fenêtre active
        try {
            IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
            IArchimateModel m = modelOfActiveEditor(window);
            if (m != null) {
                return m;
            }
        } catch (Throwable ignored) {
            // jamais de propagation dans le JShell
        }
        // 2) scan de tous les éditeurs de diagramme ouverts (toutes fenêtres/pages) :
        //    on préfère l'éditeur actif de sa page, sinon le dernier trouvé
        try {
            IArchimateModel fallback = null;
            for (IWorkbenchWindow window : PlatformUI.getWorkbench().getWorkbenchWindows()) {
                for (IWorkbenchPage page : window.getPages()) {
                    IArchimateModel m = modelOfActiveEditor(window);
                    if (m != null) {
                        return m;
                    }
                    if (page != null) {
                        for (IEditorPart editor : page.getEditors()) {
                            IArchimateModel em = modelOf(editor);
                            if (em != null) {
                                fallback = em; // le dernier éditeur ouvert = le plus récent
                            }
                        }
                    }
                }
            }
            if (fallback != null) {
                return fallback;
            }
        } catch (Throwable ignored) {
            // idem
        }
        // 3) repli : premier modèle ouvert
        try {
            List<IArchimateModel> models = IEditorModelManager.INSTANCE.getModels();
            if (models != null && !models.isEmpty()) {
                return models.get(0);
            }
        } catch (Throwable ignored) {
            // idem
        }
        return null;
    }

    /** @return le modèle de l'éditeur actif de la fenêtre, si c'est un éditeur de diagramme Archi. */
    private static IArchimateModel modelOfActiveEditor(IWorkbenchWindow window) {
        try {
            if (window == null || window.getActivePage() == null) {
                return null;
            }
            return modelOf(window.getActivePage().getActiveEditor());
        } catch (Throwable ignored) {
            return null;
        }
    }

    /** @return le modèle Archi derrière un éditeur de diagramme, sinon null. */
    private static IArchimateModel modelOf(IEditorPart editor) {
        try {
            if (editor instanceof IDiagramModelEditor) {
                IDiagramModel diagramModel = ((IDiagramModelEditor) editor).getModel();
                if (diagramModel != null) {
                    return diagramModel.getArchimateModel();
                }
            }
        } catch (Throwable ignored) {
            // idem
        }
        return null;
    }

    /**
     * @return résumé imprimable du modèle courant (pour identifier la console JShell).
     */
    public static String describeCurrent() {
        return describe(currentModel());
    }

    /**
     * @return le nom du modèle courant, ou {@code null} si aucun modèle n'est ouvert.
     */
    public static String currentModelName() {
        IArchimateModel model = currentModel();
        return model == null ? null : model.getName();
    }

    /**
     * Sub-feature /models (FEAT_030.1) — @return TOUS les modèles Archi actuellement ouverts
     * (via {@link IEditorModelManager}), dans l'ordre d'ouverture. Injecté dans la session JShell
     * sous forme de variable {@code models} (List<IArchimateModel>) : ModelBindings et l'API Archi
     * sont visibles des snippets grâce à {@link SnippetClasspath}.
     */
    public static List<IArchimateModel> allModels() {
        try {
            List<IArchimateModel> models = IEditorModelManager.INSTANCE.getModels();
            return models == null ? List.of() : List.copyOf(models);
        } catch (Throwable t) {
            return List.of();
        }
    }

    /**
     * Sub-feature /models — @return table descriptive de tous les modèles ouverts (une ligne par
     * modèle), pour affichage console accompagnant l'injection de la variable {@code models}.
     */
    public static String describeAll() {
        List<IArchimateModel> models = allModels();
        if (models.isEmpty()) {
            return "[aucun modèle ouvert]\n";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(models.size()).append(" modèle(s) ouvert(s) :\n");
        int i = 0;
        for (IArchimateModel m : models) {
            i++;
            String name = m.getName() == null ? "(sans nom)" : m.getName();
            sb.append(String.format("  [%d] « %s »%n", i, name))
              .append("      id=").append(m.getId()).append('\n');
            try {
                File f = m.getFile();
                if (f != null) {
                    sb.append("      fichier=").append(f.getAbsolutePath()).append('\n');
                }
            } catch (Throwable ignored) {
            }
        }
        return sb.toString();
    }

    /**
     * Sub-feature /models (fallback robuste OSGi) — @return pour chaque modèle ouvert une description
     * courte {@code "nom  [id=…]"} (String, calculée côté moteur). Utilisée par {@code /models} pour
     * injecter une {@code List<String>} dans les snippets : les snippets OSGi ne chargent pas les
     * classes du bundle (NoClassDefFoundError), on injecte donc des littéraux String (JDK) plutôt
     * qu'un appel à ModelBindings. Cible à terme : objets typés via ExecutionControl déléguant à OSGi.
     */
    public static List<String> allModelSummaries() {
        List<String> out = new ArrayList<>();
        for (IArchimateModel m : allModels()) {
            String name = m.getName() == null ? "(sans nom)" : m.getName();
            out.add(name + "  [id=" + m.getId() + "]");
        }
        return out;
    }

    /** Nombre max de lignes retournées par les listages (évite de noyer la console). */
    private static final int MAX_LIST = 200;

    /** @return la liste des éléments (concepts) du modèle courant, un par ligne. */
    public static String listElements() {
        return listOf(true, null);
    }

    /** @return la liste des relations du modèle courant, une par ligne. */
    public static String listRelations() {
        return listOf(false, null);
    }

    /** @return les éléments/relations du modèle courant dont le nom contient {@code text} (insensible à la casse). */
    public static String find(String text) {
        return listOf(true, text) + listOf(false, text);
    }

    private static String listOf(boolean elements, String filter) {
        IArchimateModel model = currentModel();
        if (model == null) {
            return "[aucun modèle ouvert — /load]\n";
        }
        StringBuilder sb = new StringBuilder();
        int count = 0;
        try {
            for (TreeIterator<EObject> it = model.eAllContents(); it.hasNext();) {
                EObject obj = it.next();
                boolean match = elements ? obj instanceof IArchimateElement : obj instanceof IArchimateRelationship;
                if (!match) {
                    continue;
                }
                String name = obj instanceof INameable ? ((INameable) obj).getName() : null;
                if (filter != null && (name == null || !name.toLowerCase().contains(filter.toLowerCase()))) {
                    continue;
                }
                if (count >= MAX_LIST) {
                    sb.append("... (tronqué à ").append(MAX_LIST).append(" lignes)\n");
                    break;
                }
                String id = obj instanceof IIdentifier ? ((IIdentifier) obj).getId() : null;
                sb.append(name == null ? "?" : name)
                  .append("  [").append(obj.getClass().getSimpleName()).append(']')
                  .append("  id=").append(id)
                  .append('\n');
                count++;
            }
        } catch (Throwable t) {
            return "[erreur listage : " + t + "]\n";
        }
        return count == 0 ? "[aucun résultat]\n" : sb.toString();
    }

    /**
     * @return résumé d'un modèle : nom, id, fichier, purpose, compteurs (dossiers/éléments/relations).
     */
    public static String describe(IArchimateModel model) {
        if (model == null) {
            return "[aucun modèle Archi ouvert — 'model' vaut null]";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("IArchimateModel « ").append(model.getName()).append(" » (id=").append(model.getId()).append(')');
        try {
            File file = model.getFile();
            if (file != null) {
                sb.append("\nfichier : ").append(file.getAbsolutePath());
            }
        } catch (Throwable ignored) {
        }
        String purpose = model.getPurpose();
        if (purpose != null && !purpose.isBlank()) {
            sb.append("\npurpose : ").append(purpose);
        }
        int folders = 0;
        int elements = 0;
        int relations = 0;
        try {
            for (TreeIterator<EObject> it = model.eAllContents(); it.hasNext();) {
                EObject obj = it.next();
                if (obj instanceof IArchimateElement) {
                    elements++;
                } else if (obj instanceof IArchimateRelationship) {
                    relations++;
                } else if (obj instanceof IFolder) {
                    folders++;
                }
            }
        } catch (Throwable ignored) {
        }
        sb.append("\ncontenu : dossiers=").append(folders)
          .append(", éléments=").append(elements)
          .append(", relations=").append(relations);
        return sb.toString();
    }
}
