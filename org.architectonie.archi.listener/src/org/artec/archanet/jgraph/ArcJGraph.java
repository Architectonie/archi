package org.artec.archanet.jgraph;

import java.util.HashSet;
import java.util.LinkedList;
import java.util.Map;
import java.util.Queue;
import java.util.Set;
import java.util.function.BiPredicate;

import org.artec.archanet.abs.predicates.ProjectionTypes;
import org.artec.archanet.archi.constraints.ArchimateRelationClassType;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.RelationConstraintType;
import org.artec.archanet.jgraph.spaces.ArcArchiInitialSpace;
import org.artec.archi.graph.ArchiGraphAdapter;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.archi.graph.EdgeType;
import org.artec.naming.impl.ArcNamespacedID;
import org.eclipse.emf.ecore.EObject;
import org.jgrapht.Graph;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IFolder;
import com.archimatetool.model.impl.DiagramModelComponent;

/**
 * Graph implémenté avec JGraphT
 */

public class ArcJGraph extends ArchiGraphAdapter {

	public ArcJGraph(ArcNamespacedID namespaceID) {
		super(namespaceID);

	}

	/**
	 * Construit un espace étendu (éléments atteignables) à partir d'un ensemble
	 * d'éléments initiaux, en appliquant des contraintes de transitivité et une
	 * fonction de validation pour déterminer si un élément est atteignable depuis
	 * un autre.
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
	private Set<IArchimateModelObject> _old_buildExtendedSpace(Set<IArchimateModelObject> initialElements,
			ITransitivityLimit transitiveLimitConstraint, Set<?> constraintTypes,
			BiPredicate<IArchimateModelObject, IArchimateModelObject> validator) {

		Set<IArchimateModelObject> reachableElements = new HashSet<>();
		Set<IArchimateModelObject> visitedElements = new HashSet<>();
		Queue<ProjectionPath> queue = new LinkedList<>();

		// Initialisation : ajouter tous les éléments initiaux
		for (IArchimateModelObject element : initialElements) {
			IArchimateModelObject conceptualElement = unwrapConceptualElement(element);
			if (conceptualElement != null) {
				reachableElements.add(conceptualElement);
				visitedElements.add(conceptualElement);
				queue.add(new ProjectionPath(conceptualElement, 0));
			}
		}

		// Parcours en largeur
		int maxDepth = transitiveLimitConstraint.getLimit();
		while (!queue.isEmpty()) {
			ProjectionPath currentPath = queue.poll();
			IArchimateModelObject current = currentPath.element;
			int currentDepth = currentPath.distance;

			if (maxDepth != -1 && currentDepth >= maxDepth) {
				continue;
			}

			// Si current est un IArchimateElement, explorer ses relations
			if (current instanceof IArchimateElement) {
				IArchimateElement currentElement = (IArchimateElement) current;

				// Explorer les relations sortantes
				for (IArchimateRelationship relationship : currentElement.getSourceRelationships()) {
					IArchimateModelObject target = unwrapConceptualElement(relationship.getTarget());
					if (target != null) {
						// Ajouter la relation elle-même si elle est valide
						if (validator.test(current, relationship)) {
							if (!visitedElements.contains(relationship)) {
								visitedElements.add(relationship);
								reachableElements.add(relationship);
							}
						}
						// Ajouter la cible si elle est valide
						if (validator.test(current, target) && !visitedElements.contains(target)) {
							visitedElements.add(target);
							reachableElements.add(target);
							queue.add(new ProjectionPath(target, currentDepth + 1));
						}
					}
				}

				// Explorer les relations entrantes
				for (IArchimateRelationship relationship : currentElement.getTargetRelationships()) {
					IArchimateModelObject source = unwrapConceptualElement(relationship.getSource());
					if (source != null) {
						// Ajouter la relation elle-même si elle est valide
						if (validator.test(source, relationship)) {
							if (!visitedElements.contains(relationship)) {
								visitedElements.add(relationship);
								reachableElements.add(relationship);
							}
						}
						// Ajouter la source si elle est valide
						if (validator.test(source, current) && !visitedElements.contains(source)) {
							visitedElements.add(source);
							reachableElements.add(source);
							queue.add(new ProjectionPath(source, currentDepth + 1));
						}
					}
				}
			}
		}

		return reachableElements;
	}

	/**
	 * Construit un graphe étendu (ArcJGraph) à partir d'un ensemble d'éléments
	 * initiaux, en appliquant des contraintes de transitivité et une fonction de
	 * validation pour déterminer si un élément est atteignable depuis un autre.
	 *
	 * @param initialSpace              Éléments initiaux (espace initial ou de
	 *                                  projection).
	 * @param transitiveLimitConstraint Limite de transitivité.
	 * @param constraintTypes           Types de contraintes (RelationClassType ou
	 *                                  RelationConstraintType).
	 * @param validator                 Fonction pour valider si un élément est
	 *                                  atteignable depuis un autre.
	 * @return ArcJGraph contenant les éléments atteignables sous forme de sommets
	 *         et d'arêtes.
	 */
	public ArcJGraph buildExtendedGraph(ArcArchiInitialSpace initialSpace, ITransitivityLimit transitiveLimitConstraint,
			Set<?> constraintTypes, BiPredicate<IArchimateModelObject, IArchimateModelObject> validator) {
		// 1. Créer un graphe ArcJGraph pour stocker les éléments atteignables
		ArcJGraph extendedGraph = new ArcJGraph(new ArcNamespacedID("buildExtendedGraph", "initiakl"));
		Graph jGraphTGraph = extendedGraph.getGraph();

		// 2. Initialiser les ensembles pour le parcours
		Set<IArchimateModelObject> reachableElements = new HashSet<>();
		Set<IArchimateModelObject> visitedElements = new HashSet<>();
		Queue<ProjectionPath> queue = new LinkedList<>();

		// 3. Initialisation : ajouter tous les éléments initiaux au graphe et à la file
		for (IArchimateModelObject element : initialSpace.getInitialElements()) {
			IArchimateModelObject conceptualElement = unwrapConceptualElement(element);
			if (conceptualElement != null) {
				// Ajouter l'élément aux ensembles
				reachableElements.add(conceptualElement);
				visitedElements.add(conceptualElement);

				// Créer un sommet pour l'élément et l'ajouter au graphe
				ArcNamespacedID vertexId = new ArcNamespacedID("extended", conceptualElement.getId());
				ArchimateVertex vertex = new ArchimateVertex(conceptualElement, vertexId);
				jGraphTGraph.addVertex(vertex);

				// Ajouter à la file pour le parcours
				queue.add(new ProjectionPath(conceptualElement, 0));
			}
		}

		// 4. Parcours en largeur
		int maxDepth = transitiveLimitConstraint.getLimit();
		while (!queue.isEmpty()) {
			ProjectionPath currentPath = queue.poll();
			IArchimateModelObject current = currentPath.element;
			int currentDepth = currentPath.distance;

			if (maxDepth != -1 && currentDepth >= maxDepth) {
				continue;
			}

			// Si current est un IArchimateElement, explorer ses relations
			if (current instanceof IArchimateElement) {
				IArchimateElement currentElement = (IArchimateElement) current;
				ArchimateVertex currentVertex = findVertexByElement(currentElement);

				// Explorer les relations sortantes
				for (IArchimateRelationship relationship : currentElement.getSourceRelationships()) {
					IArchimateModelObject target = unwrapConceptualElement(relationship.getTarget());
					if (target != null) {
						// Ajouter la relation elle-même si elle est valide
						if (validator.test(current, relationship)) {
							if (!visitedElements.contains(relationship)) {
								visitedElements.add(relationship);
								reachableElements.add(relationship);

								// Ajouter la relation comme arête dans le graphe
								ArcNamespacedID edgeId = new ArcNamespacedID("extended", relationship.getId());
								EdgeType edgeType = mapRelationshipToEdgeType(relationship);
								ArchimateVertex targetVertex = findOrCreateVertex(target);
								if (currentVertex != null && targetVertex != null) {
									ArchimateEdge edge = new ArchimateEdge(relationship, edgeType, edgeId,
											currentVertex, targetVertex);
									jGraphTGraph.addEdge(edge, currentVertex, targetVertex);
								}
							}
						}
						// Ajouter la cible si elle est valide
						if (validator.test(current, target) && !visitedElements.contains(target)) {
							visitedElements.add(target);
							reachableElements.add(target);
							queue.add(new ProjectionPath(target, currentDepth + 1));

							// Ajouter la cible comme sommet dans le graphe
							findOrCreateVertex(target);
						}
					}
				}

				// Explorer les relations entrantes
				for (IArchimateRelationship relationship : currentElement.getTargetRelationships()) {
					IArchimateModelObject source = unwrapConceptualElement(relationship.getSource());
					if (source != null) {
						// Ajouter la relation elle-même si elle est valide
						if (validator.test(source, relationship)) {
							if (!visitedElements.contains(relationship)) {
								visitedElements.add(relationship);
								reachableElements.add(relationship);

								// Ajouter la relation comme arête dans le graphe
								ArcNamespacedID edgeId = new ArcNamespacedID("extended", relationship.getId());
								EdgeType edgeType = mapRelationshipToEdgeType(relationship);
								ArchimateVertex sourceVertex = findOrCreateVertex(source);
								if (sourceVertex != null && currentVertex != null) {
									ArchimateEdge edge = new ArchimateEdge(relationship, edgeType, edgeId, sourceVertex,
											currentVertex);
									jGraphTGraph.addEdge(edge, sourceVertex, currentVertex);
								}
							}
						}
						// Ajouter la source si elle est valide
						if (validator.test(source, current) && !visitedElements.contains(source)) {
							visitedElements.add(source);
							reachableElements.add(source);
							queue.add(new ProjectionPath(source, currentDepth + 1));

							// Ajouter la source comme sommet dans le graphe
							findOrCreateVertex(source);
						}
					}
				}
			}
		}

		return extendedGraph;
	}

