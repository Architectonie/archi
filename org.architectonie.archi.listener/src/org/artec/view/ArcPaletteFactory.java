package org.artec.view;

import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.palette.PaletteDrawer;
import org.eclipse.gef.palette.ToolEntry;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.eclipse.gef.palette.CombinedTemplateCreationEntry;
import org.eclipse.gef.requests.SimpleFactory;
import org.eclipse.jface.resource.ImageDescriptor;

public class ArcPaletteFactory {
    /**
     * Crée la racine de la palette avec les outils personnalisés.
     */
    public PaletteRoot createPalette() {
        PaletteRoot paletteRoot = new PaletteRoot();

        // 1. Créer un tiroir pour les outils
        PaletteDrawer toolsDrawer = new PaletteDrawer("Outils Arc");

        // 2. Ajouter l'outil de sélection par défaut
        ToolEntry selectionTool = new org.eclipse.gef.palette.SelectionToolEntry();
        toolsDrawer.add(selectionTool);

        // 3. Ajouter un outil personnalisé (exemple : création d'un élément "ArcElement")
        CombinedTemplateCreationEntry arcElementTool =
            new CombinedTemplateCreationEntry(
                "Élément Arc",
                "Créer un nouvel élément Arc",
                new SimpleFactory(ArcJiraEvent.class),
                ImageDescriptor.createFromFile(ArcPaletteFactory.class, "icons/arc_element.gif"),
                ImageDescriptor.createFromFile(ArcPaletteFactory.class, "icons/arc_element.gif")
            );
        toolsDrawer.add(arcElementTool);

        // 4. Ajouter le tiroir à la racine de la palette
        paletteRoot.add(toolsDrawer);

        return paletteRoot;
    }
}