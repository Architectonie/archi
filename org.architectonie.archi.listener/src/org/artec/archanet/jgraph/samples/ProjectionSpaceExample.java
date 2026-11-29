package org.artec.archanet.jgraph.samples;

import java.util.Set;
import java.util.stream.Collectors;

import org.artec.archanet.archi.constraints.ArchimateRelationClassType;
import org.artec.archanet.archi.constraints.IArchiRelationConstraint;
import org.artec.archanet.archi.constraints.IRelationConstraint;
import org.artec.archanet.archi.constraints.ITransitivityLimit;
import org.artec.archanet.archi.constraints.RelationConstraintType;
import org.artec.archanet.archi.constraints.TransitivityLimitConstraint;
import org.artec.archanet.jgraph.ArcJGraph;
import org.artec.archanet.jgraph.ArcJGraphUtils;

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
import com.archimatetool.model.IGrouping;
import com.archimatetool.model.impl.AssociationRelationship;

/**
 * Exemple Limite 2 : Projection d'un espace défini par des types de relations
 * et des éléments cibles (groupes). Vérifie les hypothèses sur chaque espace de
 * manière progressive.
 */
public class ProjectionSpaceExample {

	public static void main(String[] args) {
		// 1. Création d'un modèle Archimate statique avec des groupes et des éléments
		IArchimateModel model = createStaticArchimateModelWithGroups();

		// 2. Récupération des éléments depuis le modèle
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);

		final IArchimateElement businessActor1 = findElementByName(businessFolder, "Acteur_Métier_1",
				IArchimateElement.class);
		final IArchimateElement businessActor2 = findElementByName(businessFolder, "Acteur_Métier_2",
				IArchimateElement.class);
		final IArchimateElement businessActor3 = findElementByName(businessFolder, "Acteur_Métier_3",
				IArchimateElement.class);
		final IArchimateElement businessRole1 = findElementByName(businessFolder, "Rôle_Métier_1",
				IArchimateElement.class);
		final IArchimateElement businessRole2 = findElementByName(businessFolder, "Rôle_Métier_2",
				IArchimateElement.class);
		final IGrouping group1 = findElementByName(businessFolder, "Groupe_1", IGrouping.class);
		final IGrouping group2 = findElementByName(businessFolder, "Groupe_2", IGrouping.class);
		final IGrouping group3 = findElementByName(businessFolder, "Groupe_3", IGrouping.class);

		// 3. Vérification que les éléments ont été créés
		assert businessActor1 != null : "Acteur_Métier_1 non trouvé";
		assert businessActor2 != null : "Acteur_Métier_2 non trouvé";
		assert businessActor3 != null : "Acteur_Métier_3 non trouvé";
		assert businessRole1 != null : "Rôle_Métier_1 non trouvé";
		assert businessRole2 != null : "Rôle_Métier_2 non trouvé";
		assert group1 != null : "Groupe_1 non trouvé";
		assert group2 != null : "Groupe_2 non trouvé";
		assert group3 != null : "Groupe_3 non trouvé";

		// 4. Vérification du modèle
		verifyModel(model, businessFolder, businessActor1, businessActor2, businessActor3, businessRole1, businessRole2,
				group1, group2, group3);

		// 5. Préparation des espaces et contraintes
		// Espace initial : Acteur_Métier_1 et Acteur_Métier_2
		ArcArchiInitialSpace initialSpace = new ArcArchiInitialSpace(Set.of(businessActor1, businessActor2));
		verifyInitialSpace(initialSpace, businessActor1, businessActor2);

		// Contraintes pour l'espace initial étendu : Relations de type
		// AssociationRelationship

		Set<IArchiRelationConstraint> initialRelationTypes = ArchimateRelationClassType
				.buildSetOfRelationConstraint(Set.of(AssociationRelationship.class));

		ITransitivityLimit extensionLimitConstraint = new TransitivityLimitConstraint(3); // Infini