	// Méthode utilitaire pour trouver ou créer un sommet dans le graphe
	ArchimateVertex findOrCreateVertex(IArchimateModelObject element) {
		ArchimateVertex vertex = findVertexByElement(element);
		if (vertex == null) {
			ArcNamespacedID vertexId = new ArcNamespacedID("extended", element.getId());
			vertex = new ArchimateVertex(element, vertexId);
			this.getGraph().addVertex(vertex);
		}
		return vertex;
	}

	// Méthode utilitaire pour trouver un sommet dans le graphe
	ArchimateVertex findVertexByElement(IArchimateModelObject element) {
		return (ArchimateVertex) getGraph().vertexSet().stream()
				.filter(v -> ((ArchimateVertex) v).getElement().equals(element)).findFirst().orElse(null);
	}

	/**
	 * Mappe un RelationConstraintType à un ProjectionType.
	 */
	ProjectionTypes mapConstraintTypeToProjectionType(
			IRelationConstraint<IArchimateModelObject, IArchimateModelObject> constraintType) {
		if (constraintType instanceof RelationConstraintType rel) {
			switch (rel) {
			case DIRECTLY_INCLUDED:
				return ProjectionTypes.DIRECTLY_INCLUDED;
			case TRANSITIVELY_INCLUDED:
				return ProjectionTypes.TRANSITIVELY_INCLUDED;
			case NON_VISIBLE:
				return ProjectionTypes.NON_VISIBLE;
			default:
				throw new IllegalArgumentException("RelationConstraintType inconnu : " + constraintType);
			}
		} else
			throw new IllegalArgumentException("IRelationConstraint inconnue : " + constraintType);
	}

