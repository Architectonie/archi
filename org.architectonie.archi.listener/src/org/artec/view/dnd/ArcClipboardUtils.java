package org.artec.view.dnd;

import java.util.Arrays;

import org.eclipse.gef.GraphicalViewer;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.FileTransfer;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;

public class ArcClipboardUtils {
	
    public static String[] checkClipboardForData(Control control) {
    	String[] data = null;
    	Clipboard clipboard = new Clipboard(control.getDisplay());
        try {

            // Récupérer les données texte
            TextTransfer textTransfer = TextTransfer.getInstance();
            String textData = (String) clipboard.getContents(textTransfer);
            if (textData != null && !textData.isEmpty()) {
                System.out.println("Données texte dans le presse-papiers : " + textData);
                // Traiter les données ici
                data = new String[1] ;
                data[0] =textData;
            }

            // Récupérer les fichiers
            FileTransfer fileTransfer = FileTransfer.getInstance();
            String[] fileData = (String[]) clipboard.getContents(fileTransfer);
            if (fileData != null && fileData.length > 0) {
                System.out.println("Fichiers dans le presse-papiers : " + Arrays.toString(fileData));
                // Traiter les fichiers ici
                data = fileData;
            }
            
            // Récupérer les fichiers
            ArcUriTransfer uriTransfer = ArcUriTransfer.getInstance();
            String[] uriData = (String[]) clipboard.getContents(uriTransfer);
            if (uriData != null && uriData.length > 0) {
                System.out.println("URI dans le presse-papiers : " + Arrays.toString(uriData));
                // Traiter les fichiers ici
                data = uriData;
            }
            
 
            return data;
            
        } catch (Exception e) {
            System.err.println("Erreur lors de la récupération des données du presse-papiers : " + e.getMessage());
        } finally {
            clipboard.dispose();
        }
		return data;
    }

    public static String[] checkClipboardForData(GraphicalViewer viewer) {
    	Control control = viewer.getControl();
    	return checkClipboardForData(control);
    }

    public static String[] checkClipboardForData() {
    	
    	Display display = Display.getCurrent();
        if (display == null) {
            display = Display.getDefault();
        }
        return checkClipboardForData(display.getFocusControl());
        
    
    }
    
}
