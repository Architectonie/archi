package org.artec.doma;

import java.util.*;


import com.archimatetool.model.*;

/**
 * Gère la hiérarchie des éléments Archimate groupés par profil.
 */
public class ArcProfileGroupingHierarchy {
    public static final String DEFAULT_PROFILE_NAME = "Default";
    private final Map<String, List<IDiagramModelArchimateObject>> profileDiagramObjects;
    private Map<String, List<IArchimateElement>> profileElements;
    private Map<String, List<IArchimateRelationship>> profileRelationships;
    private final IDiagramModelArchimateObject groupingObject;
    private ArcDiagramModelArchimateObjectComparator globalComparator;
    private final boolean excludeDefaultProfile;
    private List<IDiagramModelArchimateObject> allDiagramObjects;
    private List<IArchimateElement> allElements; 
    List<IArchimateRelationship> allRelationships = new ArrayList<>();
    
    public ArcProfileGroupingHierarchy(IDiagramModelArchimateObject groupingObject) {
        this(groupingObject, false);
    }

    public ArcProfileGroupingHierarchy(IDiagramModelArchimateObject groupingObject, boolean excludeDefaultProfile) {
        this.groupingObject = groupingObject;
        this.profileDiagramObjects = new HashMap<>();
        this.profileElements = new HashMap<>();
        this.profileRelationships = new HashMap<>();
        this.excludeDefaultProfile = excludeDefaultProfile;
        this.allDiagramObjects = new ArrayList<>();
        this.allElements = new ArrayList<IArchimateElement>();
        this.allRelationships = new ArrayList<>();
       
    }

    public void buildHierarchies() {

        // Collecter les éléments et relations par profil
        for (IDiagramModelObject child : groupingObject.getChildren()) {
            if (!(child instanceof IDiagramModelArchimateObject)) continue;

            IDiagramModelArchimateObject diagramObject = (IDiagramModelArchimateObject) child;
            IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(diagramObject);
            if (element == null) continue;

            List<String> specializations = ArcElementUtils.getSpecializationNames(element);
            String profile = specializations.isEmpty() ? DEFAULT_PROFILE_NAME : specializations.get(0);

            // Toujours ajouter l'élément à son profil, y compris Default
            profileDiagramObjects.computeIfAbsent(profile, k -> new ArrayList<>()).add(diagramObject);
            profileElements.computeIfAbsent(profile, k -> new ArrayList<>()).add(element);
            allDiagramObjects.add(diagramObject);
            allElements.add(element);

            // Ajouter les relations de l'élément
            profileRelationships.computeIfAbsent(profile, k -> new ArrayList<>()).addAll(element.getSourceRelationships());
            profileRelationships.computeIfAbsent(profile, k -> new ArrayList<>()).addAll(element.getTargetRelationships());
            allRelationships.addAll(element.getSourceRelationships());
            allRelationships.addAll(element.getTargetRelationships());
        }

        // Créer le comparateur global
        this.globalComparator = new ArcDiagramModelArchimateObjectComparator(
            allDiagramObjects,
            allElements,
            allRelationships
        );
    }

    public List<IDiagramModelArchimateObject> getSortedDiagramObjects() {
        List<IDiagramModelArchimateObject> objects = this.allDiagramObjects;
        List<IDiagramModelArchimateObject> sortedObjects = new ArrayList<>(objects);
        sortedObjects.sort(globalComparator);
        return sortedObjects;
    }
    
    public List<IDiagramModelArchimateObject> getSortedDiagramObjectsOfSublist(List<IDiagramModelArchimateObject> sublist) {
        List<IDiagramModelArchimateObject> sortedObjects = new ArrayList<>(sublist);
        sortedObjects.sort(globalComparator);
        return sortedObjects;
    }
    
    public List<IDiagramModelArchimateObject> getSortedDiagramObjects(String profile) {
        List<IDiagramModelArchimateObject> objects = profileDiagramObjects.getOrDefault(profile, Collections.emptyList());
        List<IDiagramModelArchimateObject> sortedObjects = new ArrayList<>(objects);
        sortedObjects.sort(globalComparator);
        return sortedObjects;
    }