	/**
	 * Ajoute récursivement tous les éléments et sous-dossiers d'un dossier à
	 * reachableElements. NE MODIFIE PAS le graphe.
	 */
	public void addFolderContentsToReachableElements(IFolder folder, Set<IArchimateModelObject> reachableElements) {

		// Ajouter le dossier lui-même
		reachableElements.add(folder);

		// Ajouter récursivement les sous-dossiers
		for (IFolder subFolder : folder.getFolders()) {
			addFolderContentsToReachableElements(subFolder, reachableElements);
		}

		// Ajouter tous les éléments du dossier
		for (EObject eObject : folder.getElements()) {
			if (eObject instanceof IArchimateModelObject) {
				IArchimateModelObject element = (IArchimateModelObject) eObject;
				reachableElements.add(element);

				// Si l'élément est un IArchimateElement, ajouter ses relations
				if (element instanceof IArchimateElement) {
					IArchimateElement archimateElement = (IArchimateElement) element;
					for (IArchimateRelationship relationship : archimateElement.getSourceRelationships()) {
						reachableElements.add(relationship);
					}
					for (IArchimateRelationship relationship : archimateElement.getTargetRelationships()) {
						reachableElements.add(relationship);
					}
				}
			}
		}
	}

	/**
	 * Déballage des éléments spéciaux comme DiagramModelArchimateObject pour
	 * obtenir l'élément conceptuel sous-jacent (ex: IArchimateElement).
	 */
	public static IArchimateModelObject unwrapConceptualElement(IArchimateModelObject element) {
		if (element instanceof com.archimatetool.model.impl.DiagramModelArchimateObject) {
			// Pour DiagramModelArchimateObject, on veut l'élément Archimate sous-jacent
			return ((com.archimatetool.model.impl.DiagramModelArchimateObject) element).getArchimateElement();
		}
		// Ajoutez ici d'autres cas particuliers si nécessaire
		return element;
	}

