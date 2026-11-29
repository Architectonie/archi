package org.artec.doma;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.gef.ContextMenuProvider;
import org.eclipse.gef.EditPart;
import org.eclipse.gef.EditPartViewer;
import org.eclipse.jface.action.Action;
import org.eclipse.jface.action.IMenuListener;
import org.eclipse.jface.action.IMenuManager;
import org.eclipse.jface.action.MenuManager;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IFeature;
import com.archimatetool.model.IProfile;

/**
 * @deprecated
 */
public class OldVexGroupingPopupMenuContributor implements IMenuListener {

    private final EditPartViewer viewer;

    public OldVexGroupingPopupMenuContributor(EditPartViewer viewer) {
        this.viewer = viewer;
    }

    /**
     * Enregistre ce contributeur sur le ContextMenuProvider du viewer.
     * @param viewer Le GraphicalViewer du diagramme.
     */
    public static void register(EditPartViewer viewer) {
        ContextMenuProvider provider = (ContextMenuProvider) viewer.getContextMenu();
        if (provider != null) {
            provider.addMenuListener(new OldVexGroupingPopupMenuContributor(viewer));
        }
    }

    @Override
    public void menuAboutToShow(IMenuManager manager) {
        // Vérifie si un Archimate Group est sélectionné
        if (isArchimateGroupSelected()) {
            // Crée le sous-menu "Vince Extension"
            MenuManager subMenu = new MenuManager("Old Vince Extension", "vince.extension.menu");
            subMenu.add(new ExportDataAction(viewer)); // Passer le viewer
            subMenu.add(new VisualContentExportAction(viewer)); // Passer le viewer
            
            manager.add(subMenu);
        }
    }

