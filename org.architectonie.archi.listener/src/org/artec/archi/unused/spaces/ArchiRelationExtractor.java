package org.artec.archi.unused.spaces;


import org.artec.graph.abs.IGraph;
import org.artec.spaces.abs.IRelationExtractor;

import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimateRelationship;
import java.util.Set;
import java.util.HashSet;

public class ArchiRelationExtractor implements IRelationExtractor<IArchimateModelObject, IArchimateRelationship> {
	
    @Override
    public Set<IArchimateRelationship> extractRelations(
        IGraph<IArchimateModelObject, IArchimateRelationship> graph,
        Set<IArchimateModelObject> nodes
    ) {
        Set<IArchimateRelationship> relations = new HashSet<>();
        for (IArchimateRelationship relation : graph.edgeSet()) {
            if (nodes.contains(relation.getSource()) && nodes.contains(relation.getTarget())) {
                relations.add(relation);
            }
        }
        return relations;
    }


}