	/**
	 * Vérifie si une relation est de type valide (parmi les types autorisés).
	 */
	public static boolean isValidRelationType(IArchimateRelationship relationship,
			Set<IArchiRelationConstraint> validTypes) {
		return validTypes.stream()
				.anyMatch(type -> ((ArchimateRelationClassType) type).getRelationClass().isInstance(relationship));
	}

	/**
	 * Ajoute un élément Archimate au graphe. NE MODIFIE PAS projectedElements
	 * (c'est le rôle de buildExtendedProjectionSpace). NE CRÉE PAS de sommet pour
	 * le modèle lui-même (IArchimateModel).
	 */
	public void addElementToGraph(IArchimateModelObject element, ArcNamespacedID namespacedID,
			Set<IArchimateModel> models, Map<String, Integer> cardinalitiesByType) {

		// Récupération du modèle parent
		IArchimateModel model = null;
		if (element instanceof IArchimateElement) {
			model = ((IArchimateElement) element).getArchimateModel();
		} else if (element instanceof IArchimateRelationship) {
			model = ((IArchimateRelationship) element).getArchimateModel();
		} else if (element instanceof IFolder) {
			model = ((IFolder) element).getArchimateModel();
		} else if (element instanceof IArchimateModel) {
			model = (IArchimateModel) element;
		} else if (element instanceof DiagramModelComponent dmc) {
			model = dmc.getArchimateModel();
		}

		if (model != null) {
			models.add(model); // Le modèle est ajouté à l'ensemble des modèles, mais pas comme sommet
		}

		// NE PAS créer de sommet pour le modèle lui-même
		if (element instanceof IArchimateModel) {
			return; // On ne crée pas de sommet pour le modèle
		}

		// Création du sommet avec un ArcNamespacedID dédié
		ArcNamespacedID vertexNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
				namespacedID.getId() + "_" + element.getId());
		ArchimateVertex vertex = new ArchimateVertex(element, vertexNamespacedID);
		boolean wasAdded = getGraph().addVertex(vertex);

