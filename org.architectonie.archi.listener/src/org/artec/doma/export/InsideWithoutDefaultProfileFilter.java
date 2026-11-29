package org.artec.doma.export;

import java.util.List;
import java.util.stream.Collectors;

import org.artec.doma.ArcDiagramModelObjectUtils;
import org.artec.doma.ArcDiagramModelObjectUtils.ArcDiagramObjectPositionUtils;
import org.eclipse.draw2d.geometry.Rectangle;

import com.archimatetool.model.IDiagramModelObject;

public class InsideWithoutDefaultProfileFilter extends GroupingDiagramFilter {

	@Override
	public List<IDiagramModelObject> filter(List<IDiagramModelObject> elements, Object context) {
		IDiagramModelObject visualGrouping = (IDiagramModelObject) context;
		Rectangle groupingBounds = ViewUtils.getBounds(visualGrouping.getBounds());
		return elements.stream().filter(e -> {
			IDiagramModelObject visualObject = e;
			if (visualObject == null) {
				return false;
			}
			Rectangle bounds = ViewUtils.getBounds(visualObject);
			boolean isInside = true;
			int isOutside = ArcDiagramObjectPositionUtils.isDiagramObjectInsideOrOutsideOfAnother(visualGrouping, visualObject);
			boolean hasDefaultProfile = ArcDiagramModelObjectUtils.hasDefaultProfile(visualObject);
			return isInside && !hasDefaultProfile;
		}).collect(Collectors.toList());
	}

	@Override
	public String getLabel() {
		return "sans profil 'default'";
	}
}