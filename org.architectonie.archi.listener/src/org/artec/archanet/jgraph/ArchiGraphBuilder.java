package org.artec.archanet.jgraph;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.BiPredicate;


import org.artec.archanet.abs.predicates.ProjectionTypes;
import org.artec.archanet.archi.constraints.ArchimateRelationClassType;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.RelationConstraintType;
import org.artec.archanet.archi.constraints.TransitivityLimitConstraint;
import org.artec.archanet.jgraph.results.ResultiveProjection;
import org.artec.archanet.jgraph.spaces.ArcArchiInitialSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedProjectionSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateProjectionSpace;
import org.artec.archanet.jgraph.spaces.IInitialSpace;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.archi.graph.abs.IArchimateGraphBuilder;
import org.artec.graph.abs.IGraph;
import org.artec.graph.abs.INodeExtractor;
import org.artec.naming.impl.ArcNamespacedID;
import org.artec.spaces.abs.IRelationExtractor;
import org.artec.spaces.abs.ISpace;
import org.artec.spaces.abs.ISpaceTraversal;
import org.eclipse.emf.ecore.EObject;


import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IFolder;

public class ArchiGraphBuilder implements IArchimateGraphBuilder {

	
    // --- Méthode pour construire un graphe étendu à partir d'un espace ---
	public IGraph<ArchimateVertex, ArchimateEdge> buildByExtraction_ExtendedGraph_FromSpace(
        ISpace<IArchimateModelObject> space,
        INodeExtractor<ArchimateVertex> nodeExtractor,
        IRelationExtractor<ArchimateVertex, ArchimateEdge> relationExtractor,
        ISpaceTraversal<ArchimateVertex> traversal,
        int depth
    ) {
        // 1. Créer un graphe temporaire pour l'extraction
        ArcJGraph tempGraph = new ArcJGraph(new ArcNamespacedID("buildByExtraction_ExtendedGraph_FromSpace", "Extension"));

        // 2. Ajouter les éléments de l'espace au graphe temporaire
        for (IArchimateModelObject element : space.getElements()) {
            if (!(element instanceof IArchimateModel)) {
                ArcNamespacedID vertexId = new ArcNamespacedID("temp", element.getId());
                ArchimateVertex vertex = new ArchimateVertex(element, vertexId);
                tempGraph.addVertex(vertex);
            }
        }

        // 3. Extraire les nœuds et les relations
        Set<ArchimateVertex> nodes = nodeExtractor.extractNodes(tempGraph);
        if (traversal != null) {
            nodes = traversal.traverse(tempGraph, nodes, depth);
        }
        Set<ArchimateEdge> relations = relationExtractor.extractRelations(tempGraph, nodes);

        // 4. Construire le graphe final
        ArcJGraph finalGraph = new ArcJGraph(new ArcNamespacedID("buildByExtraction_ExtendedGraph_FromSpace", "Final"));
        for (ArchimateVertex node : nodes) {
            finalGraph.addVertex(node);
        }
        for (ArchimateEdge edge : relations) {
            finalGraph.addEdge(edge.getSource(), edge.getTarget(), edge);
        }

        return finalGraph;
    }


    
	@Override
	public IGraph<ArchimateVertex, ArchimateEdge> buildGraph(ISpace<IArchimateModelObject> space,
			INodeExtractor<ArchimateVertex> nodeExtractor,
			IRelationExtractor<ArchimateVertex, ArchimateEdge> relationExtractor,
			ISpaceTraversal<ArchimateVertex> traversal, int depth) {
		// 1. Créer un graphe temporaire pour l'extraction
		IGraph<ArchimateVertex, ArchimateEdge> tempGraph = new ArcJGraph(new ArcNamespacedID("buildGraph", "initial"));

		// 2. Ajouter les éléments de l'espace au graphe temporaire
		for (IArchimateModelObject element : space.getElements()) {
			if (!(element instanceof com.archimatetool.model.IArchimateModel)) {
				ArcNamespacedID vertexId = new ArcNamespacedID("temp", element.getId());
				ArchimateVertex vertex = new ArchimateVertex(element, vertexId);
				tempGraph.addVertex(vertex);
			}
		}

		// 3. Créer un adaptateur pour IGraph
		IGraph<ArchimateVertex, ArchimateEdge> graphAdapter = new ArcJGraph(new ArcNamespacedID("buildGraph", "graphAdapter"));

		// 4. Extraire les nœuds initiaux
		Set<ArchimateVertex> nodes = nodeExtractor.extractNodes(graphAdapter);

		// 5. Étendre les nœuds via un parcours (si nécessaire)
		if (traversal != null) {
			nodes = traversal.traverse(graphAdapter, nodes, depth);
		}

		// 6. Extraire les relations entre les nœuds
		Set<ArchimateEdge> relations = relationExtractor.extractRelations(graphAdapter, nodes);

		// 7. Construire le graphe final
		ArcJGraph finalGraph = new ArcJGraph(new ArcNamespacedID("buildGraph", "Projectif"));
		for (ArchimateVertex node : nodes) {
			finalGraph.addVertex(node);
		}
		for (ArchimateEdge edge : relations) {
			finalGraph.addEdge( edge.getSource(), edge.getTarget(), edge);
		}

		return finalGraph;
	}
	
	
	
	
	/**
	 * Construit un graphe JGraphT à partir d'un modèle Archimate complet.
	 * Cette méthode prépare automatiquement les espaces et contraintes pour construire un graphe total.
	 *
	 * @param namespace Raison sémantique du graphe.
	 * @param id       Identifiant unique du graphe.
	 * @param model    Modèle Archimate à partir duquel construire le graphe.
	 * @return Résultat de la projection (graphe + métadonnées + espaces).
	 */
	public static ResultiveProjection buildGraph(
	        String namespace,
	        String id,
	        IArchimateModel model) {

	    // 1. Préparation de l'espace initial : tous les dossiers du modèle
	    Set<IArchimateModelObject> initialElements = new HashSet<>();
	    for (IFolder folder : model.getFolders()) {
	        initialElements.add(folder);
	    }
	    ArcArchiInitialSpace initialSpace = new ArcArchiInitialSpace(initialElements);


	    // 2. Contraintes pour l'espace initial étendu : toutes les relations Archimate
	    Set<IArchiRelationConstraint> initialRelationTypes = ArchimateRelationClassType.buildSetOfRelationConstraint( Set.of(IArchimateRelationship.class));
	    
	    ITransitivityLimit extensionLimitConstraint = new TransitivityLimitConstraint(-1); // Infini

        ArcJGraph extendedInitialGraph = new ArcJGraph(new ArcNamespacedID("buildGraph", "extendedInitialGraph"));
	    ArcArchimateExtendedSpace extendedInitialSpace = new ArcArchimateExtendedSpace(initialSpace, 
	    		initialRelationTypes, 
	    		extensionLimitConstraint, 
	    		null,
	    		extendedInitialGraph);
	    
	    
	    // 3. Préparation de l'espace de projection : tous les éléments du modèle
	    Set<IArchimateModelObject> projectedElements = new HashSet<>();
	    for (IFolder folder : model.getFolders()) {
	        addFolderContentsToSet(folder, projectedElements);
	    }
	    Set<IRelationConstraint<IArchimateModelObject,IArchimateModelObject>> projectionConstraintTypes = RelationConstraintType.getSetOfAllRelationConstraint();
	    
	    
	    ITransitivityLimit projectionLimitConstraint = new TransitivityLimitConstraint(-1); // Infini
	    ArcArchimateProjectionSpace projectionSpace = new ArcArchimateProjectionSpace(
	    		initialSpace,
	        projectionConstraintTypes,
	        projectionLimitConstraint
	    );

	    // 4. Appel de la méthode principale pour construire le graphe
	    return buildGraph(
	        namespace,
	        id,
	        initialSpace,
	        extendedInitialSpace,
	        projectionSpace
	    );
	}
	
	

