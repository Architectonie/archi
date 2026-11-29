package org.artec.archanet.jgraph.samples;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.artec.archanet.archi.constraints.ArchimateRelationClassType;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.RelationConstraintType;
import org.artec.archanet.archi.constraints.TransitivityLimitConstraint;
import org.artec.archanet.jgraph.ArcJGraph;

import org.artec.archanet.jgraph.ArchiGraphBuilder;
import org.artec.archanet.jgraph.results.ResultiveProjection;
import org.artec.archanet.jgraph.spaces.ArcArchiInitialSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedProjectionSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateProjectionSpace;
import org.artec.archanet.jgraph.spaces.InitialSpaceAbs;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.archi.graph.EdgeType;
import org.artec.graph.abs.IGraph;
import org.artec.naming.impl.ArcNamespacedID;
import org.eclipse.emf.ecore.EObject;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IFolder;

/**
 * Exemple d'utilisation de ArcJGraph pour construire un graphe JGraphT à partir
 * d'un modèle Archimate, avec des assertions pour vérifier les cardinalités et
 * les hypothèses sur chaque espace, dans l'ordre de construction.
 */
public class ArcJGraphExample {

	public static void main(String[] args) {
		// 1. Création d'un modèle Archimate avec IArchimateFactory
		IArchimateModel model = createStaticArchimateModel();

		// 2. Préparation des espaces et contraintes
		// Espace initial : le dossier Business
		IFolder rootFolder = model.getFolder(FolderType.BUSINESS);
		ArcArchiInitialSpace initialSpace = new ArcArchiInitialSpace(Set.of(rootFolder));

		// Contraintes pour l'espace initial étendu : toutes les relations Archimate

		Set<IArchiRelationConstraint> initialRelationTypes = ArchimateRelationClassType
				.buildSetOfRelationConstraint(Set.of(IArchimateRelationship.class));

		ITransitivityLimit extensionLimitConstraint = new TransitivityLimitConstraint(3);

		ArcJGraph extendedInitialGraph = new ArcJGraph(new ArcNamespacedID("sample", ""));
		ArcArchimateExtendedSpace extendedInitialSpace = new ArcArchimateExtendedSpace(initialSpace,
				initialRelationTypes, extensionLimitConstraint, null, extendedInitialGraph);

		Set<RelationConstraintType> filtered_projectionConstraintTypes = EnumSet
				.of(RelationConstraintType.DIRECTLY_INCLUDED, RelationConstraintType.TRANSITIVELY_INCLUDED);

		Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> projectionConstraintTypes = RelationConstraintType
				.buildSetOfRelationConstraintOf(filtered_projectionConstraintTypes);
		ITransitivityLimit projectionLimitConstraint = new TransitivityLimitConstraint(0);

		// Récupérer les éléments de manière sûre (en vérifiant les types)
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		List<IArchimateModelObject> businessElements = new ArrayList<>();
		for (EObject eObject : businessFolder.getElements()) {
			if (eObject instanceof IArchimateModelObject) {
				businessElements.add((IArchimateModelObject) eObject);
			}
		}

		// Créer le ProjectionSpace avec des IArchimateModelObject
		ArcArchimateProjectionSpace projectionSpace = new ArcArchimateProjectionSpace(
				new ArcArchiInitialSpace(new HashSet<>(businessElements)), // Tous les éléments du dossier Business
				projectionConstraintTypes, projectionLimitConstraint);

		// 3. Construction du graphe
		ResultiveProjection result = ArchiGraphBuilder.buildGraph("Projection_Vues_Utilisateur", // Namespace
				"graph_001", // ID
				initialSpace, extendedInitialSpace, projectionSpace);

		// 4. Vérifications par assertions (dans l'ordre de construction)
		verifyModel(model);
		verifyInitialSpace(initialSpace, model);
		verifyExtendedInitialSpace(result.getExtendedInitialSpace(), initialSpace, model);
		verifyProjectionSpace(projectionSpace, model);
		verifyExtendedProjectionSpace(result.getExtendedProjectionSpace(), projectionSpace, model);
		verifyResultiveProjection(result, model);
	}

