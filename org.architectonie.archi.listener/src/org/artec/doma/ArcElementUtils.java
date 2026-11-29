package org.artec.doma;

import java.util.ArrayList;
import java.util.List;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IProfile;

public final class ArcElementUtils {
	private ArcElementUtils() {
	}

	public static List<String> getSpecializationNames(IArchimateElement element) {
		List<String> specializations = new ArrayList<>();
		for (IProfile profile : element.getProfiles()) {
			specializations.add(profile.getName());
		}
		return specializations;
	}

	/**
	 * Vérifie si un élément ArchiMate utilise le profil "default".
	 * 
	 * @param element L'élément ArchiMate à vérifier.
	 * @return true si l'élément utilise le profil "default", ou null, faux sinon.
	 */
	public static boolean hasDefaultProfile(IArchimateElement element) {
		if (element == null) {
			return false;
		}

		// Récupérer le profil de l'élément
		IProfile profile = element.getPrimaryProfile();

		// Si l'élément n'a pas de profil, il n'utilise pas "default"
		if (profile == null) {
			return true;
		}

		// Vérifier si le profil est "default"
		return "default".equals(profile.getName());
	}

	public static String to_info(IArchimateElement element) {
		if (ArcElementUtils.hasDefaultProfile(element)) {
			return element.getName();
		} else {
			IProfile profile = element.getPrimaryProfile();
			return "[" + profile.getName() + "] " + element.getName();
		}
	}

}