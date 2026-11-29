package org.artec.view.dnd;

import org.eclipse.swt.dnd.ByteArrayTransfer;
import org.eclipse.swt.dnd.TransferData;

public class ArcUriTransfer extends ByteArrayTransfer {


    private static final String MIME_TYPE_URI_LIST = "text/uri-list"; // Type MIME pour les URLs
    private static final int URI_LIST_ID = registerType(MIME_TYPE_URI_LIST);

    @Override
    protected int[] getTypeIds() {
        return new int[] { URI_LIST_ID };
    }

    @Override
    protected String[] getTypeNames() {
        return new String[] { MIME_TYPE_URI_LIST };
    }

    @Override
    protected void javaToNative(Object object, TransferData transferData) {
        // Non utilisé pour le DnD entrant
    }

    @Override
    protected Object nativeToJava(TransferData transferData) {
        // Récupérer les données natives (URL) et les convertir en String
        return super.nativeToJava(transferData);
    }

	public static ArcUriTransfer getInstance() {
		return new ArcUriTransfer();
	}

}
