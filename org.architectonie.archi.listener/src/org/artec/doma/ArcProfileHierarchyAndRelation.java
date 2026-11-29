package org.artec.doma;

import java.util.*;
import java.util.stream.Collectors;

import com.archimatetool.model.*;

/**
 * Gère la hiérarchie et les relations entre éléments Archimate portant un profil.
 * Se concentre sur les relations "inter-profils" avec une granularité par élément source.
 */
public class ArcProfileHierarchyAndRelation {
    final Map<String, List<IArchimateElement>> profileElements;
    private final Map<String, Map<IArchimateElement, Map<String, Set<IArchimateElement>>>> relationsByElement;
    final boolean excludeDefaultProfile;

    /**
     * Constructeur par défaut (exclut le profil 'Default')
     */
    public ArcProfileHierarchyAndRelation(Collection<IArchimateElement> elements, Collection<IArchimateRelationship> relationships) {
        this(elements, relationships, true);
    }

    /**
     * Constructeur avec option pour exclure le profil 'Default'
     * @param excludeDefaultProfile Si true, exclut le profil 'Default' des relations
     */
    public ArcProfileHierarchyAndRelation(Collection<IArchimateElement> elements,
                                           Collection<IArchimateRelationship> relationships,
                                           boolean excludeDefaultProfile) {
        this.profileElements = new HashMap<>();
        this.relationsByElement = new HashMap<>();
        this.excludeDefaultProfile = excludeDefaultProfile;
        buildHierarchies(elements);
        buildRelations(elements, relationships);
    }

    private void buildHierarchies(Collection<IArchimateElement> elements) {
        for (IArchimateElement element : elements) {
            List<String> specializations = ArcElementUtils.getSpecializationNames(element);
            String profile = specializations.isEmpty() ? "Default" : specializations.get(0);

            // Ne pas ajouter les éléments du profil 'Default' si l'option est activée
            if (!excludeDefaultProfile || !profile.equals("Default")) {
                profileElements.computeIfAbsent(profile, k -> new ArrayList<>()).add(element);
            }
        }
    }

    private void buildRelations(Collection<IArchimateElement> elements, Collection<IArchimateRelationship> relationships) {
        // Initialiser la structure pour chaque profil
        for (String profile : profileElements.keySet()) {
            relationsByElement.put(profile, new HashMap<>());
            for (IArchimateElement element : profileElements.get(profile)) {
                relationsByElement.get(profile).put(element, new HashMap<>());
            }
        }

        for (IArchimateRelationship relationship : relationships) {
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

            String sourceProfile = sourceSpecializations.isEmpty() ? "Default" : sourceSpecializations.get(0);
            String targetProfile = targetSpecializations.isEmpty() ? "Default" : targetSpecializations.get(0);

            // Exclure les relations impliquant le profil 'Default' si l'option est activée
            if (excludeDefaultProfile && (sourceProfile.equals("Default") || targetProfile.equals("Default"))) {
                continue;
            }

            // On ne s'intéresse qu'aux relations inter-profils
            if (!sourceProfile.equals(targetProfile)) {
                // Ajouter la relation pour la source
                relationsByElement
                    .computeIfAbsent(sourceProfile, k -> new HashMap<>())
                    .computeIfAbsent(source, k -> new HashMap<>())
                    .computeIfAbsent(targetProfile, k -> new LinkedHashSet<>())
                    .add(target);

                // Ajouter la relation pour la cible (bidirectionnel)
                relationsByElement
                    .computeIfAbsent(targetProfile, k -> new HashMap<>())
                    .computeIfAbsent(target, k -> new HashMap<>())
                    .computeIfAbsent(sourceProfile, k -> new LinkedHashSet<>())
                    .add(source);
            }
        }
    }

    public List<IArchimateElement> getSortedElements(String profile) {
        List<IArchimateElement> elements = profileElements.getOrDefault(profile, Collections.emptyList());
        elements.sort(new ArcArchimateElementSetComparator(elements, getAllRelationships(), false));
        return elements;
    }

    Collection<IArchimateRelationship> getAllRelationships() {
        Collection<IArchimateRelationship> allRelationships = new ArrayList<>();
        for (IArchimateElement source : profileElements.values().stream().flatMap(List::stream).toList()) {
            allRelationships.addAll(source.getSourceRelationships());
            allRelationships.addAll(source.getTargetRelationships());
        }
        return allRelationships;
    }

    public Set<String> getProfiles() {
        return profileElements.keySet();
    }