	/**
	 * Construit un graphe JGraphT à partir des espaces et contraintes de projection.
	 *
	 * @param namespace               Raison sémantique du graphe.
	 * @param id                      Identifiant unique du graphe.
	 * @param initialSpace            Espace initial.
	 * @param transitiveLimit         Limite de transitivité pour l'espace initial étendu.
	 * @param initialRelationTypes    Types de relations pour étendre l'espace initial.
	 * @param projectionSpace         Espace de projection.
	 * @return Résultat de la projection (graphe + métadonnées + espaces).
	 */
	public static ResultiveProjection buildGraph(
	        String namespace,
	        String id,
	        ArcArchiInitialSpace initialSpace,
	        ArcArchimateExtendedSpace extendedInitialSpace,
	        ArcArchimateProjectionSpace projectionSpace) {

	    ArcNamespacedID namespacedID = new ArcNamespacedID(namespace, id);

        
        
	    // 1. Collecte des métadonnées
	    Set<IArchimateModel> models = new HashSet<>();
	    Map<String, Integer> cardinalitiesByType = new HashMap<>();
	    Set<IArchimateModelObject> allProjectedElements = new HashSet<>(projectionSpace.getInitialElements());
	    Set<ProjectionTypes> usedProjectionTypes = new HashSet<>();

	    // 2. Construction de l'espace initial étendu
	    ITransitivityLimit initialTransitivityLimit = new TransitivityLimitConstraint(extendedInitialSpace.getLimit());
//		ArcArchimateExtendedSpace extendedInitialSpace = buildExtendedInitialSpace(initialSpace,
//				initialTransitivityLimit, initialRelationTypes);

	    // 3. Construction de l'espace de projection étendu
	    ArcArchimateExtendedProjectionSpace extendedProjectionSpace = ArchiGraphBuilder.buildExtendedProjectionSpace(projectionSpace);

	    
	    
	    // 4. Initialisation du graphe (thread-safe)
	    ArcJGraph graph =
	        new ArcJGraph(new ArcNamespacedID("buildGraph", "?"));
	    
	    // 5. Ajout des éléments de l'espace initial étendu au graphe
	    for (IArchimateModelObject element : extendedInitialSpace.getInitialElements()) {
	        if (!(element instanceof IArchimateModel)) { // Exclure le modèle lui-même
	        	graph.addElementToGraph(element, namespacedID, models, cardinalitiesByType);
	        }
	    }

	    // 6. Ajout des éléments de l'espace de projection étendu au graphe
	    for (IArchimateModelObject element : extendedProjectionSpace.getInitialElements()) {
	        if (!(element instanceof IArchimateModel)) { // Exclure le modèle lui-même
	        	graph.addElementToGraph(element, namespacedID, models, cardinalitiesByType);
	            allProjectedElements.add(element);
	        }
	    }

	    // 7. Ajout des relations Archimate existantes dans l'espace initial étendu
	    graph.addArchimateRelationships(
	        extendedInitialSpace.getInitialElements(), namespacedID, extendedInitialSpace.getRelationTypes()
	    );

	    // 8. Ajout des relations de projection
	    for (IRelationConstraint<IArchimateModelObject, IArchimateModelObject> constraintType : projectionSpace.getConstraintTypes()) {
	        ProjectionTypes projectionType = graph.mapConstraintTypeToProjectionType(constraintType);
	        if (projectionType != null) {
	            usedProjectionTypes.add(projectionType);
	            graph.addProjectionRelations(
	                 extendedInitialSpace.getInitialElements(),
	                extendedProjectionSpace.getInitialElements(), projectionType, namespacedID,
	                projectionSpace.getProjectionLimitConstraint().getLimit()
	            );
	        }
	    }

	    // 9. Ajout des arêtes CONTAINER_FOLDING entre les dossiers et leurs sous-éléments
	    graph.addContainerFoldingEdges(namespacedID);

	    // 10. Ajout des arêtes GRAPHIC_DMAO_TO_ARCHI_CONCEPT entre les éléments DiagramModelArchimateObject et leurs éléments conceptuels
	    graph.addCoreToVisualEdges( namespacedID);

	    // 11. Construction du résultat final
	    return new ResultiveProjection(
	         graph,
	        namespacedID,
	        models,
	        cardinalitiesByType,
	        usedProjectionTypes,
	        allProjectedElements,
	        initialSpace,
	        extendedInitialSpace,
	        projectionSpace,
	        extendedProjectionSpace
	    );
	}
	
	
	/**
	 * Construit l'espace initial étendu (éléments atteignables depuis l'espace
	 * initial). NE MODIFIE PAS le graphe.
	 *
	 * @param initialSpace              Espace initial.
	 * @param transitiveLimitConstraint Limite de transitivité.
	 * @param relationTypes             Types de relations pour étendre l'espace.
	 * @return ExtendedSpace contenant les éléments atteignables.
	 */
	/**
	 * Construit l'espace initial étendu (éléments atteignables depuis l'espace
	 * initial).
	 */
	public static ArcArchimateExtendedSpace buildExtendedInitialSpace(ArcArchiInitialSpace initialSpace,
			ITransitivityLimit transitiveLimitConstraint, Set<IArchiRelationConstraint> relationTypes) {

	    // 4. Initialisation du graphe (thread-safe)
	    ArcJGraph graph =
	        new ArcJGraph(new ArcNamespacedID("buildExtendedInitialSpace", "initialSpace"));
		// Préparer les éléments initiaux
		Set<IArchimateModelObject> initialElements = new HashSet<>();
		for (IArchimateModelObject element : initialSpace.getInitialElements()) {
			if (element instanceof IFolder) {
				graph.addFolderContentsToReachableElements((IFolder) element, initialElements);
			} else if (element instanceof IArchimateModel) {
				IArchimateModel model = (IArchimateModel) element;
				for (IFolder folder : model.getFolders()) {
					graph.addFolderContentsToReachableElements(folder, initialElements);
				}
			} else {
				initialElements.add(element);
			}
		}

		// Définir le validateur pour les relations Archimate
		BiPredicate<IArchimateModelObject, IArchimateModelObject> validator = (source, target) -> {
			if (target instanceof IArchimateRelationship) {
				return ArcJGraph.isValidRelationType((IArchimateRelationship) target, relationTypes);
			}
			if (source instanceof IArchimateElement && target instanceof IArchimateElement) {
				// Vérifier s'il existe une relation valide entre source et target
				for (IArchimateRelationship relationship : ((IArchimateElement) source).getSourceRelationships()) {
					if (relationship.getTarget().equals(target) && isValidRelationType(relationship, relationTypes)) {
						return true;
					}
				}
				for (IArchimateRelationship relationship : ((IArchimateElement) source).getTargetRelationships()) {
					if (relationship.getSource().equals(target) && isValidRelationType(relationship, relationTypes)) {
						return true;
					}
				}
			}
			return false;
		};

		// Construire l'espace étendu
		ArcArchimateExtendedSpace ret = buildExtendedSpace(new ArcArchiInitialSpace(initialElements), relationTypes,
				transitiveLimitConstraint, validator);

		return ret;
	}

