package org.artec.archanet.jgraph.spaces;


import org.artec.graph.abs.IGraph;
import org.artec.spaces.abs.ISpaceTraversal;

import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IArchimateElement;
import java.util.Set;
import java.util.HashSet;

public class ArchiSpaceTraversal implements ISpaceTraversal<IArchimateModelObject> {
    @Override
    public Set<IArchimateModelObject> traverse(
        IGraph<IArchimateModelObject, ?> graph,
        Set<IArchimateModelObject> initialNodes,
        int depth
    ) {
        Set<IArchimateModelObject> visited = new HashSet<>(initialNodes);
        Set<IArchimateModelObject> toVisit = new HashSet<>(initialNodes);
        int currentDepth = 0;

        while (!toVisit.isEmpty() && (depth == -1 || currentDepth < depth)) {
            Set<IArchimateModelObject> nextLevel = new HashSet<>();
            for (IArchimateModelObject node : toVisit) {
                // Parcourir les relations sortantes du nœud
                if (node instanceof IArchimateElement) {
                    IArchimateElement element = (IArchimateElement) node;
                    for (IArchimateRelationship relation : element.getSourceRelationships()) {
                        IArchimateModelObject target = relation.getTarget();
                        if (!visited.contains(target)) {
                            visited.add(target);
                            nextLevel.add(target);
                        }
                    }
                }
            }
            toVisit = nextLevel;
            currentDepth++;
        }
        return visited;
    }
}