	/**
	 * Crée un modèle Archimate statique avec des éléments et relations pour
	 * l'exemple.
	 */
	private static IArchimateModel createStaticArchimateModel() {
		IArchimateModel model = IArchimateFactory.eINSTANCE.createArchimateModel();
		model.setName("Mon Modèle Archimate");
		model.setDefaults(); // Initialise les dossiers par défaut (Business, Application, Technology, etc.)

		// --- Création des éléments Business ---
		IFolder rootFolder = model.getFolder(FolderType.BUSINESS);

		// Acteur Métier 1
		IArchimateElement businessActor1 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor1.setName("Acteur_Métier_1");
		rootFolder.getElements().add(businessActor1);

		// Acteur Métier 2
		IArchimateElement businessActor2 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor2.setName("Acteur_Métier_2");
		rootFolder.getElements().add(businessActor2);

		// Sous-dossier
		IFolder subFolder = IArchimateFactory.eINSTANCE.createFolder();
		subFolder.setName("Sous-Dossier");
		rootFolder.getElements().add(subFolder);

		// Acteur Métier 3 (dans le sous-dossier)
		IArchimateElement businessActor3 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor3.setName("Acteur_Métier_3");
		subFolder.getElements().add(businessActor3);

		// Rôle Métier 1
		IArchimateElement businessRole = IArchimateFactory.eINSTANCE.createBusinessRole();
		businessRole.setName("Rôle_Métier_1");
		rootFolder.getElements().add(businessRole);

		// --- Ajout des relations ---
		IArchimateRelationship assignmentRelationship = IArchimateFactory.eINSTANCE.createAssignmentRelationship();
		assignmentRelationship.connect(businessActor1, businessActor2);

		IArchimateRelationship servingRelationship = IArchimateFactory.eINSTANCE.createServingRelationship();
		servingRelationship.connect(businessActor2, businessActor3);

		IArchimateRelationship associationRelationship = IArchimateFactory.eINSTANCE.createAssociationRelationship();
		associationRelationship.connect(businessActor1, businessRole);

		return model;
	}

