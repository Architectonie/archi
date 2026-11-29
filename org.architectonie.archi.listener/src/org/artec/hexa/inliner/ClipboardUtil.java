package org.artec.hexa.inliner;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;

public class ClipboardUtil {

    /**
     * Copie le texte dans le clipboard.
     */
    public static void copyToClipboard(String text) {
        try {
            Toolkit toolkit = Toolkit.getDefaultToolkit();
            Clipboard clipboard = toolkit.getSystemClipboard();
            clipboard.setContents(new StringSelection(text), null);
            System.out.println("(Copié dans le clipboard)");
        } catch (Exception e) {
            System.err.println("Impossible de copier dans le clipboard: " + e.getMessage());
        }
    }
}
