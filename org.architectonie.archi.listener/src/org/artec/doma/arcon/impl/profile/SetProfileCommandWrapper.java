package org.artec.doma.arcon.impl.profile;

import com.archimatetool.editor.model.commands.SetProfileCommand;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProfiles;

/**
 * --- // Wrapper pour SetProfileCommand (masque la réflexion) ---
 **/
class SetProfileCommandWrapper {
	private final SetProfileCommand command;

	public SetProfileCommandWrapper(SetProfileCommand command) {
		this.command = command;
	}

	public IProfiles getOwner() {
		return findFieldValue(command, "owner", IProfiles.class);
	}

	public IProfile getOldProfile() {
		return findFieldValue(command, "oldProfile", IProfile.class);
	}

	public IProfile getNewProfile() {
		return findFieldValue(command, "newProfile", IProfile.class);
	}

	@SuppressWarnings("unchecked")
	private static <T> T findFieldValue(Object target, String fieldName, Class<T> fieldType) {
		if (target == null || fieldName == null) {
			return null;
		}
		try {
			java.lang.reflect.Field field = target.getClass().getDeclaredField(fieldName);
			field.setAccessible(true);
			Object value = field.get(target);
			return fieldType.isInstance(value) ? (T) value : null;
		} catch (Exception e) {
			System.err.println("Failed to access field '" + fieldName + "': " + e.getMessage());
			return null;
		}
	}
}