    public String getRelationsYamlOutput() {
        if (relationsByElement.isEmpty() || relationsByElement.values().stream().allMatch(Map::isEmpty)) {
            return "\n=== Relations Inter-Profils (2) ===\nAucune relation inter-profil trouvée.\n";
        }

        StringBuilder output = new StringBuilder("\n=== Relations Inter-Profiles (2) ===\n");

        for (Map.Entry<String, Map<IArchimateElement, Map<String, Set<IArchimateElement>>>> profileEntry :
             relationsByElement.entrySet()) {
            String sourceProfile = profileEntry.getKey();
            Map<IArchimateElement, Map<String, Set<IArchimateElement>>> elementRelations = profileEntry.getValue();

            // Trouver tous les profils cibles pour ce profil source
            Set<String> targetProfiles = new LinkedHashSet<>();
            for (Map<String, Set<IArchimateElement>> targets : elementRelations.values()) {
                targetProfiles.addAll(targets.keySet());
            }

            if (targetProfiles.isEmpty()) {
                continue;
            }

            output.append("Ensemble de [").append(sourceProfile).append("] -- [")
                  .append(String.join("] et [", targetProfiles))
                  .append("] :\n");

            // Trier les éléments sources
            List<IArchimateElement> sortedSources = getSortedElements(sourceProfile);

            for (IArchimateElement source : sortedSources) {
                Map<String, Set<IArchimateElement>> sourceRelations = elementRelations.getOrDefault(source, new HashMap<>());
                if (sourceRelations.isEmpty()) {
                    continue;
                }

                List<String> sourceSpecializations = ArcElementUtils.getSpecializationNames(source);
                String sourceName = source.getName();
                if (!sourceSpecializations.isEmpty()) {
                    sourceName = "[" + String.join(", ", sourceSpecializations) + "] : " + sourceName;
                }

                output.append("  - ").append(sourceName).append(" :\n");

                for (Map.Entry<String, Set<IArchimateElement>> targetEntry : sourceRelations.entrySet()) {
                    String targetProfile = targetEntry.getKey();
                    Set<IArchimateElement> targetElements = targetEntry.getValue();

                    // Trier les éléments cibles
                    List<IArchimateElement> sortedTargets = new ArrayList<>(targetElements);
                    sortedTargets.sort(new ArcArchimateElementSetComparator(
                        sortedTargets, getAllRelationships(), false));

                    for (IArchimateElement target : sortedTargets) {
                        List<String> targetSpecializations = ArcElementUtils.getSpecializationNames(target);
                        String targetName = target.getName(); // Nom pur sans profil

                        output.append("    - [").append(targetProfile).append("] : ").append(targetName).append("\n");
                    }
                }
            }
            output.append("\n");
        }

        return output.toString();
    }

    // Nouvelle méthode pour obtenir la sortie complète sans exclure 'Default'
    public String getFullYamlOutputWithDefault() {
        // Créer une nouvelle instance avec excludeDefaultProfile = false
        ArcProfileHierarchyAndRelation managerWithDefault = new ArcProfileHierarchyAndRelation(
            profileElements.values().stream().flatMap(List::stream).collect(Collectors.toList()),
            getAllRelationships(),
            false
        );

        StringBuilder output = new StringBuilder("=== Contenu Visuel du Grouping ===\n");

        // Ajouter tous les profils, y compris 'Default'
        for (String profile : managerWithDefault.profileElements.keySet()) {
            output.append("Ensemble de [").append(profile).append("]:\n");

            for (IArchimateElement element : managerWithDefault.getSortedElements(profile)) {
                List<String> specializations = ArcElementUtils.getSpecializationNames(element);
                String elementName = element.getName();

                if (!specializations.isEmpty()) {
                    elementName = "[" + String.join(", ", specializations) + "] : " + elementName;
                }

                output.append("  - ").append(elementName).append("\n");
            }

            output.append("\n");
        }

        // Ajouter les relations inter-profils (incluant 'Default')
        output.append(managerWithDefault.getRelationsYamlOutput());

        return output.toString();
    }

    public String getFullYamlOutput() {
        StringBuilder output = new StringBuilder("=== Contenu Visuel du Grouping ===\n");

        for (String profile : profileElements.keySet()) {
            output.append("Ensemble de [").append(profile).append("]:\n");

            for (IArchimateElement element : getSortedElements(profile)) {
                List<String> specializations = ArcElementUtils.getSpecializationNames(element);
                String elementName = element.getName();

                if (!specializations.isEmpty()) {
                    elementName = "[" + String.join(", ", specializations) + "] : " + elementName;
                }

                output.append("  - ").append(elementName).append("\n");
            }

            output.append("\n");
        }

        output.append(getRelationsYamlOutput());
        return output.toString();
    }
}