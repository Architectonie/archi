package org.artec.doma.arcon.aspects.representable;

import org.artec.doma.arcon.aspects.abs.IArcAspectAble;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.impl.ArchimateConcept;

public interface IArcRepresentAble extends IArcAspectAble {

	
	String ASPECT_NAME = "Representable"; // lot « labels menus » 2026-12-22 : sans les marqueurs « § » historiques
	String ASPECT_REPRESENTABLE_AROBASE_NAME = "@repres";
	
	String PROPERTY_ASPECT_REPRESENTABLE_AROBASE_REPRESENTATIONS = ASPECT_REPRESENTABLE_AROBASE_NAME + ".Repro";
	String DEFAULT_REPRESENTATION_VALUES = "md,jira,openoffice,json";

	static boolean isReallyRepresentAble(Object instance) {
		return true;
	}

	static boolean isReallyRepresented(Object instance) {
		if (instance instanceof ArchimateConcept concept) {
			return ArcArchiProperties.findPropertyByKey(concept, PROPERTY_ASPECT_REPRESENTABLE_AROBASE_REPRESENTATIONS) != null;
		} else
			return false;
	}

	public static void init_or_reint_uri(ArcSimplObservedFileArtefact lightArcon) {

	}

	/**
	 * FEAT_
	 * 
	 * @param archiConcept
	 * @param dmao
	 * @return
	 */
	public static ArcSimplObservedFileArtefact updateArconView(IArchimateConcept archiConcept,
			IDiagramModelArchimateComponent dmac) {
		ArcSimplObservedFileArtefact lightArcon = new ArcSimplObservedFileArtefact(archiConcept);

		init_or_reint_uri(lightArcon);

		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			// dmao.setFillColor("#16BB2B");
			dmao.setLineColor("#3A7844");
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(5);

			//lightArcon.feedback_on__execute_one_observation(dmao);
		}

		return lightArcon;
	}

}
