package org.architectonie.archi.proprio.commander;

import org.eclipse.core.commands.AbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.handlers.HandlerUtil;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.IArchimateElement;

public class MyCommandHandler extends AbstractHandler {


    @Override
    public Object execute(ExecutionEvent event) throws ExecutionException {
        IWorkbenchWindow window = HandlerUtil.getActiveWorkbenchWindow(event);
        ISelection selection = HandlerUtil.getCurrentSelection(event);

        if (selection instanceof IStructuredSelection) {
            IStructuredSelection structuredSelection = (IStructuredSelection) selection;
            Object selectedElement = structuredSelection.getFirstElement();

            // Vérifier si l'élément sélectionné est une propriété
            if (selectedElement instanceof IProperty) {
                IProperty property = (IProperty) selectedElement;
                System.out.println("Propriété sélectionnée : " + property.getKey() + " = " + property.getValue());

                // Vous pouvez aussi accéder à l'élément parent de la propriété
                IArchimateElement element = (IArchimateElement) property.eContainer();
                System.out.println("Élément parent : " + element.getName());
            }
            // Vérifier si l'élément sélectionné est un élément ArchiMate
            else if (selectedElement instanceof IArchimateElement) {
                IArchimateElement element = (IArchimateElement) selectedElement;
                System.out.println("Élément sélectionné : " + element.getName());
            }
        }
        return null;
    }
    
    
}