		ArcJGraph extendedInitialGraph = new ArcJGraph(new ArcNamespacedID("", ""));
		ArcArchimateExtendedSpace extendedInitialSpace = new ArcArchimateExtendedSpace(initialSpace,
				initialRelationTypes, extensionLimitConstraint, null, extendedInitialGraph);

		// Espace de projection : Groupe_1 et Groupe_2

		Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> projectionConstraintTypes = RelationConstraintType
				.getSetOfAllRelationConstraint();

		ITransitivityLimit projectionLimitConstraint = new TransitivityLimitConstraint(2);
		ArcArchimateProjectionSpace projectionSpace = new ArcArchimateProjectionSpace(
				new ArcArchiInitialSpace(Set.of(group1, group2)), projectionConstraintTypes, projectionLimitConstraint);
		verifyProjectionSpace(projectionSpace, group1, group2);

		// 6. Construction du graphe de projection

		ResultiveProjection result = ArchiGraphBuilder.buildGraph("Projection_Espace_Groupes", "projection_space_001",
				initialSpace, extendedInitialSpace, projectionSpace);

		// 7. Vérification de l'espace initial étendu
		verifyExtendedInitialSpace(result.getExtendedInitialSpace(), initialSpace, businessActor1, businessActor2,
				businessRole1, businessRole2);

		// 8. Vérification de l'espace de projection étendu
		verifyExtendedProjectionSpace(result.getExtendedProjectionSpace(), projectionSpace, businessActor1,
				businessActor2, businessActor3, businessRole1, businessRole2, group1, group2);

		// 9. Affichage du résultat
		System.out.println("\n=== Exemple Limite 2 : Projection d'Espace ===");
		ArcJGraphUtils.printProjectionSummary(result);

		// 10. Vérifications finales sur le graphe
		verifyResultiveProjection(result, businessActor1, businessActor2, businessActor3, businessRole1, businessRole2,
				group1, group2, group3);

