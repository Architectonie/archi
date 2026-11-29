package org.artec.doma.export;

import java.util.List;

import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

public abstract class GroupingDiagramFilter implements IGroupingDiagramFilter<IDiagramModelObject> {

	@Override
	public List<IDiagramModelObject> filter(Object context) {
		IDiagramModelArchimateObject diagram = (IDiagramModelArchimateObject) context;
		return filter(diagram.getChildren(), diagram);
	}

}
