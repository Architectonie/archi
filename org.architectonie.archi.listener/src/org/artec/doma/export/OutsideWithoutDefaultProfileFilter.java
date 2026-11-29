package org.artec.doma.export;

import java.util.List;
import java.util.stream.Collectors;

import org.artec.doma.ArcDiagramModelObjectUtils;
import org.eclipse.draw2d.geometry.Rectangle;

import com.archimatetool.model.IDiagramModelObject;

public class OutsideWithoutDefaultProfileFilter extends GroupingDiagramFilter {
	@Override
	public List<IDiagramModelObject> filter(List<IDiagramModelObject> elements, Object context) {
		IDiagramModelObject visualGrouping = (IDiagramModelObject) context;
		Rectangle groupingBounds = ViewUtils.getBounds(visualGrouping.getBounds());
		return elements.stream().filter(e -> {
			IDiagramModelObject diagramObject = e;
			Rectangle bounds = ViewUtils.getBounds((IDiagramModelObject) e);
			boolean isOutside = !groupingBounds.intersects(bounds);
			boolean hasDefaultProfile = ArcDiagramModelObjectUtils.hasDefaultProfile(diagramObject);
			return isOutside && !hasDefaultProfile;
		}).collect(Collectors.toList());
	}

	@Override
	public String getLabel() {
		return "sans profil 'default'";
	}
}