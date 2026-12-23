package org.artec.doma.arcon.aspects.commandable;

import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ITechnologyElement;

/**
 * Lot « transfert aspects » (2026-12-22) — méthodes de VUE / fabrique de l'aspect CommandAble
 * qui référencent {@link ArcCommandEd} (classe UI JFace/Iridium restant dans le listener).
 *
 * <p>Déplacées ici depuis {@link IArcCommandAble} lors de la <b>scission</b> de l'interface :
 * la partie pure (constantes {@code @cmd}, détecteurs, gardes de variables) a été transférée
 * dans artec-archi ({@code org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble}) ;
 * ces 3 méthodes — {@code isReallyCommandAble}, {@code init_or_reint_uri}, {@code updateArconView}
 * — ne peuvent pas y aller car elles instancient/retournent {@link ArcCommandEd} et utilisent les
 * couleurs d'{@link ArcTechnicalProcess} (listener).</p>
 */
public final class ArcCommandAbleViews {

	private ArcCommandAbleViews() {
	}

	/**
	 * @param instance
	 * @return {@link ArcCommandEd}{@code .class} si l'instance est un {@link ITechnologyElement},
	 *         sinon {@code null} (comportement historique d'{@code IArcCommandAble.isReallyCommandAble}).
	 */
	@SuppressWarnings("rawtypes")
	public static Class isReallyCommandAble(Object instance) {
		if (instance != null && (instance instanceof ITechnologyElement)) {
			return ArcCommandEd.class;
		} else
			return null;
	}

	public static void init_or_reint_uri(ArcCommandEd element) {
		element.init_or_reint_attribut(IArcCommandAble.PROPERTY_ASPECT_COMMANDABLE_AROBASE_,
				IArcCommandAble.DEFAULT_CMD_VALUE);
	}

	/**
	 * Présentation DMO de l'aspect CommandAble (couleurs vertes « exécutable » d'
	 * {@link ArcTechnicalProcess}).
	 *
	 * @param archiConcept
	 * @param dmac
	 * @return le {@link ArcCommandEd} enveloppé
	 */
	public static ArcCommandEd updateArconView(IArchimateConcept archiConcept,
			IDiagramModelArchimateComponent dmac) {
		ArcCommandEd lightArcon = new ArcCommandEd(archiConcept);
		init_or_reint_uri(lightArcon);

		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			dmao.setFillColor(ArcTechnicalProcess.FILL_GREEN_EXECUTABLE_33CC33);
			dmao.setLineColor(ArcTechnicalProcess.LINE_GREEN_EXECUTABLE_22AA22);
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(3);

			//lightArcon.feedback_on__execute_one_observation(dmao);
		}

		return lightArcon;
	}

}
