package org.architectonie.archi.listener.ui;



import org.artec.activators.ArchitectoniePlugin;

import com.archimatetool.editor.ui.ImageFactory;

public interface MyIArchiImages {
    ImageFactory ImageFactory = new ImageFactory(ArchitectoniePlugin.getInstance());

    String IMGPATH = "img/";
    
    String ARCHIMATE_IMGPATH = IMGPATH + "";
    
    String ARROW_FORWARD = IMGPATH + "forward.png";

}
