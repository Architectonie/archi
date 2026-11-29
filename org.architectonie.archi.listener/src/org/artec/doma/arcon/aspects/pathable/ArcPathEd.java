package org.artec.doma.arcon.aspects.pathable;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IProfile;

/**
 * FEAT_0023 - Aspect PathAble (Path management)
 */
public class ArcPathEd extends ArcLightArcOnArchiElement implements IArcPathAble {



	public ArcPathEd(IArchimateConcept archimateElement) {
		super(archimateElement);

	}

	@Override
	public IProfile createArcOnPrimaryProfile() {
		// TODO Auto-generated method stub
		return null;
	}

}
