package org.artec.view.perspective;


/**
 * 
 */
//public class ArcExtensionPerspective implements IPerspectiveFactory {
//	@Override
//	public void createInitialLayout(IPageLayout layout) {
//		// Définir la disposition initiale de la perspective
//		String editorArea = layout.getEditorArea();
//
//		// Ajouter une vue à gauche
//		IFolderLayout leftFolder = layout.createFolder("left", IPageLayout.LEFT, 0.25f, editorArea);
//		// leftFolder.addView("org.eclipse.ui.navigator.ProjectExplorer");
//		leftFolder.addView("com.archimatetool.editor.treeModelView");
//
//		// Ajouter votre vue personnalisée en bas
//		IFolderLayout bottomFolder = layout.createFolder("bottom", IPageLayout.BOTTOM, 0.66f, editorArea);
//		bottomFolder.addView("org.architectonie.archi.views.SimpleListenerView"); // ID de votre vue
//		bottomFolder.addView("org.architectonie.archi.views.CustomTerminalView"); // ID de votre vue
//
//	}
//}