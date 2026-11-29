package org.artec.archi.unused.spaces;


import org.artec.graph.abs.IGraph;
import org.artec.graph.abs.INodeExtractor;

import com.archimatetool.model.IArchimateModelObject;
import java.util.Set;
import java.util.HashSet;

public class ArchiNodeExtractor implements INodeExtractor<IArchimateModelObject> {
    @Override
    public Set<IArchimateModelObject> extractNodes(IGraph<IArchimateModelObject, ?> graph) {
        return new HashSet<>(graph.vertexSet());
    }
}