		// Mise à jour des cardinalités
		if (wasAdded) {
			String type = element.getClass().getSimpleName();
			cardinalitiesByType.merge(type, 1, Integer::sum);
		}
	}

	/**
	 * Ajoute récursivement tous les éléments, sous-dossiers et relations d'un
	 * dossier au graphe.
	 */
	public void addFolderContentsAndRelationshipsToGraph(IFolder folder, ArcNamespacedID namespacedID,
			Set<IArchimateModel> models, Map<String, Integer> cardinalitiesByType,
			Set<IArchimateModelObject> projectedElements, Set<IArchimateModelObject> reachableElements) {

		// Ajouter le dossier lui-même
		addElementToGraph(folder, namespacedID, models, cardinalitiesByType);
		reachableElements.add(folder);

		// Ajouter récursivement les sous-dossiers
		for (IFolder subFolder : folder.getFolders()) {
			addFolderContentsAndRelationshipsToGraph(subFolder, namespacedID, models, cardinalitiesByType,
					projectedElements, reachableElements);
		}

		// Ajouter tous les éléments du dossier
		for (EObject eObject : folder.getElements()) {
			if (eObject instanceof IArchimateModelObject) {
				IArchimateModelObject element = (IArchimateModelObject) eObject;
				addElementToGraph(element, namespacedID, models, cardinalitiesByType);
				reachableElements.add(element);

				// Si l'élément est un IArchimateElement, ajouter ses relations
				if (element instanceof IArchimateElement) {
					IArchimateElement archimateElement = (IArchimateElement) element;
					for (IArchimateRelationship relationship : archimateElement.getSourceRelationships()) {
						reachableElements.add(relationship);
					}
					for (IArchimateRelationship relationship : archimateElement.getTargetRelationships()) {
						reachableElements.add(relationship);
					}
				}
			}
		}
	}

	/**
	 * Ajoute les arêtes de type CONTAINER_FOLDING entre un dossier et ses
	 * sous-éléments (sous-dossiers ou éléments Archimate). Ces arêtes sont ajoutées
	 * UNIQUEMENT lors de la construction du graphe.
	 */
	public void addContainerFoldingEdges(ArcNamespacedID namespacedID) {

		// Parcourir tous les sommets du graphe
		for (ArchimateVertex folderVertex : getGraph().vertexSet()) {
			IArchimateModelObject element = folderVertex.getElement();

			// Si le sommet est un dossier, ajouter des arêtes CONTAINER_FOLDING vers ses
			// sous-éléments
			if (element instanceof IFolder) {
				IFolder folder = (IFolder) element;

				// Ajouter des arêtes vers les sous-dossiers
				for (IFolder subFolder : folder.getFolders()) {
					ArchimateVertex subFolderVertex = findVertexByElement(subFolder, namespacedID);
					if (subFolderVertex != null) {
						ArcNamespacedID edgeNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
								namespacedID.getId() + "_" + folder.getId() + "_contains_" + subFolder.getId());
						ArchimateEdge edge = new ArchimateEdge(null, // Pas de relation Archimate sous-jacente
								EdgeType.CONTAINER_FOLDING, edgeNamespacedID, folderVertex, folderVertex);
						getGraph().addEdge(folderVertex, subFolderVertex, edge);
					}
				}

				// Ajouter des arêtes vers les éléments Archimate du dossier
				for (EObject eObject : folder.getElements()) {
					if (eObject instanceof IArchimateModelObject) {
						IArchimateModelObject childElement = (IArchimateModelObject) eObject;
						ArchimateVertex childVertex = findVertexByElement(childElement, namespacedID);
						if (childVertex != null) {
							ArcNamespacedID edgeNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
									namespacedID.getId() + "_" + folder.getId() + "_contains_" + childElement.getId());
							ArchimateEdge edge = new ArchimateEdge(null, // Pas de relation Archimate sous-jacente
									EdgeType.CONTAINER_FOLDING, edgeNamespacedID, folderVertex, folderVertex);
							getGraph().addEdge(folderVertex, childVertex, edge);
						}
					}
				}
			}
		}
	}

	/**
	 * Ajoute les arêtes GRAPHIC_DMAO_TO_ARCHI_CONCEPT entre les éléments
	 * DiagramModelArchimateObject et leurs éléments conceptuels sous-jacents
	 * (IArchimateConcept).
	 */
	public void addCoreToVisualEdges(ArcNamespacedID namespacedID) {

		for (ArchimateVertex vertex : getGraph().vertexSet()) {
			IArchimateModelObject element = vertex.getElement();

			if (element instanceof com.archimatetool.model.impl.DiagramModelArchimateObject) {
				IArchimateModelObject archimateElement = ((com.archimatetool.model.impl.DiagramModelArchimateObject) element)
						.getArchimateElement();
				if (archimateElement != null) {
					ArchimateVertex coreVertex = findVertexByElement(archimateElement, namespacedID);
					if (coreVertex != null) {
						ArcNamespacedID edgeNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
								namespacedID.getId() + "_" + element.getId() + "_to_" + archimateElement.getId());
						ArchimateEdge edge = new ArchimateEdge(null, EdgeType.GRAPHIC_DMAO_TO_ARCHI_CONCEPT,
								edgeNamespacedID, vertex, coreVertex);
						getGraph().addEdge(vertex, coreVertex, edge);
					}
				}
			}
		}
	}

	/**
	 * Ajoute les relations Archimate existantes au graphe, en filtrant par type.
	 */
	void addArchimateRelationships(Set<IArchimateModelObject> elements, ArcNamespacedID namespacedID,
			Set<IArchiRelationConstraint> validRelationTypes) {

		for (IArchimateModelObject element : elements) {
			if (element instanceof IArchimateRelationship) {
				IArchimateRelationship relationship = (IArchimateRelationship) element;
				if (isValidRelationType(relationship, validRelationTypes)) {
					addRelationshipToGraph(relationship, namespacedID);
				}
			} else if (element instanceof IArchimateElement) {
				addElementRelationships((IArchimateElement) element, namespacedID, validRelationTypes);
			}
		}
	}

	/**
	 * Ajoute les relations d'un élément au graphe.
	 */
	private void addElementRelationships(IArchimateElement element, ArcNamespacedID namespacedID,
			Set<IArchiRelationConstraint> validRelationTypes) {

		// Ajout des relations où l'élément est la source
		for (IArchimateRelationship relationship : element.getSourceRelationships()) {
			if (isValidRelationType(relationship, validRelationTypes)) {
				addRelationshipToGraph(relationship, namespacedID);
			}
		}

		// Ajout des relations où l'élément est la cible
		for (IArchimateRelationship relationship : element.getTargetRelationships()) {
			if (isValidRelationType(relationship, validRelationTypes)) {
				addRelationshipToGraph(relationship, namespacedID);
			}
		}
	}

	/**
	 * Ajoute une relation au graphe.
	 */
	private void addRelationshipToGraph(IArchimateRelationship relationship, ArcNamespacedID namespacedID) {

		ArchimateVertex sourceVertex = findVertexByElement(relationship.getSource(), namespacedID);
		ArchimateVertex targetVertex = findVertexByElement(relationship.getTarget(), namespacedID);

		if (sourceVertex != null && targetVertex != null) {
			// Déterminer le type de l'arête en fonction de la classe de la relation
			EdgeType edgeType = mapRelationshipToEdgeType(relationship);
			ArcNamespacedID edgeNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
					namespacedID.getId() + "_" + relationship.getId());
			ArchimateEdge edge = new ArchimateEdge(relationship, edgeType, edgeNamespacedID, sourceVertex,
					targetVertex);
			getGraph().addEdge(sourceVertex, targetVertex, edge);
		}
	}

	/**
	 * Mappe une relation Archimate à un EdgeType. Utilise le nom de la classe de la
	 * relation pour trouver le EdgeType correspondant. Si le type n'est pas trouvé,
	 * retourne UNDETERMINED_RELATIONSHIP.
	 */
	private EdgeType mapRelationshipToEdgeType(IArchimateRelationship relationship) {
		String className = relationship.getClass().getSimpleName();

		// Essayer de trouver le EdgeType directement via valueOf
		try {
			return EdgeType.valueOf(className);
		} catch (IllegalArgumentException e) {
			// Si non trouvé, essayer via fromLabel
			EdgeType edgeType = EdgeType.fromLabel(className);
			if (edgeType != EdgeType.UNDETERMINED_RELATIONSHIP) {
				return edgeType;
			}
		}

		// Cas particulier : si la relation est de type DiagramModelArchimateObject →
		// IArchimateConcept
		// (ce cas ne devrait pas arriver ici, car DiagramModelArchimateObject n'est pas
		// une relation,
		// mais on le gère au cas où)
		if (relationship instanceof com.archimatetool.model.impl.DiagramModelArchimateObject) {
			return EdgeType.GRAPHIC_DMAO_TO_ARCHI_CONCEPT;
		}

		// Si rien ne correspond, retourner UNDETERMINED_RELATIONSHIP
		return EdgeType.UNDETERMINED_RELATIONSHIP;
	}

	/**
	 * Ajoute les relations de projection entre les éléments, avec une limite de
	 * transitivité. NE MODIFIE PAS projectedElements.
	 */
	void addProjectionRelations(Set<IArchimateModelObject> reachableElements,
			Set<IArchimateModelObject> projectedElements, ProjectionTypes projectionType, ArcNamespacedID namespacedID,
			int projectionLimit) {

		Set<IArchimateModelObject> visited = new HashSet<>();
		Queue<ProjectionPath> queue = new LinkedList<>();

		// Initialisation de la file avec les éléments de projectedElements
		for (IArchimateModelObject element : projectedElements) {
			if (reachableElements.contains(element)) {
				queue.add(new ProjectionPath(element, 0));
				visited.add(element);
			}
		}

		while (!queue.isEmpty()) {
			ProjectionPath currentPath = queue.poll();
			IArchimateModelObject current = currentPath.element;
			int currentDistance = currentPath.distance;

			if (currentDistance > projectionLimit && projectionLimit != -1) {
				continue; // On dépasse la limite de transitivité
			}

			for (IArchimateModelObject target : reachableElements) {
				if (current.equals(target) || visited.contains(target)) {
					continue;
				}

				// Vérifier si la relation de projection est valide
				RelationConstraintType constraintType = mapProjectionTypeToConstraintType(projectionType);
				if (constraintType.isSatisfiedBy(current, target)) {
					ArchimateVertex sourceVertex = findVertexByElement(current, namespacedID);
					ArchimateVertex targetVertex = findVertexByElement(target, namespacedID);

					if (sourceVertex != null && targetVertex != null) {
						ArcNamespacedID edgeNamespacedID = new ArcNamespacedID(namespacedID.getNamespace(),
								namespacedID.getId() + "_" + current.getId() + "_" + target.getId() + "_"
										+ projectionType.hashCode());
						EdgeType edgeType = mapProjectionTypeToEdgeType(projectionType);
						ArchimateEdge edge = new ArchimateEdge(null, // Pas de relation Archimate sous-jacente
								edgeType, edgeNamespacedID, sourceVertex, targetVertex);
						getGraph().addEdge(sourceVertex, targetVertex, edge);

						if (!visited.contains(target)) {
							visited.add(target);
							queue.add(new ProjectionPath(target, currentDistance + 1));
						}
					}
				}
			}
		}
	}

	/**
	 * Mappe un ProjectionType à un EdgeType.
	 */
	private EdgeType mapProjectionTypeToEdgeType(ProjectionTypes projectionType) {
		switch (projectionType) {
		case DIRECTLY_INCLUDED:
			return EdgeType.DIRECTLY_INCLUDED;
		case TRANSITIVELY_INCLUDED:
			return EdgeType.TRANSITIVELY_INCLUDED;
		case NON_VISIBLE:
			return EdgeType.NON_VISIBLE;
		default:
			throw new IllegalArgumentException("ProjectionType inconnu : " + projectionType);
		}
	}

	/**
	 * Mappe un ProjectionType à un RelationConstraintType.
	 */
	private RelationConstraintType mapProjectionTypeToConstraintType(ProjectionTypes projectionType) {
		switch (projectionType) {
		case DIRECTLY_INCLUDED:
			return RelationConstraintType.DIRECTLY_INCLUDED;
		case TRANSITIVELY_INCLUDED:
			return RelationConstraintType.TRANSITIVELY_INCLUDED;
		case NON_VISIBLE:
			return RelationConstraintType.NON_VISIBLE;
		default:
			throw new IllegalArgumentException("ProjectionType inconnu : " + projectionType);
		}
	}

	/**
	 * Classe interne pour suivre le chemin de projection et la distance.
	 */
	private static class ProjectionPath {
		IArchimateModelObject element;
		int distance;

		ProjectionPath(IArchimateModelObject element, int distance) {
			this.element = element;
			this.distance = distance;
		}
	}

	/**
	 * Trouve un sommet dans le graphe correspondant à un élément Archimate.
	 */
	public ArchimateVertex findVertexByElement(IArchimateModelObject element, ArcNamespacedID namespacedID) {

		return getGraph().vertexSet().stream()
				.filter(v -> v.getElement().equals(element) && v.getNamespace().equals(namespacedID.getNamespace()))
				.findFirst().orElse(null);
	}

}