	/**
	 * Construit l'espace de projection étendu en appliquant les contraintes de
	 * projection.
	 */
	/**
	 * Construit l'espace de projection étendu en appliquant les contraintes de
	 * projection.
	 */
	private static ArcArchimateExtendedProjectionSpace buildExtendedProjectionSpace(
			ArcArchimateProjectionSpace projectionSpace) {

		// Définir le validateur pour les contraintes de projection
		BiPredicate<IArchimateModelObject, IArchimateModelObject> validator = (source, target) -> {
			if (target instanceof IArchimateRelationship) {
				// Les relations sont incluses si elles sont valides selon les contraintes de
				// projection
				for (IRelationConstraint<IArchimateModelObject, IArchimateModelObject> constraintType : projectionSpace
						.getConstraintTypes()) {
					if (constraintType.isSatisfiedBy(source, target)) {
						return true;
					}
				}
			} else {
				// Les éléments sont inclus si ils sont valides selon les contraintes de
				// projection
				for (IRelationConstraint<IArchimateModelObject, IArchimateModelObject> constraintType : projectionSpace
						.getConstraintTypes()) {
					if (constraintType.isSatisfiedBy(source, target)) {
						return true;
					}
				}
			}
			return false;
		};

		// Construire l'espace étendu

		ArcArchimateExtendedProjectionSpace ret = new ArcArchimateExtendedProjectionSpace(
				(IInitialSpace<IArchimateModelObject>) projectionSpace, projectionSpace.getConstraintTypes(),
				projectionSpace.getProjectionLimitConstraint(), validator, new ArcJGraph(new ArcNamespacedID("buildExtendedProjectionSpace", "projection")));

		return ret;
	}
	
