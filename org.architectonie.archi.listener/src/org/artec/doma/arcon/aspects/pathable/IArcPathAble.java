package org.artec.doma.arcon.aspects.pathable;

import org.artec.doma.arcon.aspects.abs.IArcAspectAble;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.commandable.IArcCommandAble;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.impl.ArchimateConcept;

/**
 * FEAT_0023 - Aspect PathAble (Path management)
 */
public interface IArcPathAble extends IArcAspectAble {

	String ASPECT_NAME = "§ Pathable §";
	String ASPECT_PATHABLE_AROBASE_NAME = "@path";
	String PROPERTY_ASPECT_PATHABLE_AROBASE_ = ASPECT_PATHABLE_AROBASE_NAME;
	String DEFAULT_PATH_VALUES = IArcCommandAble.VAR_REF__NAME; //"${name}";
	
	static Class<IArcPathAble> isReallyPathAble(Object instance) {
		return IArcPathAble.class;
	}

	static boolean isReallyPathEd(Object instance) {
		if (instance instanceof ArchimateConcept concept) {
			return ArcArchiProperties.findPropertyByKey(concept, ASPECT_PATHABLE_AROBASE_NAME) != null;
		} else
			return false;
	}
	
	public static void init_or_reint_path(ArcSimplObservedFileArtefact lightArcon) {

	}

}