    private boolean isArchimateGroupSelected() {
        for (Object selected : viewer.getSelectedEditParts()) {
            if (selected instanceof EditPart) {
                EditPart editPart = (EditPart) selected;
                Object model = editPart.getModel();
                if (model instanceof IDiagramModelArchimateObject) {
                    IArchimateElement element = ((IDiagramModelArchimateObject) model).getArchimateElement();
                    // Vérifie si l'élément est de type "Grouping"
                    if (element != null && element.eClass() == IArchimatePackage.eINSTANCE.getGrouping()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

 

    private static class ExportDataAction extends Action {
        private final EditPartViewer viewer;

        public ExportDataAction(EditPartViewer viewer) {
            setText("Old Content Export...");
            this.viewer = viewer;
        }

        @Override
        public void run() {
            // 1. Récupérer le Grouping sélectionné
            IArchimateElement groupingElement = getSelectedGroupingElement();
            if (groupingElement != null) {
                // 2. Extraire et afficher les informations du Grouping
                printGroupingContents(groupingElement);
            } else {
                System.out.println("Aucun élément Grouping sélectionné.");
            }
        }

        // Récupère le Grouping sélectionné dans le viewer
        private IArchimateElement getSelectedGroupingElement() {
            for (Object selected : viewer.getSelectedEditParts()) {
                if (selected instanceof EditPart) {
                    EditPart editPart = (EditPart) selected;
                    Object model = editPart.getModel();
                    if (model instanceof IDiagramModelArchimateObject) {
                        IArchimateElement element = ((IDiagramModelArchimateObject) model).getArchimateElement();
                        if (element != null && element.eClass() == IArchimatePackage.eINSTANCE.getGrouping()) {
                            return element;
                        }
                    }
                }
            }
            return null;
        }

        // Affiche les informations du Grouping et de ses éléments contenus
        private void printGroupingContents(IArchimateElement groupingElement) {
            System.out.println("=== Contenu du Grouping: " + groupingElement.getName() + " ===");

            // 3. Parcourir les relations ou éléments contenus dans le Grouping
            // (Exemple : afficher les éléments liés ou enfants)
            groupingElement.getSourceRelationships().forEach(relationship -> {
                System.out.println("Relation source: " + relationship.eClass().getName());
            });

            groupingElement.getTargetRelationships().forEach(relationship -> {
                System.out.println("Relation cible: " + relationship.eClass().getName());
            });

            // 4. Afficher les éléments contenus (si applicable)
            // (Cela dépend de la structure du modèle ArchiMate)
            System.out.println("Éléments contenus: ");
            // Exemple : Si le Grouping contient des éléments enfants
            // (Adaptez selon la structure réelle du modèle)
            groupingElement.getFeatures().forEach(feature -> {
                System.out.println("- " + feature.toString());
            });
        }
    }
    
    private static class VisualContentExportAction extends Action {
        private final EditPartViewer viewer;

        public VisualContentExportAction(EditPartViewer viewer) {
            setText("Old Visual Content Export...");
            this.viewer = viewer;
        }

        @Override
        public void run() {
            // 1. Récupérer le IDiagramModelArchimateObject du Grouping sélectionné
            IDiagramModelArchimateObject groupingObject = getSelectedGroupingObject();
            if (groupingObject != null) {
                List<String> visualConceptNames = getVisualConceptNamesInGrouping_YamlLikeOutput(groupingObject);
                exportVisualConceptNames(visualConceptNames);
            } else {
                System.out.println("Aucun élément Grouping sélectionné.");
            }
        }

        // Récupère le IDiagramModelArchimateObject du Grouping sélectionné
        private IDiagramModelArchimateObject getSelectedGroupingObject() {
            for (Object selected : viewer.getSelectedEditParts()) {
                if (selected instanceof EditPart) {
                    EditPart editPart = (EditPart) selected;
                    Object model = editPart.getModel();
                    if (model instanceof IDiagramModelArchimateObject) {
                        IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) model;
                        IArchimateElement element = diagramObject.getArchimateElement();
                        if (element != null && element.eClass() == IArchimatePackage.eINSTANCE.getGrouping()) {
                            return diagramObject; // Retourne l'objet visuel du Grouping
                        }
                    }
                }
            }
            return null;
        }

        private List<String> getSpecializationNames(IArchimateElement element) {
            List<String> specializationNames = new ArrayList<>();
            for (IProfile profile : element.getProfiles()) {
                specializationNames.add(profile.getName());
            }
            return specializationNames;
        }
        
        private boolean hasSpecialization(IArchimateElement element) {
            // Vérifie si l'élément a des profils appliqués
            return !element.getProfiles().isEmpty();
        }
        
        private String getLabelExpression(IDiagramModelObject diagramObject) {
            // Parcourir les features pour trouver le label
            for (IFeature feature : diagramObject.getFeatures()) {
                if ("labelExpression".equalsIgnoreCase(feature.getName())) {
                    return feature.getValue(); // Retourne l'expression du label
                }
            }
            return "Aucun label défini";
        }
        
        private IArchimateElement getArchimateElement(IDiagramModelObject diagramObject) {
            try {
                // Accéder au champ privé fArchimateElement
                Field field = diagramObject.getClass().getDeclaredField("fArchimateElement");
                field.setAccessible(true); // Autoriser l'accès au champ privé
                return (IArchimateElement) field.get(diagramObject);
            } catch (Exception e) {
                // En cas d'erreur (champ non trouvé, etc.)
                return null;
            }
        }

        
        private String getLabelExpression_Executed(IDiagramModelObject diagramObject) {
            String expression = getLabelExpression(diagramObject);
            if (!"Aucun label défini".equals(expression)) {
                return ArcDiagramModelObjectUtils.evaluateLabelExpression(diagramObject, expression);
            }
            return "Aucun label calculé défini";
        }
        

        private List<String> getVisualConceptNamesInGrouping(IDiagramModelArchimateObject groupingObject) {
            List<String> conceptNames = new ArrayList<>();
            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
                    IArchimateElement element = diagramObject.getArchimateElement();

                    StringBuilder sb = new StringBuilder();
                    if (element != null) {
                    	
                        // Label Expression
                        String labelExpression = getLabelExpression_Executed(diagramObject);
                        sb.append(" [Label: ").append(labelExpression).append("]");
                        
                        
                        sb.append(element.getName()); // Nom du concept

                        // Spécialisations (profils)
                        List<String> specializations = getSpecializationNames(element);
                        if (!specializations.isEmpty()) {
                            sb.append(" (Spécialisations: ").append(String.join(", ", specializations)).append(")");
                        }


                    }

                    conceptNames.add(sb.toString());
                }
            }
            return conceptNames;
        }

        private List<String> getVisualConceptNamesInGrouping_YamlLikeOutput(IDiagramModelArchimateObject groupingObject) {
        	List<String> conceptNames = new ArrayList<>();
        	conceptNames.add(getFullYamlOutput(groupingObject));
        	return conceptNames;
        }
        
        
        /**
         * 
         * @param groupingObject
         * @return
         */
        private String getYamlLikeOutput(IDiagramModelArchimateObject groupingObject) {
            Map<String, List<String>> profileToElements = new LinkedHashMap<>();

            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
                    IArchimateElement element = getArchimateElement(diagramObject);

                    if (element != null) {
                        // Récupérer les spécialisations et le label calculé
                        List<String> specializations = getSpecializationNames(element);
                        String labelExecuted = getLabelExpression_Executed(diagramObject);

                        // Déterminer le nom à afficher
                        String displayName;
                        if (!"Aucun label calculé défini".equals(labelExecuted) && labelExecuted != null && !labelExecuted.trim().isEmpty()) {
                            displayName = labelExecuted; // Label calculé prioritaire
                        } else {
                            // Préfixer le nom avec les spécialisations si pas de label
                            displayName = specializations.isEmpty()
                                ? element.getName()
                                : "[" + String.join(", ", specializations) + "] : " + element.getName();
                        }

                        // Déterminer le profil principal (ou "Default")
                        String mainProfile = specializations.isEmpty() ? "Default" : specializations.get(0);

                        // Ajouter l'élément au profil principal
                        profileToElements.computeIfAbsent(mainProfile, k -> new ArrayList<>()).add(displayName);
                    }
                }
            }

            // Générer la sortie YAML-like
            StringBuilder yamlOutput = new StringBuilder();
            for (Map.Entry<String, List<String>> entry : profileToElements.entrySet()) {
                String profile = entry.getKey();
                List<String> elements = entry.getValue();

                // Formater le label du profil
                String profileLabel = "Default".equals(profile)
                    ? "Ensemble d'Element"
                    : "Ensemble de [" + profile + "]";

                yamlOutput.append(profileLabel).append(":\n");

                for (String elementName : elements) {
                    yamlOutput.append("  - ").append(elementName).append("\n");
                }
                yamlOutput.append("\n"); // Ligne vide entre les ensembles
            }

            return yamlOutput.toString();
        }

        // Exporte les noms des concepts (exemple : console)
        private void exportVisualConceptNames(List<String> conceptNames) {
            System.out.println("=== Contenu Visuel du Grouping ===");
            for (String name : conceptNames) {
                System.out.println("- " + name);
            }
        }
        
        
        // _____________________________________________
        // Gestion des Relations
        
        private Map<String, Map<String, List<String>>> getRelationsBySourceElement(IDiagramModelArchimateObject groupingObject) {
            Map<String, Map<String, List<String>>> relationsBySource = new LinkedHashMap<>();
            Map<String, IDiagramModelArchimateObject> elementsByName = new HashMap<>();

            // D'abord, créer une map pour retrouver rapidement les DiagramObjects par nom
            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
                    IArchimateElement element = getArchimateElement(diagramObject);
                    if (element != null) {
                        String elementName = getLabelExpression_Executed(diagramObject);
                        if (elementName.equals("Aucun label calculé défini")) {
                            List<String> specializations = getSpecializationNames(element);
                            elementName = specializations.isEmpty()
                                ? element.getName()
                                : "[" + String.join(", ", specializations) + "] : " + element.getName();
                        }
                        elementsByName.put(elementName, diagramObject);
                    }
                }
            }

