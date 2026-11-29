package org.architectonie.archi.listener;

import java.lang.reflect.Field;

import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.editor.commands.ArcAbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.gef.commands.CommandStackEvent;
import org.eclipse.gef.commands.CommandStackEventListener;

import com.archimatetool.editor.model.commands.SetProfileCommand;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProfiles;

/**
 * FEAT_005 - Specialization modification (Profile / Primary Profile) Event Sourcing
 * 
 * Merge concept of 
 *   - Eclipse core AbstractHandler
 *   - Eclipse GEF Command , CommanStack, CommandStackEventListener
 */
public class ProfileChangeHandler extends ArcAbstractHandler {

	private ProfileChangeHandler() {
		super();
		startListening();
	}

	public static final ProfileChangeHandler INSTANCE = new ProfileChangeHandler();
	
	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		// TODO Auto-generated method stub
		return null;
	}
	
	
	
	public void startListening() {

		CommandStack commandStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
		commandStack.addCommandStackEventListener(new CommandStackEventListener() {

			@Override
			public void stackChanged(CommandStackEvent event) {
				Command lastCommand = event.getCommand();
				if (lastCommand instanceof SetProfileCommand) {
					IArchimateElement owner = (IArchimateElement) ProfileChangeHandler.findOwnerByReflection((SetProfileCommand)lastCommand);
					
					handleProfileChange((SetProfileCommand) lastCommand, owner);
				}

			}
		});

//    	.addCommandStackListener(new ICommandStackListener() {
//    		
//    		
//            @Override
//            public void commandStackChanged() {
//                ICommand lastCommand = CommandManager.INSTANCE.getLastCommand();
//                if (lastCommand instanceof SetProfileCommand) {
//                    handleProfileChange((SetProfileCommand) lastCommand);
//                }
//            }
//        });
	}

	private void handleProfileChange(SetProfileCommand command, IArchimateElement element) {

		IProfile newProfile = ProfileChangeHandler.findNewProfileByReflection(command);
		IProfile oldProfile = ProfileChangeHandler.findOldProfileByReflection(command);

		System.out.println("🔹 Changement de profile sur : " + element.getName());
		System.out.println("Ancien profile : " + (oldProfile != null ? oldProfile.getName() : "null"));
		System.out.println("Nouveau profile : " + (newProfile != null ? newProfile.getName() : "null"));

		// Vérifier si le nouveau profile est éligible
		if (isEligibleProfile(newProfile)) {
			// Ajouter votre comportement ici
			activateFeatureForProfile(element, newProfile);

			// Rafraîchir le DMO si nécessaire
			refreshDMO(element);
		}
	}

	private boolean isEligibleProfile(IProfile profile) {
		// Exemple : Vérifier si le profile est dans une liste autorisée
		return profile != null ;
	}

	private void activateFeatureForProfile(IArchimateElement element, IProfile profile) {
		// Logique métier pour activer vos fonctionnalités
		System.out.println("✅ Activation des fonctionnalités pour le profile : " + profile.getName());
	}

	private void refreshDMO(IArchimateElement element) {
		// Accéder au contexte graphique pour rafraîchir le DMO
		// (Voir section 4 ci-dessous)
		
		// Pourra etre systematisé sur tout les DMO du model... mais d'abord on ajoute un menu et une action pour le faire manuellement
		
	}

	// ------------------------------------------------------------------
	// Public Static Methods to Access Private Fields
	// ------------------------------------------------------------------

	/**
	 * Finds and returns the owner (IProfiles) of the given SetProfileCommand.
	 *
	 * @param command the SetProfileCommand instance
	 * @return the IProfiles owner, or null if inaccessible
	 */
	public static IProfiles findOwnerByReflection(SetProfileCommand command) {
		return findFieldValue(command, "owner", IProfiles.class);
	}

	/**
	 * Finds and returns the oldProfile of the given SetProfileCommand.
	 *
	 * @param command the SetProfileCommand instance
	 * @return the old IProfile, or null if inaccessible
	 */
	public static IProfile findOldProfileByReflection(SetProfileCommand command) {
		return findFieldValue(command, "oldProfile", IProfile.class);
	}

	/**
	 * Finds and returns the newProfile of the given SetProfileCommand.
	 *
	 * @param command the SetProfileCommand instance
	 * @return the new IProfile, or null if inaccessible
	 */
	public static IProfile findNewProfileByReflection(SetProfileCommand command) {
		return findFieldValue(command, "newProfile", IProfile.class);
	}

	// ------------------------------------------------------------------
	// Helper Methods
	// ------------------------------------------------------------------

	/**
	 * Generic method to access a private field of an object using reflection.
	 *
	 * @param <T>       the expected type of the field
	 * @param target    the target object
	 * @param fieldName the name of the private field
	 * @param fieldType the expected type of the field
	 * @return the value of the field, or null if inaccessible
	 */
	@SuppressWarnings("unchecked")
	private static <T> T findFieldValue(Object target, String fieldName, Class<T> fieldType) {
		if (target == null || fieldName == null) {
			return null;
		}

		try {
			Field field = target.getClass().getDeclaredField(fieldName);
			field.setAccessible(true);
			Object value = field.get(target);
			return fieldType.isInstance(value) ? (T) value : null;
		} catch (NoSuchFieldException | IllegalAccessException e) {
			// Log the error silently or print to stderr
			System.err.println("Failed to access field '" + fieldName + "': " + e.getMessage());
			return null;
		}
	}

	// ------------------------------------------------------------------
	// Additional Utility Methods
	// ------------------------------------------------------------------

	/**
	 * Checks if the command sets a specific profile.
	 *
	 * @param command the SetProfileCommand instance
	 * @param profile the profile to check
	 * @return true if the new profile matches the given profile
	 */
	public static boolean findIsNewProfile(SetProfileCommand command, IProfile profile) {
		IProfile newProfile = findNewProfileByReflection(command);
		return newProfile != null && newProfile.equals(profile);
	}

	/**
	 * Checks if the command removes a profile (newProfile is null).
	 *
	 * @param command the SetProfileCommand instance
	 * @return true if the command removes a profile
	 */
	public static boolean findIsRemovingProfile(SetProfileCommand command) {
		IProfile newProfile = findNewProfileByReflection(command);
		return newProfile == null;
	}

	/**
	 * Checks if the command changes the profile (oldProfile != newProfile).
	 *
	 * @param command the SetProfileCommand instance
	 * @return true if the profile is changed
	 */
	public static boolean findIsProfileChanged(SetProfileCommand command) {
		IProfile oldProfile = findOldProfileByReflection(command);
		IProfile newProfile = findNewProfileByReflection(command);
		return oldProfile != newProfile;
	}


}