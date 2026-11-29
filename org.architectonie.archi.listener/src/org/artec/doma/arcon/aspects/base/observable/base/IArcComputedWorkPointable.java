package org.artec.doma.arcon.aspects.base.observable.base;

import org.artec.doma.arcon.ArcComputedWorkPoints;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceAble;
import org.soe.accroc.PointsImpact;
import org.soe.accroc.PointsTravail;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IDiagramModelArchimateObject;

/**
 * // FEAT_0017_1. - Sur la Timeline - Label Expression pour les w.pts
 * FEAT_0017_2. - Asect d'Observabilité ... via @compute mecanisme !
 */
public interface IArcComputedWorkPointable extends IArcResourceAble {

	public static final String ARO_COMPUTED = "@computed";
	public static final String PROPERTY_COMPUTATION_WORK_POINTS = ARO_COMPUTED + PointsTravail.UNIT_W_PTS;
	public static final String PROPERTY_COMPUTATION_WORK_POINTS_FORMULAE = PROPERTY_COMPUTATION_WORK_POINTS + ".@";
	public static final String PROPERTY_COMPUTATION_IMPACT_POINTS = ARO_COMPUTED + PointsImpact.UNIT_PTS;
	public static final String PROPERTY_COMPUTATION_IMPACT_POINTS_FORMULAE = PROPERTY_COMPUTATION_IMPACT_POINTS + ".@";
	public static final String PROPERTY_LAST_EXECUTION_DATE = PROPERTY_COMPUTATION_IMPACT_POINTS + ".update";
	
	
	public static final String PROPERTY_COMPUTE_OPTIONAL_PRESSURE_DELAY = ARO_COMPUTED + ".pressure.delay";
	public static final String PROPERTY_COMPUTE_LAST_EXEC_STATUS = ARO_COMPUTED + ".status"; // @computed.status
	
	public static Class isAbleViaSubArcType(Object entity) {
		return isComputableViaSubArcType(entity);
	}

	/**
	 * FEAT_016_1.1 - Toute entité est potentiellement en Observation sur un Element
	 * externe.
	 * 
	 * @param entity
	 * @return null if no class can handle the Obesrbaility
	 */
	@SuppressWarnings("rawtypes")
	public static Class isComputableViaSubArcType(Object entity) {
		if (entity == null) {
			throw new IllegalStateException("Arc - Attempt to test Computability< on a Null entity...");
		} else {
			IArchimateConcept concept = null;
			if (entity instanceof IArchimateConcept concept1) {
				concept = concept1;
			} else if (entity instanceof IDiagramModelArchimateObject dmo) {
				concept = dmo.getArchimateConcept();
			}

			if (concept == null) {
				return null;
			} else {
				boolean isAble = ArcComputedWorkPoints.isAble(concept);
				if (isAble) {
					return ArcComputedWorkPoints.class;

				} else
					return null;

			}
		}
	}

}