	/**
	 * Construit un espace étendu (éléments atteignables) à partir d'un ensemble
	 * d'éléments initiaux, en appliquant des contraintes de transitivité et une
	 * fonction de validation pour déterminer si un élément est atteignable depuis
	 * un autre.
	 * 
	 * Ke fait au travers d'un graphe.
	 *
	 * @param initialElements           Éléments initiaux (espace initial ou de
	 *                                  projection).
	 * @param transitiveLimitConstraint Limite de transitivité.
	 * @param constraintTypes           Types de contraintes (RelationClassType ou
	 *                                  RelationConstraintType).
	 * @param validator                 Fonction pour valider si un élément est
	 *                                  atteignable depuis un autre.
	 * @return Set des éléments atteignables.
	 */
	private static ArcArchimateExtendedSpace buildExtendedSpace(ArcArchiInitialSpace initialSpace,
			Set<IArchiRelationConstraint> constraintTypes, ITransitivityLimit transitiveLimitConstraint,
			BiPredicate<IArchimateModelObject, IArchimateModelObject> validator) {

		ArcJGraph l_graph = new ArcJGraph(new ArcNamespacedID("buildExtendedSpace", "initialSpace"));
		ArcArchimateExtendedSpace extendedGraphenSpace = new ArcArchimateExtendedSpace(initialSpace, constraintTypes,
				transitiveLimitConstraint, validator, l_graph);

		return extendedGraphenSpace;

	}
	/**
	 * Ajoute récursivement tous les éléments et sous-dossiers d'un dossier à un ensemble.
	 */
	private static void addFolderContentsToSet(IFolder folder, Set<IArchimateModelObject> elements) {
	    elements.add(folder);
	    for (IFolder subFolder : folder.getFolders()) {
	        addFolderContentsToSet(subFolder, elements);
	    }
	    for (EObject eObject : folder.getElements()) {
	        if (eObject instanceof IArchimateModelObject) {
	            elements.add((IArchimateModelObject) eObject);
	        }
	    }
	}
	
	/**
	 * Vérifie si une relation est de type valide (parmi les types autorisés).
	 */
	private static boolean isValidRelationType(IArchimateRelationship relationship,
			Set<IArchiRelationConstraint> validTypes) {
		return ArcJGraph.isValidRelationType(relationship, validTypes);
	}




	
}