package org.artec.doma.arcon.impl.profile;

import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CommandStackEvent;
import org.eclipse.gef.commands.CommandStackEventListener;

import com.archimatetool.editor.model.commands.SetProfileCommand;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IProfile;

public class ProfileChangeEventAdapter implements CommandStackEventListener {
    private final IProfileChangeListener listener;

    public ProfileChangeEventAdapter(IProfileChangeListener listener) {
        this.listener = listener;
    }

    @Override
    public void stackChanged(CommandStackEvent event) {
        Command command = event.getCommand();
        if (command instanceof SetProfileCommand) {
            SetProfileCommand profileCommand = (SetProfileCommand) command;
            SetProfileCommandWrapper wrapper = new SetProfileCommandWrapper(profileCommand);

            // Si c'est IProfiles, ajustez le type de retour dans le wrapper et l'adaptateur.
            IArchimateElement owner = (IArchimateElement) wrapper.getOwner();
            IProfile oldProfile = wrapper.getOldProfile();
            IProfile newProfile = wrapper.getNewProfile();

            listener.handleProfileChange(owner, oldProfile, newProfile);
        }
    }
}