package org.artec.view;

import org.artec.activators.ArchitectoniePlugin;

import com.archimatetool.editor.ui.ImageFactory;

/**
 * Image Factory for the Arc Aspect of application
 */
public interface ArcImageFactory {

    public ImageFactory ImageFactory = new ImageFactory(ArchitectoniePlugin.getInstance());
}
