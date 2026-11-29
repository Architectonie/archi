package org.artec.view;

import org.eclipse.gef.palette.PaletteDrawer;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.palette.SelectionToolEntry;
import org.eclipse.gef.palette.ToolEntry;

public class MyPaletteFactory {
    public PaletteRoot createPalette() {
        PaletteRoot paletteRoot = new PaletteRoot();
        PaletteDrawer toolsDrawer = new PaletteDrawer("Outils");
        paletteRoot.add(toolsDrawer);

        // Ajouter des outils (ex: outil de sélection, outil de création, etc.)
        ToolEntry selectionTool = new SelectionToolEntry();
        toolsDrawer.add(selectionTool);

        return paletteRoot;
    }
}