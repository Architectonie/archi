package org.artec.doma.arcon.aspects.self.viewable;

import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.aspects.abs.IArcAspectAble;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IArchimateModel;

public interface IArcSelfViewAble extends IArcAspectAble {

	String ASPECT_NAME = "Self.View"; // lot « labels menus » 2026-12-22 : sans les marqueurs « § » historiques
	String ASPECT_SELF_VIEW_ABLE_AROBASE_NAME = ArcModel.ARC_PROPERTY_AROBASE_NAME;

	/**
	 * 
	 * @param instance
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	static Class isReallySelfViewAble(Object instance) {
		if (instance != null && (instance instanceof IArchimateModel concept)) {
			return IArcSelfViewAble.class;
		} else
			return null;
	}

	/**
	 * Est commandEd un Concept qui dispose de : @cmd ou @cmd.Main
	 * 
	 * @param instance
	 * @return
	 */
	static boolean isReallySelfViewEd(Object instance) {
		if (instance instanceof IArchimateModel concept) {
			boolean is = ArcArchiProperties.findPropertyByKey(concept, ArcModel.ARC_PROPERTY_AROBASE_NAME) != null;
			return is;
		} else
			return false;
	}

}
