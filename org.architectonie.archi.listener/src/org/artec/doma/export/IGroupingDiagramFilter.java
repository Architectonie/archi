package org.artec.doma.export;

import java.util.List;
import com.archimatetool.model.IDiagramModelObject;

/**
 * Interface générique pour les stratégies de filtrage des éléments d'un Grouping.
 */
public interface IGroupingDiagramFilter<T extends IDiagramModelObject> {

    /**
     * Filtre les éléments selon un critère spécifique.
     * @param elements Liste des éléments à filtrer.
     * @param context Contexte du Grouping (ex: IArchimateDiagramModel).
     * @return Sous-ensemble filtré.
     */
    List<T> filter(List<T> elements, Object context);

    List<T> filter(Object context);
    
    /**
     * @return Libellé du filtre pour l'interface utilisateur.
     */
    String getLabel();
}