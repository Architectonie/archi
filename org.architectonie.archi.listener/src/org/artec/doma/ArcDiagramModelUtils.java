package org.artec.doma;


import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.eclipse.emf.common.util.EList;

import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IBounds;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.impl.ArchimateDiagramModel;
import com.archimatetool.model.impl.ArchimateFactory;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelComponent;
import com.archimatetool.model.IDiagramModelGroup;

public class ArcDiagramModelUtils {

    /**
     * Récupère tous les IDiagramModelObject contenus dans un diagramme, y compris les enfants imbriqués.
     * @param diagramModel Le modèle de diagramme à parcourir.
     * @return Une liste de tous les IDiagramModelObject (y compris les enfants récursifs).
     */
    public static List<IDiagramModelObject> getAllDiagramModelObjects(IArchimateDiagramModel diagramModel) {
        List<IDiagramModelObject> allObjects = new ArrayList<>();
        if (diagramModel == null) {
            return allObjects;
        }
        // Commencer par les enfants directs du diagramme
        collectAllDiagramModelObjects(diagramModel.getChildren(), allObjects);
        return allObjects;
    }
    
    /**
     * Récupère tous les IDiagramModelObject contenus dans un diagramme, y compris les enfants imbriqués.
     * @param diagramModel Le modèle de diagramme à parcourir.
     * @return Une liste de tous les IDiagramModelObject (y compris les enfants récursifs).
     */
    public static List<IDiagramModelComponent> getAllDiagramModelComponents(IArchimateDiagramModel diagramModel) {
        Set<IDiagramModelComponent> allObjects = new HashSet<IDiagramModelComponent>();
        if (diagramModel == null) {
            return new ArrayList<>(allObjects);
        }
        // Commencer par les enfants directs du diagramme
    	Set<? extends IDiagramModelComponent> set = diagramModel.getChildren().stream().collect(Collectors.toSet());
        collectAllDiagramModelComponents(set, allObjects);
        return new ArrayList<>(allObjects);
    }

    /**
     * Méthode récursive pour collecter tous les IDiagramModelObject à partir d'une liste de nœuds.
     * @param nodes La liste de nœuds à parcourir.
     * @param result La liste où stocker les résultats.
     */
    private static void collectAllDiagramModelObjects(List<IDiagramModelObject> nodes, List<IDiagramModelObject> result) {
        if (nodes == null || result == null) {
            return;
        }
        for (IDiagramModelObject node : nodes) {
            if (node != null) {
                result.add(node); // Ajouter le nœud courant
                // Si le nœud est un groupe (ex: IDiagramModelGroup), parcourir ses enfants
                if (node instanceof IDiagramModelGroup) {
                    collectAllDiagramModelObjects(((IDiagramModelGroup) node).getChildren(), result);
                }
                // Si le nœud est un objet Archimate (ex: IDiagramModelArchimateObject), vérifier s'il a des enfants
                else if (node instanceof IDiagramModelArchimateObject) {
                    IDiagramModelArchimateObject dmao = (IDiagramModelArchimateObject) node;
                    collectAllDiagramModelObjects(dmao.getChildren(), result);
                }
                // Note: Les connexions (IDiagramModelConnection) n'ont pas d'enfants, donc pas besoin de récursion
            }
        }
    }
    
    /**
     * Méthode récursive pour collecter tous les IDiagramModelComponent à partir d'une liste de nœuds.
     * 
     * List<Type> listOfType = new ArrayList<>();
	  * List<? extends SuperType> listOfSuperType = listOfType;
     * @param nodes La liste de nœuds à parcourir.
     * @param result La liste où stocker les résultats.
     */
    private static void collectAllDiagramModelComponents(Set<? extends IDiagramModelComponent> nodes, Set<IDiagramModelComponent> result) {
        if (nodes == null || result == null) {
            return;
        }
        for (IDiagramModelComponent node : nodes) {
            if (node != null) {
                result.add(node); // Ajouter le nœud courant
                
                // Si le nœud est un groupe (ex: IDiagramModelGroup), parcourir ses enfants
                if (node instanceof IDiagramModelGroup group) {
                	Set<? extends IDiagramModelComponent> set = group.getChildren().stream().collect(Collectors.toSet());
                	collectAllDiagramModelComponents(set, result);
                	set = group.getSourceConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                	set = group.getTargetConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                }
                // Si le nœud est un objet Archimate (ex: IDiagramModelArchimateObject), vérifier s'il a des enfants
                else if (node instanceof IDiagramModelArchimateObject dmao) {
                   	Set<? extends IDiagramModelComponent> set = dmao.getChildren().stream().collect(Collectors.toSet());
                	collectAllDiagramModelComponents(set, result);
                	set = dmao.getSourceConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                	set = dmao.getTargetConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                }
                else if (node instanceof IDiagramModelArchimateConnection dmac) {
                   	Set<? extends IDiagramModelComponent> set = dmac.getSourceConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                	set = dmac.getTargetConnections().stream().collect(Collectors.toSet());
                    collectAllDiagramModelComponents(set, result);
                }
                // Note: Les connexions (IDiagramModelConnection) n'ont pas d'enfants, donc pas besoin de récursion
            }
        }
    }

	public static IBounds create_Bounds_NoConstraint() {
		return ArchimateFactory.eINSTANCE.createBounds(0, 0, 0, 0);
	}

	public static IBounds get_Bounds_MinMax(ArchimateDiagramModel model) {
	
		EList<IDiagramModelObject> children = model.getChildren();
		
		if (children.isEmpty()) {
			return ArchimateFactory.eINSTANCE.createBounds(0,0, 200, 200);
		}
		else {
			int minX = Integer.MAX_VALUE;
			int minY = Integer.MAX_VALUE;
			int maxX = Integer.MIN_VALUE;
			int maxY = Integer.MIN_VALUE;
			
			for (IDiagramModelObject child :  model.getChildren()) {
			
				minX = Math.min(minX, child.getBounds().getX());
				minY = Math.min(minY, child.getBounds().getY());
				maxX = Math.max(maxX, child.getBounds().getX());
				maxY = Math.max(maxY, child.getBounds().getY());
				
			}
			return ArchimateFactory.eINSTANCE.createBounds(minX, minY, maxX, maxY);
		}
		
	}
}