            // Ensuite, extraire les relations pour chaque élément source
            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject sourceDiagramObject = (IDiagramModelArchimateObject) child;
                    IArchimateElement sourceElement = getArchimateElement(sourceDiagramObject);
                    if (sourceElement == null) continue;

                    String sourceName = getLabelExpression_Executed(sourceDiagramObject);
                    if (sourceName.equals("Aucun label calculé défini")) {
                        List<String> specializations = getSpecializationNames(sourceElement);
                        sourceName = specializations.isEmpty()
                            ? sourceElement.getName()
                            : "[" + String.join(", ", specializations) + "] : " + sourceElement.getName();
                    }

                    // Vérifier si l'élément source est un "Risque"
                    List<String> sourceSpecializations = getSpecializationNames(sourceElement);
                    if (!sourceSpecializations.contains("Risque")) continue;

                    // Initialiser la structure pour cet élément source
                    relationsBySource.computeIfAbsent(sourceName, k -> new LinkedHashMap<>());

                    // Parcourir les relations sources
                    for (IArchimateRelationship relationship : sourceElement.getSourceRelationships()) {
                        IArchimateElement targetElement = (IArchimateElement) relationship.getTarget();
                        if (targetElement == null) continue;

                        // Trouver le DiagramObject cible
                        IDiagramModelArchimateObject targetDiagramObject = findDiagramObjectForElement(groupingObject, targetElement);
                        if (targetDiagramObject == null) continue;

                        String targetName = getLabelExpression_Executed(targetDiagramObject);
                        if (targetName.equals("Aucun label calculé défini")) {
                            List<String> targetSpecializations = getSpecializationNames(targetElement);
                            targetName = targetSpecializations.isEmpty()
                                ? targetElement.getName()
                                : "[" + String.join(", ", targetSpecializations) + "] : " + targetElement.getName();
                        }

                        // Déterminer le profil cible
                        List<String> targetSpecializations = getSpecializationNames(targetElement);
                        String targetProfile = targetSpecializations.isEmpty() ? "Default" : targetSpecializations.get(0);

                        // Ajouter la relation
                        relationsBySource.get(sourceName)
                            .computeIfAbsent(targetProfile, k -> new ArrayList<>())
                            .add(targetName);
                    }
                }
            }

            return relationsBySource;
        }

        // Méthode utilitaire inchangée
        private IDiagramModelArchimateObject findDiagramObjectForElement(IDiagramModelArchimateObject groupingObject, IArchimateElement element) {
            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
                    if (getArchimateElement(diagramObject) != null && getArchimateElement(diagramObject).equals(element)) {
                        return diagramObject;
                    }
                }
            }
            return null;
        }
        
        private List<String> sortRisksByInheritanceAndName(
        	    IDiagramModelArchimateObject groupingObject,
        	    Map<String, IDiagramModelArchimateObject> riskElements
        	) {
        	    // 1. Construire un graphe d'héritage (parent -> enfants)
        	    Map<String, List<String>> inheritanceGraph = new HashMap<>();
        	    Map<String, String> riskToParent = new HashMap<>();

        	    for (Map.Entry<String, IDiagramModelArchimateObject> entry : riskElements.entrySet()) {
        	        String riskName = entry.getKey();
        	        IArchimateElement riskElement = getArchimateElement(entry.getValue());

        	        // Trouver le parent via les relations de spécialisation (héritage en ArchiMate)
        	        for (IArchimateRelationship relationship : riskElement.getSourceRelationships()) {
        	            // Vérifier si la relation est une spécialisation (héritage)
        	            if (relationship.eClass().getName().equals("SpecializationRelationship")) {
        	                IArchimateElement parentElement = (IArchimateElement) relationship.getTarget();
        	                String parentLabel = getLabelExpression_Executed(
        	                    findDiagramObjectForElement(groupingObject, parentElement)
        	                );
        	                if (!parentLabel.equals("Aucun label calculé défini") && riskElements.containsKey(parentLabel)) {
        	                    inheritanceGraph.computeIfAbsent(parentLabel, k -> new ArrayList<>()).add(riskName);
        	                    riskToParent.put(riskName, parentLabel);
        	                }
        	            }
        	        }
        	    }

        	    // 2. Tri topologique (pour respecter l'héritage)
        	    List<String> topologicalOrder = new ArrayList<>();
        	    Set<String> visited = new HashSet<>();
        	    for (String risk : riskElements.keySet()) {
        	        if (!visited.contains(risk)) {
        	            topologicalSort(risk, inheritanceGraph, visited, topologicalOrder);
        	        }
        	    }

        	    // 3. Trier les risques par héritage puis par nom
        	    return topologicalOrder.stream()
        	        .sorted(Comparator.comparing(risk -> getLabelExpression_Executed(riskElements.get(risk))))
        	        .collect(Collectors.toList());
        	}

        	// Méthode récursive pour le tri topologique
        	private void topologicalSort(
        	    String risk,
        	    Map<String, List<String>> inheritanceGraph,
        	    Set<String> visited,
        	    List<String> topologicalOrder
        	) {
        	    visited.add(risk);
        	    if (inheritanceGraph.containsKey(risk)) {
        	        for (String child : inheritanceGraph.get(risk)) {
        	            if (!visited.contains(child)) {
        	                topologicalSort(child, inheritanceGraph, visited, topologicalOrder);
        	            }
        	        }
        	    }
        	    topologicalOrder.add(risk);
        	}
       
        
        private String getRelationsYamlOutput(IDiagramModelArchimateObject groupingObject) {
            Map<String, Map<String, List<String>>> relationsByProfile = new LinkedHashMap<>();
            Map<String, IDiagramModelArchimateObject> riskElements = new LinkedHashMap<>();

            // 1. Collecter les risques et leurs relations
            for (IDiagramModelObject child : groupingObject.getChildren()) {
                if (child instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
                    IArchimateElement element = getArchimateElement(diagramObject);
                    if (element == null) continue;

                    List<String> specializations = getSpecializationNames(element);
                    if (!specializations.contains("Risque")) continue;

                    String riskName = getLabelExpression_Executed(diagramObject);
                    if (riskName.equals("Aucun label calculé défini")) {
                        riskName = "[" + String.join(", ", specializations) + "] : " + element.getName();
                    }
                    riskElements.put(riskName, diagramObject);

                    // Extraire les relations
                    for (IArchimateRelationship relationship : element.getSourceRelationships()) {
                        IArchimateElement targetElement = (IArchimateElement) relationship.getTarget();
                        if (targetElement == null) continue;

                        IDiagramModelArchimateObject targetDiagramObject = findDiagramObjectForElement(groupingObject, targetElement);
                        if (targetDiagramObject == null) continue;

                        String targetName = getLabelExpression_Executed(targetDiagramObject);
                        if (targetName.equals("Aucun label calculé défini")) {
                            List<String> targetSpecializations = getSpecializationNames(targetElement);
                            targetName = "[" + String.join(", ", targetSpecializations) + "] : " + targetElement.getName();
                        }

                        List<String> targetSpecializations = getSpecializationNames(targetElement);
                        String targetProfile = targetSpecializations.isEmpty() ? "Default" : targetSpecializations.get(0);

                        relationsByProfile
                            .computeIfAbsent(riskName, k -> new LinkedHashMap<>())
                            .computeIfAbsent(targetProfile, k -> new ArrayList<>())
                            .add(targetName);
                    }
                }
            }

            // 2. Trier les risques
            List<String> sortedRisks = sortRisksByInheritanceAndName(groupingObject, riskElements);

            // 3. Générer la sortie
            if (relationsByProfile.isEmpty()) {
                return "\n=== Relations ===\nAucune relation trouvée.\n";
            }

            // Collecter les profils cibles uniques
            Set<String> targetProfiles = new LinkedHashSet<>();
            for (Map<String, List<String>> targets : relationsByProfile.values()) {
                targetProfiles.addAll(targets.keySet());
            }

            StringBuilder output = new StringBuilder("\n=== Relations ===\n");
            output.append("Ensemble de [Risque] -- [")
                  .append(String.join("] et [", targetProfiles))
                  .append("] :\n");

            // Afficher chaque risque trié et ses relations
            for (String riskName : sortedRisks) {
                if (relationsByProfile.containsKey(riskName)) {
                    output.append("  - ").append(riskName).append(" :\n");
                    Map<String, List<String>> targets = relationsByProfile.get(riskName);
                    for (Map.Entry<String, List<String>> targetEntry : targets.entrySet()) {
                        for (String targetName : targetEntry.getValue()) {
                            output.append("    - [").append(targetEntry.getKey()).append("] : ").append(targetName).append("\n");
                        }
                    }
                }
            }

            return output.toString();
        }

        
        
        public String getFullYamlOutput(IDiagramModelArchimateObject groupingObject) {
            StringBuilder fullOutput = new StringBuilder("=== Contenu Visuel du Grouping ===\n");
            fullOutput.append(getYamlLikeOutput(groupingObject)); // Votre méthode existante
            fullOutput.append(getRelationsYamlOutput(groupingObject)); // Nouvelle méthode
            return fullOutput.toString();
        }
    }
    
    
    
   
}
