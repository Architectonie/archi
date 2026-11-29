package org.artec.archanet.jgraph.samples;

import java.util.Set;
import java.util.stream.Collectors;


import org.artec.archanet.jgraph.ArcJGraphUtils;
import org.artec.archanet.jgraph.ArchiGraphBuilder;

import org.artec.archanet.jgraph.results.ResultiveProjection;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedProjectionSpace;
import org.artec.archanet.jgraph.spaces.ArcArchimateExtendedSpace;
import org.artec.archi.graph.ArchimateEdge;
import org.artec.archi.graph.ArchimateVertex;
import org.artec.archi.graph.EdgeType;
import org.artec.graph.abs.IGraph;
import org.eclipse.emf.ecore.EObject;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IFolder;

/**
 * Exemple Limite 1 : Construction du graphe total depuis un modèle Archimate.
 * Vérifie les hypothèses sur chaque espace de manière progressive.
 */
public class TotalGraphExample {

	public static void main(String[] args) {
		// 1. Création d'un modèle Archimate statique
		IArchimateModel model = createStaticArchimateModel();

		// 2. Vérification du modèle
		verifyModel(model);

		// 3. Construction du graphe total

		ResultiveProjection result = ArchiGraphBuilder.buildGraph("Graphe_Total", // Namespace
				"total_graph_001", // ID
				model);

		// 4. Vérification de l'espace initial
		verifyInitialSpace(result.getInitialSpace(), model);

		// 5. Vérification de l'espace initial étendu
		verifyExtendedInitialSpace(result.getExtendedInitialSpace(), model);

		// 6. Vérification de l'espace de projection
		verifyProjectionSpace(result.getProjectionSpace(), model);

		// 7. Vérification de l'espace de projection étendu
		verifyExtendedProjectionSpace(result.getExtendedProjectionSpace(), model);

		// 8. Vérification du résultat final
		verifyResultiveProjection(result, model);

		// 9. Affichage du résultat
		System.out.println("\n=== Exemple Limite 1 : Graphe Total ===");
		ArcJGraphUtils.printProjectionSummary(result);

		// 10. Résumé des synthèses
		printSynthesisSummary(result, model);
	}

	/**
	 * Crée un modèle Archimate statique avec des éléments et relations pour
	 * l'exemple.
	 */
	private static IArchimateModel createStaticArchimateModel() {
		IArchimateModel model = IArchimateFactory.eINSTANCE.createArchimateModel();
		model.setName("Modèle_Statique_Total");
		model.setDefaults(); // Initialise les dossiers par défaut

		// --- Création des dossiers ---
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		IFolder applicationFolder = model.getFolder(FolderType.APPLICATION);

		// --- Création des éléments Business ---
		IArchimateElement businessActor = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor.setName("Acteur_Métier_1");
		businessFolder.getElements().add(businessActor);

		IArchimateElement businessRole = IArchimateFactory.eINSTANCE.createBusinessRole();
		businessRole.setName("Rôle_Métier_1");
		businessFolder.getElements().add(businessRole);

		IArchimateElement businessService = IArchimateFactory.eINSTANCE.createBusinessService();
		businessService.setName("Service_Métier_1");
		businessFolder.getElements().add(businessService);

		// --- Création des éléments Application ---
		IArchimateElement applicationComponent = IArchimateFactory.eINSTANCE.createApplicationComponent();
		applicationComponent.setName("Composant_Application_1");
		applicationFolder.getElements().add(applicationComponent);

		IArchimateElement applicationFunction = IArchimateFactory.eINSTANCE.createApplicationFunction();
		applicationFunction.setName("Fonction_Application_1");
		applicationFolder.getElements().add(applicationFunction);

		// --- Création des relations ---
		IArchimateRelationship assignment1 = IArchimateFactory.eINSTANCE.createAssignmentRelationship();
		assignment1.connect(businessActor, businessRole);

		IArchimateRelationship serving1 = IArchimateFactory.eINSTANCE.createServingRelationship();
		serving1.connect(businessService, applicationComponent);

		IArchimateRelationship flow1 = IArchimateFactory.eINSTANCE.createFlowRelationship();
		flow1.connect(applicationFunction, businessService);

		IArchimateRelationship association1 = IArchimateFactory.eINSTANCE.createAssociationRelationship();
		association1.connect(businessActor, businessService);

		return model;
	}