    public List<IArchimateElement> getSortedElements(String profile) {
        List<IArchimateElement> elements = profileElements.getOrDefault(profile, Collections.emptyList());
        elements.sort(new ArcArchimateElementSetComparator(elements, getAllRelationships(), false));
        return elements;
    }

    public Collection<IArchimateRelationship> getAllRelationships() {
        Collection<IArchimateRelationship> allRelationships = new ArrayList<>();
        for (List<IArchimateRelationship> relationships : profileRelationships.values()) {
            allRelationships.addAll(relationships);
        }
        return allRelationships;
    }

    public Set<String> getProfiles() {
        return profileDiagramObjects.keySet();
    }

    public String getYamlLikeOutput(boolean excludeIntraProfile) {
        return getYamlLikeOutput(excludeIntraProfile, null);
    }

    public String getYamlLikeOutput(boolean excludeIntraProfile, String menuPath) {
        StringBuilder output = new StringBuilder();

        // Ajouter le header avec le chemin du menu si fourni
        if (menuPath != null && !menuPath.isEmpty()) {
            output.append("=== ").append(menuPath).append(" ===\n");
        } else {
            output.append("=== Contenu Visuel du Grouping ===\n");
        }
        
        
        // Structure pour stocker les hiérarchies par profil
        Map<String, Map<IArchimateElement, Map<String, Set<IArchimateElement>>>> profileHierarchies = new LinkedHashMap<>();

        // Construire les hiérarchies pour chaque profil
        for (String profile : getProfiles()) {
            List<IArchimateElement> elements = getSortedElements(profile);
            Map<IArchimateElement, Map<String, Set<IArchimateElement>>> elementHierarchy = new LinkedHashMap<>();

            // Ajouter tous les éléments du profil
            for (IArchimateElement element : elements) {
                elementHierarchy.put(element, new LinkedHashMap<>());
            }

            // Ajouter les relations intra-profil si demandées
            if (!excludeIntraProfile) {
                List<IArchimateRelationship> relationships = profileRelationships.getOrDefault(profile, Collections.emptyList());

                // Organiser les relations par élément source et type
                for (IArchimateRelationship rel : relationships) {
                    String relType = rel.eClass().getName();
                    IArchimateElement source = (IArchimateElement) rel.getSource();
                    IArchimateElement target = (IArchimateElement) rel.getTarget();

                    if (source != null && target != null && elements.contains(source) && elements.contains(target)) {
                        elementHierarchy.computeIfAbsent(source, k -> new LinkedHashMap<>())
                            .computeIfAbsent(relType, k -> new LinkedHashSet<>())
                            .add(target);
                    }
                }
            }

            profileHierarchies.put(profile, elementHierarchy);

            output.append("Ensemble de [").append(profile).append("]:\n");

            // Afficher les éléments du profil
            for (IArchimateElement element : elements) {
                String elementName = formatElementName(element, profile);
                output.append("  - ").append(elementName).append("\n");
            }

            // Afficher les relations intra-profil si demandées
            if (!excludeIntraProfile && !elementHierarchy.isEmpty()) {
                output.append("\n  === Relations Intra-Profil ===\n");

                // Afficher les relations par élément source
                for (Map.Entry<IArchimateElement, Map<String, Set<IArchimateElement>>> elementEntry :
                     elementHierarchy.entrySet()) {

                    IArchimateElement source = elementEntry.getKey();
                    String sourceName = formatElementName(source, profile);

                    // Afficher les relations par type pour cet élément source
                    for (Map.Entry<String, Set<IArchimateElement>> relationEntry : elementEntry.getValue().entrySet()) {
                        String relType = relationEntry.getKey();
                        Set<IArchimateElement> targets = relationEntry.getValue();

                        output.append("    - ").append(sourceName)
                              .append(" (").append(relType).append(") :\n");

                        for (IArchimateElement target : targets) {
                            String targetName = formatElementName(target, profile);
                            output.append("      - ").append(targetName).append("\n");
                        }
                    }
                }
            }

            output.append("\n");
        }

        return output.toString();
    }
    
    
    private String formatElementName(IArchimateElement element, String profile) {
        List<String> specializations = ArcElementUtils.getSpecializationNames(element);
        String elementName = element.getName();

        if (specializations.isEmpty()) {
            // Élément sans profil spécifique (Default)
            return elementName; // Juste le nom, sans répétition de [Default]
        } else {
            // Élément avec profil spécifique
            return "[" + String.join(", ", specializations) + "] : " + elementName;
        }
    }

//    private String getIntraProfileRelationsYamlOutput(String profile) {
//        List<IArchimateRelationship> relationships = profileRelationships.getOrDefault(profile, Collections.emptyList());
//        if (relationships.isEmpty()) {
//            return "";
//        }
//
//        Map<String, Set<String>> relationsByType = new LinkedHashMap<>();
//
//        for (IArchimateRelationship rel : relationships) {
//            String relType = rel.eClass().getName();
//            IArchimateElement source = (IArchimateElement) rel.getSource();
//            IArchimateElement target = (IArchimateElement) rel.getTarget();
//
//            if (source != null && target != null) {
//                String sourceName = source.getName();
//                String targetName = target.getName();
//                String relationKey = sourceName + " -> " + targetName;
//
//                relationsByType.computeIfAbsent(relType, k -> new LinkedHashSet<>()).add(relationKey);
//            }
//        }
//
//        if (relationsByType.isEmpty()) {
//            return "";
//        }
//
//        StringBuilder output = new StringBuilder("  === Relations Intra-Profil ===\n");
//
//        for (Map.Entry<String, Set<String>> entry : relationsByType.entrySet()) {
//            String relType = entry.getKey();
//            output.append("  - Type: ").append(relType).append(":\n");
//
//            for (String relation : entry.getValue()) {
//                output.append("    - ").append(relation).append("\n");
//            }
//        }
//
//        output.append("\n");
//        return output.toString();
//    }

