package org.architectonie.archi.views.listen;


import org.architectonie.archi.views.ArtecViewDefinition;
import org.architectonie.archi.views.ArtecViewRegistry;
import org.eclipse.jface.action.Action;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.views.IViewDescriptor;

public class ToggleViewAction extends Action {

    private IWorkbenchPage page;
    private IViewDescriptor viewDescriptor;

    public ToggleViewAction(IWorkbenchPage page, IViewDescriptor viewDescriptor) {
        super(label(viewDescriptor), AS_CHECK_BOX);
        this.page = page;
        this.viewDescriptor = viewDescriptor;
        setChecked(isViewVisible());
    }

    private static String label(IViewDescriptor viewDescriptor) {
        return ArtecViewRegistry.findByViewId(viewDescriptor.getId())
                .map(ArtecViewDefinition::menuLabel)
                .orElse(viewDescriptor.getLabel());
    }

    private boolean isViewVisible() {
        return page.findView(viewDescriptor.getId()) != null;
    }

    @Override
    public void run() {
        try {
            if (isChecked()) {
                page.showView(viewDescriptor.getId());
            } else {
                page.hideView(page.findView(viewDescriptor.getId()));
            }
        } catch (PartInitException e) {
            e.printStackTrace();
        }
    }
}