	/**
	 * Vérifie les hypothèses sur le modèle.
	 */
	private static void verifyModel(IArchimateModel model) {
		System.out.println("=== Vérification du Modèle ===");

		// Vérifier que le modèle contient 2 dossiers (Business et Application)
		assert model.getFolders().size() >= 2 : "Le modèle doit contenir au moins 2 dossiers (Business et Application)";

		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		IFolder applicationFolder = model.getFolder(FolderType.APPLICATION);
		assert businessFolder != null : "Le modèle doit contenir un dossier Business";
		assert applicationFolder != null : "Le modèle doit contenir un dossier Application";

		// Vérifier que le dossier Business contient 3 éléments (1 acteur, 1 rôle, 1
		// service)
		assert businessFolder.getElements().size() == 3
				: "Le dossier Business doit contenir 3 éléments (1 acteur, 1 rôle, 1 service)";

		// Vérifier que le dossier Application contient 2 éléments (1 composant, 1
		// fonction)
		assert applicationFolder.getElements().size() == 2
				: "Le dossier Application doit contenir 2 éléments (1 composant, 1 fonction)";

		// Compter manuellement les relations dans le modèle
		int relationCount = 0;
		for (IFolder folder : model.getFolders()) {
			for (EObject eObject : folder.getElements()) {
				if (eObject instanceof IArchimateElement) {
					IArchimateElement element = (IArchimateElement) eObject;
					relationCount += element.getSourceRelationships().size();
				}
			}
		}
		assert relationCount == 4 : // 4 relations (Assignment, Serving, Flow, Association)
				"Le modèle doit contenir 4 relations, mais on en compte " + relationCount;

		System.out.println("✅ Modèle validé : 2 dossiers, 5 éléments (3 Business, 2 Application), 4 relations.");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial.
	 */
	private static void verifyInitialSpace(org.artec.archanet.jgraph.spaces.InitialSpaceAbs initialSpace,
			IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace Initial ===");

		// Vérifier que l'espace initial contient uniquement le modèle
		assert initialSpace.getInitialElements().size() == 1 : "L'espace initial doit contenir 1 élément (le modèle)";
		assert initialSpace.getInitialElements().iterator().next() == model
				: "L'espace initial doit contenir le modèle";

		System.out.println("✅ Espace initial validé : 1 élément (le modèle).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial étendu.
	 */
	private static void verifyExtendedInitialSpace(ArcArchimateExtendedSpace extendedInitialSpace,
			IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace Initial Étendu ===");

		// Vérifier que l'espace initial étendu contient :
		// - Le modèle
		// - 2 dossiers (Business, Application)
		// - 5 éléments (3 dans Business, 2 dans Application)
		// - 4 relations (Assignment, Serving, Flow, Association)
		Set<IArchimateModelObject> elements = extendedInitialSpace.getInitialElements();
		assert elements.size() == 12 : // 1 modèle + 2 dossiers + 5 éléments + 4 relations
				"L'espace initial étendu doit contenir 12 éléments (1 modèle, 2 dossiers, 5 éléments, 4 relations)";

		// Vérifier que le modèle est présent
		assert elements.contains(model) : "Le modèle doit être dans l'espace initial étendu";

		// Vérifier que les dossiers sont présents
		assert elements.contains(model.getFolder(FolderType.BUSINESS))
				: "Le dossier Business doit être dans l'espace initial étendu";
		assert elements.contains(model.getFolder(FolderType.APPLICATION))
				: "Le dossier Application doit être dans l'espace initial étendu";

		// Vérifier que les éléments Business sont présents
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		assert elements.containsAll(businessFolder.getElements())
				: "Tous les éléments du dossier Business doivent être dans l'espace initial étendu";

		// Vérifier que les éléments Application sont présents
		IFolder applicationFolder = model.getFolder(FolderType.APPLICATION);
		assert elements.containsAll(applicationFolder.getElements())
				: "Tous les éléments du dossier Application doivent être dans l'espace initial étendu";

		// Vérifier que les relations sont présentes
		long relationCount = elements.stream().filter(e -> e instanceof IArchimateRelationship).count();
		assert relationCount == 4 : "L'espace initial étendu doit contenir 4 relations";

		System.out.println(
				"✅ Espace initial étendu validé : 12 éléments (1 modèle, 2 dossiers, 5 éléments, 4 relations).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection.
	 */
	private static void verifyProjectionSpace(
			org.artec.archanet.jgraph.spaces.ArcArchimateProjectionSpace projectionSpace, IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace de Projection ===");

		// Vérifier que l'espace de projection contient uniquement le modèle
		assert projectionSpace.getInitialElements().size() == 1
				: "L'espace de projection doit contenir 1 élément (le modèle)";
		assert projectionSpace.getInitialElements().iterator().next() == model
				: "L'espace de projection doit contenir le modèle";

		System.out.println("✅ Espace de projection validé : 1 élément (le modèle).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection étendu.
	 */
	private static void verifyExtendedProjectionSpace(ArcArchimateExtendedProjectionSpace extendedProjectionSpace,
			IArchimateModel model) {

		System.out.println("\n=== Vérification de l'Espace de Projection Étendu ===");

		// Vérifier que l'espace de projection étendu contient tous les éléments de
		// l'espace initial étendu
		Set<IArchimateModelObject> elements = extendedProjectionSpace.getInitialElements();
		assert elements.size() == 12 : // 1 modèle + 2 dossiers + 5 éléments + 4 relations
				"L'espace de projection étendu doit contenir 12 éléments (1 modèle, 2 dossiers, 5 éléments, 4 relations)";

		System.out.println(
				"✅ Espace de projection étendu validé : 12 éléments (1 modèle, 2 dossiers, 5 éléments, 4 relations).");
	}

	/**
	 * Vérifie les résultats finaux de la projection avec des assertions.
	 */
	private static void verifyResultiveProjection(ResultiveProjection result, IArchimateModel model) {

		IGraph<ArchimateVertex, ArchimateEdge> graph = result.getGraph();

		System.out.println("\n=== Vérification du Résultat Final (Graphe) ===");

		// Vérifier le nombre de sommets dans le graphe
		// Attendu : 7 sommets (2 dossiers + 5 éléments)
		// Note : Le modèle n'est pas un sommet, seuls ses éléments le sont.
		assert graph.vertexSet().size() == 7 : "Le graphe doit contenir 7 sommets (2 dossiers + 5 éléments)";

		// Vérifier le nombre d'arêtes dans le graphe
		// Attendu : 8 arêtes (4 relations Archimate + 4 arêtes CONTAINER_FOLDING)
		assert graph.edgeSet().size() == 8
				: "Le graphe doit contenir 8 arêtes (4 relations Archimate + 4 arêtes CONTAINER_FOLDING)";

		// Vérifier que les sommets attendus sont présents
		Set<String> expectedVertices = Set.of("Dossier_Business", "Dossier_Application", "Acteur_Métier_1",
				"Rôle_Métier_1", "Service_Métier_1", "Composant_Application_1", "Fonction_Application_1");

		Set<String> actualVertices = graph.vertexSet().stream().map(v -> {
			IArchimateModelObject element = v.getElement();
			if (element instanceof IFolder) {
				return "Dossier_" + ((IFolder) element).getName();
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
		// 4 relations Archimate : Assignment, Serving, Flow, Association
		long archimateRelationEdges = graph.edgeSet().stream()
				.filter(e -> e.getEdgeType().name().endsWith("RELATIONSHIP")).count();
		assert archimateRelationEdges == 4 : "Le graphe doit contenir 4 arêtes de relations Archimate";

		// 4 arêtes CONTAINER_FOLDING : 2 pour le dossier Business (Acteur_Métier_1,
		// Rôle_Métier_1, Service_Métier_1)
		// et 2 pour le dossier Application (Composant_Application_1,
		// Fonction_Application_1)
		long containerFoldingEdges = graph.edgeSet().stream().filter(e -> e.getEdgeType() == EdgeType.CONTAINER_FOLDING)
				.count();
		assert containerFoldingEdges == 5 : // 3 pour Business + 2 pour Application
				"Le graphe doit contenir 5 arêtes CONTAINER_FOLDING";

		System.out.println(
				"✅ Résultat final validé : 7 sommets, 8 arêtes (4 relations Archimate + 5 arêtes CONTAINER_FOLDING).");
	}

	/**
	 * Affiche un résumé de synthèse des espaces et du graphe.
	 */
	private static void printSynthesisSummary(ResultiveProjection result, IArchimateModel model) {
		System.out.println("\n---------------------------------------------------");
		System.out.println("=== Synthèse des Espaces et du Graphe ===");
		System.out.println("---------------------------------------------------");

		// 1. Modèle
		System.out.println("\n--- Modèle ---");
		System.out.println("Nombre de dossiers : " + model.getFolders().size());
		System.out.println(
				"Éléments dans le dossier Business : " + model.getFolder(FolderType.BUSINESS).getElements().size());
		System.out.println("Éléments dans le dossier Application : "
				+ model.getFolder(FolderType.APPLICATION).getElements().size());

		// Compter les relations dans le modèle
		int relationCount = 0;
		for (IFolder folder : model.getFolders()) {
			for (EObject eObject : folder.getElements()) {
				if (eObject instanceof IArchimateElement) {
					IArchimateElement element = (IArchimateElement) eObject;
					relationCount += element.getSourceRelationships().size();
				}
			}
		}
		System.out.println("Nombre de relations : " + relationCount);

		// 2. Espace Initial
		System.out.println("\n--- Espace Initial ---");
		System.out.println("Nombre d'éléments : " + result.getInitialSpace().getInitialElements().size());
		System.out.println("Éléments : " + result.getInitialSpace().getInitialElements().stream()
				.map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", ")));

		// 3. Espace Initial Étendu
		System.out.println("\n--- Espace Initial Étendu ---");
		System.out.println("Nombre d'éléments : " + result.getExtendedInitialSpace().getInitialElements().size());
		System.out.println("Types d'éléments : " + result.getExtendedInitialSpace().getInitialElements().stream()
				.map(e -> e.getClass().getSimpleName()).collect(Collectors.groupingBy(e -> e, Collectors.counting())));

		// 4. Espace de Projection
		System.out.println("\n--- Espace de Projection ---");
		System.out.println("Nombre d'éléments : " + result.getProjectionSpace().getInitialElements().size());
		System.out.println("Éléments : " + result.getProjectionSpace().getInitialElements().stream()
				.map(e -> e.getClass().getSimpleName()).collect(Collectors.joining(", ")));

		// 5. Espace de Projection Étendu
		System.out.println("\n--- Espace de Projection Étendu ---");
		System.out.println("Nombre d'éléments : " + result.getExtendedProjectionSpace().getInitialElements().size());

		// 6. Graphe Final
		System.out.println("\n--- Graphe Final ---");
		IGraph<ArchimateVertex, ArchimateEdge> graph = result.getGraph();
		System.out.println("Nombre de sommets : " + graph.vertexSet().size());
		System.out.println("Nombre d'arêtes : " + graph.edgeSet().size());

		System.out.println("\nSommets :");
		graph.vertexSet().forEach(v -> {
			IArchimateModelObject element = v.getElement();
			String name = (element instanceof IFolder) ? "Dossier_" + ((IFolder) element).getName()
					: (element instanceof IArchimateElement) ? ((IArchimateElement) element).getName()
							: element.getClass().getSimpleName();
			System.out.println("  - " + name + " (ID: " + v.getId() + ")");
		});

		System.out.println("\nArêtes :");
		graph.edgeSet().forEach(e -> {
			System.out.println("  - " + e.getEdgeType().getLabel() + " (ID: " + e.getId() + ")");
		});

		System.out.println("---------------------------------------------------");
	}
}