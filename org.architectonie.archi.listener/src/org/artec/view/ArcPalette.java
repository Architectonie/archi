package org.artec.view;

import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.gef.palette.CombinedTemplateCreationEntry;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.gef.requests.SimpleFactory;
import org.eclipse.gef.tools.CreationTool;

import com.archimatetool.editor.diagram.ArchimateDiagramModelFactory;
import com.archimatetool.editor.diagram.PaletteKeyHandler;
import com.archimatetool.editor.ui.ArchiLabelProvider;

/**
 * @deprecated
 */
public class ArcPalette extends PaletteRoot {

    public ArcPalette() {
        // Création d'une factory pour ArcJiraEvent
        SimpleFactory factory = new SimpleFactory(ArcJiraEvent.class) {
            @Override
            public Object getNewObject() {
                return new ArcJiraEvent();
            }
        };

        // Création de l'entrée dans la palette
        ToolEntry toolEntry = createElementCreationToolEntry(
            "Jira Event",          // Nom affiché dans la palette
            factory, // Description
            "Create a Jira Event"
        );

        toolEntry.setToolClass(CreationTool.class);
        this.add(toolEntry);
    }
    
    // --------------------------------------------------------------------------------------------
    // Convenience methods
    // --------------------------------------------------------------------------------------------

    private ToolEntry createElementCreationToolEntry(String defaultName, SimpleFactory factory, String description) {
        ToolEntry entry = new CombinedTemplateCreationEntry(
        		defaultName,
                description,
                factory,
                ArchiLabelProvider.INSTANCE.getImageDescriptor(null),
                ArchiLabelProvider.INSTANCE.getImageDescriptor(null));
        
        //PaletteKeyHandler.setKeyBinding(entry, eClass.getName());
        
        return entry;
    }
    
    private ToolEntry createElementCreationToolEntry_of_Archi(EClass eClass, String description) {
        ToolEntry entry = new CombinedTemplateCreationEntry(
                ArchiLabelProvider.INSTANCE.getDefaultName(eClass),
                description,
                new ArchimateDiagramModelFactory(eClass),
                ArchiLabelProvider.INSTANCE.getImageDescriptor(eClass),
                ArchiLabelProvider.INSTANCE.getImageDescriptor(eClass));
        
        PaletteKeyHandler.setKeyBinding(entry, eClass.getName());
        
        return entry;
    }
}