	/**
	 * Vérifie les hypothèses sur le modèle.
	 */
	private static void verifyModel(IArchimateModel model) {
		System.out.println("=== Vérification du Modèle ===");

		// Vérifier que le modèle contient 1 dossier Business
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		assert businessFolder != null : "Le modèle doit contenir un dossier Business";

		// Vérifier que le dossier Business contient 4 éléments (2 acteurs, 1
		// sous-dossier, 1 rôle)
		assert businessFolder.getElements().size() == 4
				: "Le dossier Business doit contenir 4 éléments (2 acteurs, 1 sous-dossier, 1 rôle)";

		// Vérifier que le sous-dossier contient 1 acteur
		IFolder subFolder = (IFolder) businessFolder.getElements().get(2);
		assert subFolder.getElements().size() == 1 : "Le sous-dossier doit contenir 1 acteur";

		// Vérifier que le modèle contient 3 relations (Assignment, Serving,
		// Association)
		// Compter manuellement les relations dans le modèle
		int relationCount = 0;
		businessFolder = model.getFolder(FolderType.BUSINESS);
		for (EObject eObject : businessFolder.getElements()) {
			if (eObject instanceof IArchimateElement) {
				IArchimateElement element = (IArchimateElement) eObject;
				relationCount += element.getSourceRelationships().size();
				relationCount += element.getTargetRelationships().size();
			}
		}
		assert relationCount == 6 : // Chaque relation est comptée 2 fois (source + cible)
				"Le modèle doit contenir 3 relations (Assignment, Serving, Association), mais on en compte "
						+ relationCount / 2;

		System.out.println("✅ Modèle validé : 1 dossier Business, 4 éléments, 3 relations.");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial.
	 */
	private static void verifyInitialSpace(InitialSpaceAbs initialSpace, IArchimateModel model) {
		System.out.println("\n=== Vérification de l'Espace Initial ===");

		// Vérifier que l'espace initial contient uniquement le dossier Business
		assert initialSpace.getInitialElements().size() == 1
				: "L'espace initial doit contenir 1 élément (le dossier Business)";
		assert initialSpace.getInitialElements().iterator().next() == model.getFolder(FolderType.BUSINESS)
				: "L'espace initial doit contenir le dossier Business";

		System.out.println("✅ Espace initial validé : 1 dossier (Business).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial étendu.
	 */
	private static void verifyExtendedInitialSpace(ArcArchimateExtendedSpace extendedInitialSpace,
			InitialSpaceAbs initialSpace, IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace Initial Étendu ===");

		// Vérifier que l'espace initial étendu contient :
		// - Le dossier Business
		// - Le sous-dossier
		// - Les 3 acteurs (Acteur_Métier_1, Acteur_Métier_2, Acteur_Métier_3)
		// - Le rôle (Rôle_Métier_1)
		// - Les 3 relations (Assignment, Serving, Association)
		Set<IArchimateModelObject> elements = extendedInitialSpace.getInitialElements();
		assert elements.size() == 8
				: "L'espace initial étendu doit contenir 8 éléments (1 dossier, 1 sous-dossier, 3 acteurs, 1 rôle, 3 relations)";

		// Vérifier que le dossier Business est présent
		assert elements.contains(model.getFolder(FolderType.BUSINESS))
				: "Le dossier Business doit être dans l'espace initial étendu";

		// Vérifier que le sous-dossier est présent
		IFolder subFolder = (IFolder) model.getFolder(FolderType.BUSINESS).getElements().get(2);
		assert elements.contains(subFolder) : "Le sous-dossier doit être dans l'espace initial étendu";

		// Vérifier que les 3 acteurs sont présents
		long actorCount = elements.stream().filter(e -> e instanceof IArchimateElement
				&& ((IArchimateElement) e).getClass().getSimpleName().equals("BusinessActor")).count();
		assert actorCount == 3 : "L'espace initial étendu doit contenir 3 acteurs";

		// Vérifier que le rôle est présent
		long roleCount = elements.stream().filter(e -> e instanceof IArchimateElement
				&& ((IArchimateElement) e).getClass().getSimpleName().equals("BusinessRole")).count();
		assert roleCount == 1 : "L'espace initial étendu doit contenir 1 rôle";

		// Vérifier que les 3 relations sont présentes
		long relationCount = elements.stream().filter(e -> e instanceof IArchimateRelationship).count();
		assert relationCount == 3 : "L'espace initial étendu doit contenir 3 relations";

		System.out.println(
				"✅ Espace initial étendu validé : 8 éléments (1 dossier, 1 sous-dossier, 3 acteurs, 1 rôle, 3 relations).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection.
	 */
	private static void verifyProjectionSpace(ArcArchimateProjectionSpace projectionSpace, IArchimateModel model) {
		System.out.println("\n=== Vérification de l'Espace de Projection ===");

		// Vérifier que l'espace de projection contient :
		// - Le dossier Business
		// - Acteur_Métier_1
		// - Acteur_Métier_2
		// - Rôle_Métier_1
		Set<IArchimateModelObject> elements = projectionSpace.getInitialElements();
		assert elements.size() == 4 : "L'espace de projection doit contenir 4 éléments (1 dossier, 2 acteurs, 1 rôle)";

		// Vérifier que le dossier Business est présent
		assert elements.contains(model.getFolder(FolderType.BUSINESS))
				: "Le dossier Business doit être dans l'espace de projection";

		// Vérifier que Acteur_Métier_1 et Acteur_Métier_2 sont présents
		long actorCount = elements.stream().filter(e -> e instanceof IArchimateElement
				&& ((IArchimateElement) e).getClass().getSimpleName().equals("BusinessActor")).count();
		assert actorCount == 2 : "L'espace de projection doit contenir 2 acteurs (Acteur_Métier_1, Acteur_Métier_2)";

		// Vérifier que Rôle_Métier_1 est présent
		long roleCount = elements.stream().filter(e -> e instanceof IArchimateElement
				&& ((IArchimateElement) e).getClass().getSimpleName().equals("BusinessRole")).count();
		assert roleCount == 1 : "L'espace de projection doit contenir 1 rôle (Rôle_Métier_1)";

		System.out.println("✅ Espace de projection validé : 4 éléments (1 dossier, 2 acteurs, 1 rôle).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection étendu.
	 */
	private static void verifyExtendedProjectionSpace(ArcArchimateExtendedProjectionSpace extendedProjectionSpace,
			ArcArchimateProjectionSpace projectionSpace, IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace de Projection Étendu ===");

		// Vérifier que l'espace de projection étendu contient :
		// - Tous les éléments de l'espace de projection (4)
		// - Acteur_Métier_3 (car il est dans le sous-dossier, qui est dans le dossier
		// Business)
		Set<IArchimateModelObject> elements = extendedProjectionSpace.getInitialElements();
		assert elements.size() == 5
				: "L'espace de projection étendu doit contenir 5 éléments (4 de l'espace de projection + Acteur_Métier_3)";

		// Vérifier que tous les éléments de l'espace de projection sont présents
		assert elements.containsAll(projectionSpace.getInitialElements())
				: "L'espace de projection étendu doit contenir tous les éléments de l'espace de projection";

		// Vérifier que Acteur_Métier_3 est présent
		IFolder subFolder = (IFolder) model.getFolder(FolderType.BUSINESS).getElements().get(2);
		IArchimateElement businessActor3 = (IArchimateElement) subFolder.getElements().get(0);
		assert elements.contains(businessActor3) : "Acteur_Métier_3 doit être dans l'espace de projection étendu";

		System.out.println(
				"✅ Espace de projection étendu validé : 5 éléments (4 de l'espace de projection + Acteur_Métier_3).");
	}

	/**
	 * Vérifie les hypothèses sur le résultat final (ResultiveProjection).
	 */
	private static void verifyResultiveProjection(ResultiveProjection result, IArchimateModel model) {
		System.out.println("\n=== Vérification du Résultat Final (ResultiveProjection) ===");

		IGraph<ArchimateVertex, ArchimateEdge> graph = result.getGraph();

		// Vérifier le nombre de sommets dans le graphe
		// Attendu : 6 sommets (1 dossier Business, 1 sous-dossier, 3 acteurs, 1 rôle)
		assert graph.vertexSet().size() == 6
				: "Le graphe doit contenir 6 sommets (1 dossier Business, 1 sous-dossier, 3 acteurs, 1 rôle)";

		// Vérifier le nombre d'arêtes dans le graphe
		// Attendu : 7 arêtes (3 relations Archimate + 4 arêtes CONTAINER_FOLDING)
		assert graph.edgeSet().size() == 7
				: "Le graphe doit contenir 7 arêtes (3 relations Archimate + 4 arêtes CONTAINER_FOLDING)";

		// Vérifier que les sommets attendus sont présents
		Set<String> expectedVertices = Set.of("Dossier_Business", "Sous-Dossier", "Acteur_Métier_1", "Acteur_Métier_2",
				"Acteur_Métier_3", "Rôle_Métier_1");

		Set<String> actualVertices = graph.vertexSet().stream().map(v -> {
			IArchimateModelObject element = v.getElement();
			if (element instanceof IFolder) {
				return ((IFolder) element).getName();
			} else if (element instanceof IArchimateElement) {
				return ((IArchimateElement) element).getName();
			} else {
				return element.getClass().getSimpleName();
			}
		}).collect(Collectors.toSet());

		assert actualVertices.equals(expectedVertices)
				: "Les sommets du graphe ne correspondent pas aux sommets attendus. Attendu : " + expectedVertices
						+ ", Actuel : " + actualVertices;

		// Vérifier que les arêtes attendues sont présentes
		// 3 relations Archimate : Assignment, Serving, Association
		// 4 arêtes CONTAINER_FOLDING : Dossier_Business -> Acteur_Métier_1,
		// Acteur_Métier_2, Rôle_Métier_1, Sous-Dossier
		long archimateRelationEdges = graph.edgeSet().stream()
				.filter(e -> e.getEdgeType().getLabel().endsWith("Relationship")).count();
		assert archimateRelationEdges == 3 : "Le graphe doit contenir 3 arêtes de relations Archimate";

		long containerFoldingEdges = graph.edgeSet().stream().filter(e -> e.getEdgeType() == EdgeType.CONTAINER_FOLDING)
				.count();
		assert containerFoldingEdges == 4 : "Le graphe doit contenir 4 arêtes CONTAINER_FOLDING";

		System.out.println(
				"✅ Résultat final validé : 6 sommets, 7 arêtes (3 relations Archimate + 4 arêtes CONTAINER_FOLDING).");
		System.out.println("\n=== Toutes les assertions ont réussi ===");
	}
}