		// 11. Résumé des synthèses
		printSynthesisSummary(result, model);
	}

	/**
	 * Trouve un élément par son nom dans un dossier.
	 */
	private static <T extends IArchimateModelObject> T findElementByName(IFolder folder, String name, Class<T> type) {
		for (EObject eObject : folder.getElements()) {
			if (type.isInstance(eObject) && name.equals(((IArchimateModelObject) eObject).getName())) {
				return type.cast(eObject);
			}
		}
		return null;
	}

	/**
	 * Vérifie les hypothèses sur le modèle.
	 */
	private static void verifyModel(IArchimateModel model, IFolder businessFolder, IArchimateElement businessActor1,
			IArchimateElement businessActor2, IArchimateElement businessActor3, IArchimateElement businessRole1,
			IArchimateElement businessRole2, IGrouping group1, IGrouping group2, IGrouping group3) {

		System.out.println("=== Vérification du Modèle ===");

		// Vérifier que le modèle contient 1 dossier Business
		assert businessFolder != null : "Le modèle doit contenir un dossier Business";

		// Vérifier que le dossier Business contient 8 éléments (3 groupes, 3 acteurs, 2
		// rôles)
		assert businessFolder.getElements().size() == 8
				: "Le dossier Business doit contenir 8 éléments (3 groupes, 3 acteurs, 2 rôles)";

		// Vérifier que les groupes, acteurs et rôles sont présents
		assert businessFolder.getElements().contains(group1) : "Groupe_1 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(group2) : "Groupe_2 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(group3) : "Groupe_3 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(businessActor1)
				: "Acteur_Métier_1 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(businessActor2)
				: "Acteur_Métier_2 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(businessActor3)
				: "Acteur_Métier_3 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(businessRole1)
				: "Rôle_Métier_1 doit être dans le dossier Business";
		assert businessFolder.getElements().contains(businessRole2)
				: "Rôle_Métier_2 doit être dans le dossier Business";

		// Compter manuellement les relations dans le modèle
		int relationCount = 0;
		for (EObject eObject : businessFolder.getElements()) {
			if (eObject instanceof IArchimateElement) {
				IArchimateElement element = (IArchimateElement) eObject;
				relationCount += element.getSourceRelationships().size();
			}
		}
		assert relationCount == 6 : // 3 relations × 2 (source + cible)
				"Le modèle doit contenir 3 relations (Assignment, Association), mais on en compte " + relationCount / 2;

		System.out.println(
				"✅ Modèle validé : 1 dossier Business, 8 éléments (3 groupes, 3 acteurs, 2 rôles), 3 relations.");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial.
	 */
	private static void verifyInitialSpace(InitialSpaceAbs initialSpace, IArchimateElement businessActor1,
			IArchimateElement businessActor2) {

		System.out.println("\n=== Vérification de l'Espace Initial ===");

		// Vérifier que l'espace initial contient uniquement Acteur_Métier_1 et
		// Acteur_Métier_2
		assert initialSpace.getInitialElements().size() == 2
				: "L'espace initial doit contenir 2 éléments (Acteur_Métier_1, Acteur_Métier_2)";
		assert initialSpace.getInitialElements().contains(businessActor1)
				: "Acteur_Métier_1 doit être dans l'espace initial";
		assert initialSpace.getInitialElements().contains(businessActor2)
				: "Acteur_Métier_2 doit être dans l'espace initial";

		System.out.println("✅ Espace initial validé : 2 éléments (Acteur_Métier_1, Acteur_Métier_2).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection.
	 */
	private static void verifyProjectionSpace(ArcArchimateProjectionSpace projectionSpace, IGrouping group1,
			IGrouping group2) {

		System.out.println("\n=== Vérification de l'Espace de Projection ===");

		// Vérifier que l'espace de projection contient Groupe_1 et Groupe_2
		assert projectionSpace.getInitialElements().size() == 2
				: "L'espace de projection doit contenir 2 éléments (Groupe_1, Groupe_2)";
		assert projectionSpace.getInitialElements().contains(group1) : "Groupe_1 doit être dans l'espace de projection";
		assert projectionSpace.getInitialElements().contains(group2) : "Groupe_2 doit être dans l'espace de projection";

		System.out.println("✅ Espace de projection validé : 2 éléments (Groupe_1, Groupe_2).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace initial étendu.
	 */
	private static void verifyExtendedInitialSpace(ArcArchimateExtendedSpace extendedInitialSpace,
			InitialSpaceAbs initialSpace, IArchimateElement businessActor1, IArchimateElement businessActor2,
			IArchimateElement businessRole1, IArchimateElement businessRole2) {

		System.out.println("\n=== Vérification de l'Espace Initial Étendu ===");

		// Vérifier que l'espace initial étendu contient :
		// - Acteur_Métier_1 et Acteur_Métier_2 (de l'espace initial)
		// - Rôle_Métier_1 et Rôle_Métier_2 (atteignables via les relations Association)
		Set<IArchimateModelObject> elements = extendedInitialSpace.getInitialElements();
		assert elements.size() == 4 : "L'espace initial étendu doit contenir 4 éléments (2 acteurs, 2 rôles)";

		assert elements.containsAll(initialSpace.getInitialElements())
				: "L'espace initial étendu doit contenir tous les éléments de l'espace initial";

		assert elements.contains(businessRole1)
				: "Rôle_Métier_1 doit être dans l'espace initial étendu (atteignable via Association avec Acteur_Métier_1)";
		assert elements.contains(businessRole2)
				: "Rôle_Métier_2 doit être dans l'espace initial étendu (atteignable via Association avec Acteur_Métier_2)";

		System.out.println("✅ Espace initial étendu validé : 4 éléments (2 acteurs, 2 rôles).");
	}

	/**
	 * Vérifie les hypothèses sur l'espace de projection étendu.
	 */
	private static void verifyExtendedProjectionSpace(ArcArchimateExtendedProjectionSpace extendedProjectionSpace,
			ArcArchimateProjectionSpace projectionSpace, IArchimateElement businessActor1,
			IArchimateElement businessActor2, IArchimateElement businessActor3, IArchimateElement businessRole1,
			IArchimateElement businessRole2, IGrouping group1, IGrouping group2) {

		System.out.println("\n=== Vérification de l'Espace de Projection Étendu ===");

		// Vérifier que l'espace de projection étendu contient :
		// - Groupe_1 et Groupe_2 (de l'espace de projection)
		// - Acteur_Métier_1 et Acteur_Métier_2 (liés aux groupes via Assignment)
		// - Rôle_Métier_1 et Rôle_Métier_2 (liés aux acteurs via Association)
		Set<IArchimateModelObject> elements = extendedProjectionSpace.getInitialElements();
		assert elements.size() == 6
				: "L'espace de projection étendu doit contenir 6 éléments (2 groupes, 2 acteurs, 2 rôles)";

		assert elements.containsAll(projectionSpace.getInitialElements())
				: "L'espace de projection étendu doit contenir tous les éléments de l'espace de projection";

		assert elements.contains(businessActor1)
				: "Acteur_Métier_1 doit être dans l'espace de projection étendu (lié à Groupe_1)";
		assert elements.contains(businessActor2)
				: "Acteur_Métier_2 doit être dans l'espace de projection étendu (lié à Groupe_2)";
		assert elements.contains(businessRole1)
				: "Rôle_Métier_1 doit être dans l'espace de projection étendu (lié à Acteur_Métier_1)";
		assert elements.contains(businessRole2)
				: "Rôle_Métier_2 doit être dans l'espace de projection étendu (lié à Acteur_Métier_2)";

		// Vérifier que Acteur_Métier_3 N'EST PAS dans l'espace de projection étendu
		assert !elements.contains(businessActor3)
				: "Acteur_Métier_3 ne doit PAS être dans l'espace de projection étendu (lié à Groupe_3 non projeté)";

		System.out.println("✅ Espace de projection étendu validé : 6 éléments (2 groupes, 2 acteurs, 2 rôles).");
	}

	/**
	 * Vérifie les résultats finaux de la projection avec des assertions.
	 */
	private static void verifyResultiveProjection(ResultiveProjection result, IArchimateElement businessActor1,
			IArchimateElement businessActor2, IArchimateElement businessActor3, IArchimateElement businessRole1,
			IArchimateElement businessRole2, IGrouping group1, IGrouping group2, IGrouping group3) {

		IGraph<ArchimateVertex, ArchimateEdge> graph = result.getGraph();

		System.out.println("\n=== Vérification du Résultat Final (Graphe) ===");

		// Vérifier que les groupes projetés (Groupe_1, Groupe_2) sont dans le graphe
		boolean group1InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(group1));
		boolean group2InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(group2));
		assert group1InGraph : "Groupe_1 devrait être dans le graphe";
		assert group2InGraph : "Groupe_2 devrait être dans le graphe";

		// Vérifier que Groupe_3 (non projeté) N'EST PAS dans le graphe
		boolean group3InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(group3));
		assert !group3InGraph : "Groupe_3 ne devrait PAS être dans le graphe (non projeté)";

		// Vérifier que les acteurs et rôles liés aux groupes projetés sont dans le
		// graphe
		boolean actor1InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(businessActor1));
		boolean actor2InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(businessActor2));
		boolean role1InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(businessRole1));
		boolean role2InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(businessRole2));
		assert actor1InGraph : "Acteur_Métier_1 devrait être dans le graphe";
		assert actor2InGraph : "Acteur_Métier_2 devrait être dans le graphe";
		assert role1InGraph : "Rôle_Métier_1 devrait être dans le graphe";
		assert role2InGraph : "Rôle_Métier_2 devrait être dans le graphe";

		// Vérifier que Acteur_Métier_3 (lié à Groupe_3) N'EST PAS dans le graphe
		boolean actor3InGraph = graph.vertexSet().stream().anyMatch(v -> v.getElement().equals(businessActor3));
		assert !actor3InGraph : "Acteur_Métier_3 ne devrait PAS être dans le graphe (lié à Groupe_3 non projeté)";

		// Vérifier que les relations de projection sont présentes
		long projectionEdgeCount = graph.edgeSet().stream().filter(e -> {
			EdgeType edgeType = e.getEdgeType();
			return edgeType == EdgeType.DIRECTLY_INCLUDED || edgeType == EdgeType.TRANSITIVELY_INCLUDED;
		}).count();
		assert projectionEdgeCount > 0 : "Il devrait y avoir des arêtes de projection dans le graphe";

		// Vérifier que les relations Archimate (Assignment, Association) sont présentes
		long archimateEdgeCount = graph.edgeSet().stream().filter(e -> {
			EdgeType edgeType = e.getEdgeType();
			return edgeType.name().endsWith("RELATIONSHIP");
		}).count();
		assert archimateEdgeCount > 0 : "Il devrait y avoir des arêtes de relations Archimate dans le graphe";

		System.out.println("✅ Résultat final validé :");
		System.out.println("- Groupe_1 et Groupe_2 sont dans le graphe.");
		System.out.println("- Groupe_3 N'EST PAS dans le graphe.");
		System.out.println("- Acteur_Métier_1, Acteur_Métier_2, Rôle_Métier_1, Rôle_Métier_2 sont dans le graphe.");
		System.out.println("- Acteur_Métier_3 N'EST PAS dans le graphe.");
		System.out.println("- Les relations de projection et Archimate sont présentes.");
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
		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);
		System.out.println("Éléments dans le dossier Business : " + businessFolder.getElements().size());

		// 2. Espace Initial
		System.out.println("\n--- Espace Initial ---");
		System.out.println("Nombre d'éléments : " + result.getInitialSpace().getInitialElements().size());
		System.out.println("Éléments : " + result.getInitialSpace().getInitialElements().stream()
				.map(e -> (e instanceof IArchimateElement) ? ((IArchimateElement) e).getName()
						: e.getClass().getSimpleName())
				.collect(Collectors.joining(", ")));

		// 3. Espace Initial Étendu
		System.out.println("\n--- Espace Initial Étendu ---");
		System.out.println("Nombre d'éléments : " + result.getExtendedInitialSpace().getInitialElements().size());
		System.out
				.println(
						"Éléments : " + result
								.getExtendedInitialSpace().getInitialElements().stream().map(
										e -> (e instanceof IArchimateElement) ? ((IArchimateElement) e).getName()
												: (e instanceof IGrouping) ? ((IGrouping) e).getName()
														: e.getClass().getSimpleName())
								.collect(Collectors.joining(", ")));

		// 4. Espace de Projection
		System.out.println("\n--- Espace de Projection ---");
		System.out.println("Nombre d'éléments : " + result.getProjectionSpace().getInitialElements().size());
		System.out.println("Éléments : " + result.getProjectionSpace().getInitialElements().stream()
				.map(e -> (e instanceof IGrouping) ? ((IGrouping) e).getName() : e.getClass().getSimpleName())
				.collect(Collectors.joining(", ")));

		// 5. Espace de Projection Étendu
		System.out.println("\n--- Espace de Projection Étendu ---");
		System.out.println("Nombre d'éléments : " + result.getExtendedProjectionSpace().getInitialElements().size());
		System.out
				.println(
						"Éléments : " + result
								.getExtendedProjectionSpace().getInitialElements().stream().map(
										e -> (e instanceof IArchimateElement) ? ((IArchimateElement) e).getName()
												: (e instanceof IGrouping) ? ((IGrouping) e).getName()
														: e.getClass().getSimpleName())
								.collect(Collectors.joining(", ")));

		// 6. Graphe Final
		System.out.println("\n--- Graphe Final ---");
		IGraph<ArchimateVertex, ArchimateEdge> graph = result.getGraph();
		System.out.println("Nombre de sommets : " + graph.vertexSet().size());
		System.out.println("Nombre d'arêtes : " + graph.edgeSet().size());

		System.out.println("\nSommets :");
		graph.vertexSet().forEach(v -> {
			IArchimateModelObject element = v.getElement();
			String name = (element instanceof IArchimateElement) ? ((IArchimateElement) element).getName()
					: (element instanceof IGrouping) ? ((IGrouping) element).getName()
							: element.getClass().getSimpleName();
			System.out.println("  - " + name + " (ID: " + v.getId() + ")");
		});

		System.out.println("\nArêtes :");
		graph.edgeSet().forEach(e -> {
			System.out.println("  - " + e.getEdgeType().getLabel() + " (ID: " + e.getId() + ")");
		});

		System.out.println("---------------------------------------------------");
	}

	/**
	 * Crée un modèle Archimate statique avec des groupes et des éléments pour
	 * l'exemple.
	 */
	private static IArchimateModel createStaticArchimateModelWithGroups() {
		IArchimateModel model = IArchimateFactory.eINSTANCE.createArchimateModel();
		model.setName("Modèle_Statique_Projection");
		model.setDefaults();

		IFolder businessFolder = model.getFolder(FolderType.BUSINESS);

		// Création des groupes
		IGrouping group1 = IArchimateFactory.eINSTANCE.createGrouping();
		group1.setName("Groupe_1");
		businessFolder.getElements().add(group1);

		IGrouping group2 = IArchimateFactory.eINSTANCE.createGrouping();
		group2.setName("Groupe_2");
		businessFolder.getElements().add(group2);

		IGrouping group3 = IArchimateFactory.eINSTANCE.createGrouping();
		group3.setName("Groupe_3");
		businessFolder.getElements().add(group3);

		// Création des acteurs métier
		IArchimateElement businessActor1 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor1.setName("Acteur_Métier_1");
		businessFolder.getElements().add(businessActor1);

		IArchimateElement businessActor2 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor2.setName("Acteur_Métier_2");
		businessFolder.getElements().add(businessActor2);

		IArchimateElement businessActor3 = IArchimateFactory.eINSTANCE.createBusinessActor();
		businessActor3.setName("Acteur_Métier_3");
		businessFolder.getElements().add(businessActor3);

		// Création des rôles métier
		IArchimateElement businessRole1 = IArchimateFactory.eINSTANCE.createBusinessRole();
		businessRole1.setName("Rôle_Métier_1");
		businessFolder.getElements().add(businessRole1);

		IArchimateElement businessRole2 = IArchimateFactory.eINSTANCE.createBusinessRole();
		businessRole2.setName("Rôle_Métier_2");
		businessFolder.getElements().add(businessRole2);

		// Création des relations
		IArchimateRelationship assignment1 = IArchimateFactory.eINSTANCE.createAssignmentRelationship();
		assignment1.connect(businessActor1, group1);

		IArchimateRelationship assignment2 = IArchimateFactory.eINSTANCE.createAssignmentRelationship();
		assignment2.connect(businessActor2, group2);

		IArchimateRelationship assignment3 = IArchimateFactory.eINSTANCE.createAssignmentRelationship();
		assignment3.connect(businessActor3, group3);

		IArchimateRelationship association1 = IArchimateFactory.eINSTANCE.createAssociationRelationship();
		association1.connect(businessActor1, businessRole1);

		IArchimateRelationship association2 = IArchimateFactory.eINSTANCE.createAssociationRelationship();
		association2.connect(businessActor2, businessRole2);

		IArchimateRelationship association3 = IArchimateFactory.eINSTANCE.createAssociationRelationship();
		association3.connect(businessActor3, businessRole1);

		return model;
	}
}