    public String getInterProfileRelationsYamlOutput() {
        // Structure pour stocker les relations organisées par profil source et type de relation
        Map<String, Map<String, Map<String, Set<IArchimateElement>>>> organizedRelations = new LinkedHashMap<>();

        // Ensemble pour suivre les relations déjà traitées
        Set<String> processedRelations = new HashSet<>();

        // Parcourir toutes les relations
        for (IArchimateRelationship relationship : getAllRelationships()) {
            String relType = relationship.eClass().getName();
            if (relType.equals("SpecializationRelationship") ||
                relType.equals("AggregationRelationship") ||
                relType.equals("CompositionRelationship")) {
                continue; // Ignorer ces relations pour les relations inter-profils
            }

            IArchimateElement source = (IArchimateElement) relationship.getSource();
            IArchimateElement target = (IArchimateElement) relationship.getTarget();

            if (source == null || target == null) continue;

            List<String> sourceSpecializations = ArcElementUtils.getSpecializationNames(source);
            List<String> targetSpecializations = ArcElementUtils.getSpecializationNames(target);

            String sourceProfile = sourceSpecializations.isEmpty() ? DEFAULT_PROFILE_NAME : sourceSpecializations.get(0);
            String targetProfile = targetSpecializations.isEmpty() ? DEFAULT_PROFILE_NAME : targetSpecializations.get(0);

            // Exclure les relations impliquant le profil 'Default' si l'option est activée
            if (excludeDefaultProfile && (sourceProfile.equals(DEFAULT_PROFILE_NAME) || targetProfile.equals(DEFAULT_PROFILE_NAME))) {
                continue;
            }

            // On ne s'intéresse qu'aux relations inter-profils
            if (!sourceProfile.equals(targetProfile)) {
                String relationKey = source.getName() + "->" + target.getName() + ":" + relType;

                // Vérifier si cette relation a déjà été traitée
                if (!processedRelations.contains(relationKey)) {
                    processedRelations.add(relationKey);

                    // Organiser les relations par profil source, type de relation, puis profil cible
                    organizedRelations
                        .computeIfAbsent(sourceProfile, k -> new LinkedHashMap<>())
                        .computeIfAbsent(relType, k -> new LinkedHashMap<>())
                        .computeIfAbsent(targetProfile, k -> new LinkedHashSet<>())
                        .add(target);
                }
            }
        }

        if (organizedRelations.isEmpty()) {
            return "\n=== Relations Inter-Profils ===\nAucune relation inter-profil trouvée.\n";
        }

        StringBuilder output = new StringBuilder("\n=== Relations Inter-Profils ===\n");

        // Ensemble pour éviter les doublons de profils sources
        Set<String> processedSourceProfiles = new LinkedHashSet<>();

        for (Map.Entry<String, Map<String, Map<String, Set<IArchimateElement>>>> sourceEntry : organizedRelations.entrySet()) {
            String sourceProfile = sourceEntry.getKey();

            if (processedSourceProfiles.contains(sourceProfile)) {
                continue; // Éviter les doublons
            }
            processedSourceProfiles.add(sourceProfile);

            output.append("Ensemble de [").append(sourceProfile).append("] :\n");

            // Ensemble pour éviter les doublons de types de relations
            Set<String> processedRelationTypes = new LinkedHashSet<>();

            // Parcourir les types de relations pour ce profil source
            for (Map.Entry<String, Map<String, Set<IArchimateElement>>> relationTypeEntry : sourceEntry.getValue().entrySet()) {
                String relType = relationTypeEntry.getKey();

                if (processedRelationTypes.contains(relType)) {
                    continue;
                }
                processedRelationTypes.add(relType);

                output.append("  - Type de relation: ").append(relType).append(" :\n");

                // Ensemble pour éviter les doublons de profils cibles
                Set<String> processedTargetProfiles = new LinkedHashSet<>();

                // Parcourir les profils cibles pour ce type de relation
                for (Map.Entry<String, Set<IArchimateElement>> targetEntry : relationTypeEntry.getValue().entrySet()) {
                    String targetProfile = targetEntry.getKey();

                    if (processedTargetProfiles.contains(targetProfile)) {
                        continue; // Éviter les doublons
                    }
                    processedTargetProfiles.add(targetProfile);

                    Set<IArchimateElement> targetElements = targetEntry.getValue();

                    output.append("    - Profil cible: [").append(targetProfile).append("] :\n");

                    // Ensemble pour éviter les doublons d'éléments cibles
                    Set<IArchimateElement> processedTargets = new LinkedHashSet<>();

                    // Trouver les éléments sources correspondants
                    List<IArchimateElement> sourceElements = profileElements.getOrDefault(sourceProfile, Collections.emptyList());

                    for (IArchimateElement source : sourceElements) {
                        // Vérifier si cet élément source a des cibles pour ce profil cible
                        boolean hasTargets = false;
                        for (IArchimateElement target : targetElements) {
                            if (!processedTargets.contains(target)) {
                                hasTargets = true;
                                break;
                            }
                        }

                        if (!hasTargets) continue;

                        String sourceName = formatElementName(source, sourceProfile);
                        output.append("      - ").append(sourceName).append(" :\n");

                        for (IArchimateElement target : targetElements) {
                            if (processedTargets.contains(target)) {
                                continue; // Éviter les doublons
                            }
                            processedTargets.add(target);

                            String targetName = formatElementName(target, targetProfile);
                            output.append("        - ").append(targetName).append("\n");
                        }
                    }
                }
            }
            output.append("\n");
        }

        return output.toString();
    }

    public String getFullYamlOutput(boolean excludeIntraProfile, boolean excludeDefault) {
        StringBuilder output = new StringBuilder();

        // Ajouter la hiérarchie des profils
        output.append(getYamlLikeOutput(excludeIntraProfile));

        // Créer une nouvelle instance avec les options souhaitées pour les relations inter-profils
        ArcProfileGroupingHierarchy tempHierarchy = new ArcProfileGroupingHierarchy(groupingObject, excludeDefault);
        tempHierarchy.profileElements = this.profileElements;
        tempHierarchy.profileRelationships = this.profileRelationships;

        // Ajouter les relations inter-profils
        output.append(tempHierarchy.getInterProfileRelationsYamlOutput());

        return output.toString();
    }
}