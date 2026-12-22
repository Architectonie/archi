package org.artec.editor.diagram;

import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.IArcPackage;
import org.artec.view.ArcImageFactory;
import org.eclipse.gef.Tool;
import org.eclipse.gef.palette.CombinedTemplateCreationEntry;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.ui.IEditorPart;

import com.archimatetool.editor.diagram.ICreationFactory;

/** Entrée draggable d'un modèle racine ArcModel, sans création d'objet de diagramme. */
public class ArcModelCreationToolEntry extends CombinedTemplateCreationEntry {

    private static final ArcModelTemplate TEMPLATE = new ArcModelTemplate();

    public ArcModelCreationToolEntry() {
        this(ArcImageFactory.ImageFactory.getImageDescriptor(ArcModel.ICON_ARC),
                ArcImageFactory.ImageFactory.getImageDescriptor(ArcModel.ICON_ARC_2X));
    }

    ArcModelCreationToolEntry(ImageDescriptor smallIcon, ImageDescriptor largeIcon) {
        super(ArcModel.MSG_CREATE_TOOLTIPS,
                ArcModel.MSG_CREATE_TOOLTIPS,
                TEMPLATE,
                smallIcon,
                largeIcon);
    }

    @Override
    public Tool createTool() {
        // Ne pas utiliser le CreationTool configuré par CreationToolEntry :
        // un ArcModel racine n'est pas un IDiagramModelObject.
        return new ArcModelCreationTool();
    }

    static boolean isArcModelTemplate(Object template) {
        return template == TEMPLATE;
    }

    /**
     * Marqueur de drag uniquement. isUsedFor(false) fait refuser ce template par
     * PaletteTemplateTransferDropTargetListener, laissant le drop au listener dédié.
     */
    private static final class ArcModelTemplate implements ICreationFactory {

        @Override
        public Object getNewObject() {
            throw new UnsupportedOperationException(
                    "Un ArcModel racine doit être créé par ArcArchimateViewUtils.createANewModel_andUI_it()");
        }

        @Override
        public Object getObjectType() {
            return IArcPackage.eINSTANCE.getArchimateModel();
        }

        @Override
        public boolean isUsedFor(IEditorPart editor) {
            return false;
        }
    }
}
