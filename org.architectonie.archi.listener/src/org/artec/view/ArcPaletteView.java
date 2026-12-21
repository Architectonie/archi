package org.artec.view;

import org.architectonie.archi.views.ArtecViewRegistry;
import org.architectonie.archi.views.IArtecViewPart;
import org.eclipse.gef.palette.PaletteRoot;
import org.eclipse.gef.ui.palette.PaletteViewer;
import org.eclipse.gef.ui.parts.AbstractEditPartViewer;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;
import com.archimatetool.editor.diagram.IArchimateDiagramEditor;

public class ArcPaletteView extends ViewPart implements IArtecViewPart {
    public static final String ID = "org.artec.view.ArcPaletteView";

    private PaletteViewer paletteViewer;
    private ArcPaletteFactory paletteFactory;

    @Override
    public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        // 1. Initialiser la fabrique de palette
        paletteFactory = new ArcPaletteFactory();

        // 2. Créer le PaletteViewer
        paletteViewer = new PaletteViewer();
        paletteViewer.createControl(parent);

        // 3. Définir la palette à partir de la fabrique
        PaletteRoot paletteRoot = paletteFactory.createPalette();
        paletteViewer.setPaletteRoot(paletteRoot);

        // 4. Synchroniser avec l'éditeur actif (si disponible)
        syncWithActiveEditor();

        // 5. Écouter les changements d'éditeur actif
        getSite().getPage().addPartListener(new IPartListener() {
            @Override
            public void partActivated(IWorkbenchPart part) {
                if (part instanceof IArchimateDiagramEditor) {
                    syncWithActiveEditor();
                }
            }

			@Override
			public void partBroughtToTop(IWorkbenchPart part) {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void partClosed(IWorkbenchPart part) {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void partDeactivated(IWorkbenchPart part) {
				// TODO Auto-generated method stub
				
			}

			@Override
			public void partOpened(IWorkbenchPart part) {
				// TODO Auto-generated method stub
				
			}
        });
    }

    /**
     * Synchronise la palette avec l'éditeur ArchiMate actif.
     */
    private void syncWithActiveEditor() {
        IArchimateDiagramEditor editor = getActiveArchiEditor();
        if (editor != null) {
            paletteViewer.setEditDomain(((AbstractEditPartViewer) editor).getEditDomain());
        }
    }

    /**
     * Récupère l'éditeur ArchiMate actif.
     */
    private IArchimateDiagramEditor getActiveArchiEditor() {
        IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
        if (window != null) {
            IWorkbenchPage page = window.getActivePage();
            if (page != null) {
                IWorkbenchPart activeEditor = page.getActiveEditor();
                if (activeEditor instanceof IArchimateDiagramEditor) {
                    return (IArchimateDiagramEditor) activeEditor;
                }
            }
        }
        return null;
    }

    @Override
    public void setFocus() {
        paletteViewer.getControl().setFocus();
    }
}