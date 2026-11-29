package org.artec.doma.arcon;

import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IProperty;

/**
 * FEAT_003_0 - Pattern d'Heritage directe depuis le Model Archi
 */
public interface IArcAbstractOn extends IArchimateConcept {

	// Helper pour ajouter une propriété
	public static void addProperty(IArcAbstractOn arcon, String key, String defaultValue) {
		IProperty prop = com.archimatetool.model.IArchimateFactory.eINSTANCE.createProperty();
		// FEAT_0016_4 -  Generalisation des @tags sur les Implemetnation Lourdes
		String arobasedKey = ArcLightArcOnArchiElement.getOrEnforceArobaseName(key);
		prop.setKey(arobasedKey);
		prop.setValue(defaultValue);
		arcon.getProperties().add(prop);
	}

	String getType();

}
