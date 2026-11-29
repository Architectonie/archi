package org.artec.doma.arcon.impl.profile;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IProfile;

public interface IProfileChangeListener {
    void handleProfileChange(IArchimateElement element, IProfile oldProfile, IProfile newProfile);
}