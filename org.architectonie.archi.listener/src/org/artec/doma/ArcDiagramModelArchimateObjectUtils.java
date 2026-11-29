package org.artec.doma;

import java.lang.reflect.Field;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

/**
 * DMAO est le DMO du Model Archimate lui-meme
 */
public final class ArcDiagramModelArchimateObjectUtils {
	private ArcDiagramModelArchimateObjectUtils() {
	}

	public static IArchimateElement getArchimateElement(IDiagramModelArchimateObject diagramObject) {
		// ??? diagramObject.getArchimateElement();
		try {
			Field field = diagramObject.getClass().getDeclaredField("fArchimateElement");
			field.setAccessible(true);
			return (IArchimateElement) field.get(diagramObject);
		} catch (Exception e) {
			return null;
		}
	}
	
	public static IDiagramModelArchimateObject findDiagramObjectForElement(IDiagramModelArchimateObject groupingObject,
			IArchimateElement element) {
		for (IDiagramModelObject child : groupingObject.getChildren()) {
			if (child instanceof IDiagramModelArchimateObject) {
				IArchimateElement childElement = getArchimateElement((IDiagramModelArchimateObject) child);
				if (childElement != null && childElement.equals(element)) {
					return (IDiagramModelArchimateObject) child;
				}
			}
		}
		return null;
	}

	public static IDiagramModelObject getDiagramModelObject(IArchimateDiagramModel diagramModel,
			IArchimateConcept concept) {
		if (concept instanceof IArchimateElement) {
			IArchimateElement element = (IArchimateElement) concept;
			// Parcourir tous les objets du diagramme pour trouver ceux qui représentent cet
			// élément
			for (IDiagramModelObject dmo : diagramModel.getChildren()) {
				if (dmo instanceof IDiagramModelArchimateObject) {
					IDiagramModelArchimateObject archimateObject = (IDiagramModelArchimateObject) dmo;
					if (archimateObject.getArchimateElement() == element) {
						return archimateObject;
					}
				}
			}
		}
		return null;
	}

	public static String to_info(IDiagramModelArchimateObject diaModelObject) {
		if (diaModelObject == null) {
			return "_null_";
		} else {
			if (diaModelObject instanceof IDiagramModelObject) {
				return ArcDiagramModelObjectUtils.to_info(diaModelObject);
			} else {
				IArchimateElement element = ArcDiagramModelArchimateObjectUtils.getArchimateElement(diaModelObject);
				if (ArcElementUtils.hasDefaultProfile(element)) {
					return diaModelObject.getName();
				} else
					return "[" + element.getPrimaryProfile() + "] " + diaModelObject.getName();
			}
		}
	}
}