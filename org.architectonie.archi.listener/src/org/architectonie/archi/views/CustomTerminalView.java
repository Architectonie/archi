package org.architectonie.archi.views;

import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.part.ViewPart;


public class CustomTerminalView extends ViewPart implements IArtecViewPart {

    public static final String ID = "org.architectonie.archi.views.CustomTerminalView";

    @Override
    public void createPartControl(Composite parent) {
        setPartName(ArtecViewRegistry.tabLabel(ID));
        setTitleImage(null);
        parent.setLayout(new FillLayout());

        // Ouvrir le terminal intégré d'Eclipse
        openTerminal();
    }

    private void openTerminal() {
        IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
        try {
            // Utiliser l'identifiant de la vue de terminal
            page.showView("org.eclipse.tm.terminal.view.ui.TerminalsView");
            
            // Ouvrir un terminal externe
            //Runtime.getRuntime().exec(new String[]{"x-terminal-emulator", "-e", "bash"});
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    @Override
    public void setFocus() {
        // Ne rien faire ici
    }

}