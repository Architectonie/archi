package org.artec.doma;

import java.util.*;
import com.archimatetool.model.*;
import org.eclipse.draw2d.geometry.Point;

/**
 * Comparateur pour les objets diagramme Archimate qui établit un ordre basé sur :
 * 1. Les relations hiérarchiques des éléments Archimate sous-jacents
 * 2. Les positions graphiques (Y puis X) en cas d'égalité hiérarchique
 */
public class ArcDiagramModelArchimateObjectComparator implements Comparator<IDiagramModelArchimateObject> {
    private final Comparator<IArchimateElement> elementComparator;
    private final Map<IDiagramModelArchimateObject, Point> positions;

    public ArcDiagramModelArchimateObjectComparator(Collection<IDiagramModelArchimateObject> diagramObjects,
                                                     Collection<IArchimateElement> elements,
                                                     Collection<IArchimateRelationship> relationships) {
        // Utilise le comparateur d'éléments avec le contexte visuel activé
        this.elementComparator = new ArcArchimateElementSetComparator(elements, relationships, true);
        this.positions = extractPositions(diagramObjects);
    }

    private Map<IDiagramModelArchimateObject, Point> extractPositions(Collection<IDiagramModelArchimateObject> diagramObjects) {
        Map<IDiagramModelArchimateObject, Point> positionMap = new HashMap<>();
        for (IDiagramModelArchimateObject obj : diagramObjects) {
            if (obj != null) {
                positionMap.put(obj, new Point(obj.getBounds().getX(), obj.getBounds().getY()));
            }
        }
        return positionMap;
    }

    @Override
    public int compare(IDiagramModelArchimateObject a, IDiagramModelArchimateObject b) {
        if (a == null || b == null) return 0;

        // Comparer d'abord les éléments Archimate sous-jacents
        IArchimateElement aElement = ArcDiagramModelArchimateObjectUtils.getArchimateElement(a);
        IArchimateElement bElement = ArcDiagramModelArchimateObjectUtils.getArchimateElement(b);

        int elementComparison = elementComparator.compare(aElement, bElement);
        if (elementComparison != 0) {
            return elementComparison;
        }

        // Si les éléments sont égaux selon la hiérarchie, utiliser les positions
        Point aPos = positions.get(a);
        Point bPos = positions.get(b);

        if (aPos != null && bPos != null) {
            // Comparer d'abord les positions verticales (Y)
            int yCompare = Integer.compare(aPos.y, bPos.y);
            if (yCompare != 0) {
                return yCompare;
            }

            // Puis comparer les positions horizontales (X)
            return Integer.compare(aPos.x, bPos.x);
        }

        // Si les positions ne sont pas disponibles, on retourne 0
        // car le contexte visuel désactive la comparaison par nom
        return 0;
    }
}