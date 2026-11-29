package org.artec.archi.unused.archanet;

import java.util.Set;

import org.artec.graph.abs.IGraph;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateRelationship;

public interface IArchaNet extends IGraph<IArchimateConcept, IArchimateRelationship> {
    // Méthodes spécifiques à ArchiMate
    Set<IArchimateConcept> getRootConcepts(); // Nodes sans dépendances entrantes
    Set<IArchimateConcept> getLeafConcepts(); // Nodes sans dépendances sortantes
    Set<IArchimateRelationship> getInheritanceRelationships(); // Relations d'héritage
    Set<IArchimateRelationship> getAggregationRelationships(); // Relations d'agrégation
    Set<IArchimateRelationship> getCompositionRelationships(); // Relations de composition
}