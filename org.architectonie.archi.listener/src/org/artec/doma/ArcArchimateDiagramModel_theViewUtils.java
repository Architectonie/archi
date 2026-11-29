package org.artec.doma;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.editor.commands.ArcAbstractCommand;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.commands.Command;
import org.eclipse.gef.commands.CommandStack;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IFolder;

/**
 * 
 * See EditorModelManager See ArchimateTestModel
 */
public class ArcArchimateDiagramModel_theViewUtils {

	static Log LOGGER = ArcPluginLogger.getLogger(ArcArchimateDiagramModel_theViewUtils.class);

	/**
	 * Create and add a new blank ArchimateDiagramModel adding it to its default
	 * folder
	 */
	public static IArchimateDiagramModel addNewArchimateDiagramModel(IArchimateModel model) {
		IArchimateDiagramModel dm = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
		model.getDefaultFolderForObject(dm).getElements().add(dm);
		return dm;
	}

	public static IArchimateDiagramModel getOrCreateView(IArchimateModel model, String viewName) {
		IFolder diagramsFolder = model.getFolder(FolderType.DIAGRAMS);

		// Vérifier si la vue existe déjà
		for (EObject element : diagramsFolder.getElements()) {
			if (element instanceof IArchimateDiagramModel diagram && viewName.equals(diagram.getName())) {
				LOGGER.info("The view '" + viewName + "' was retrieved and returned.");
				return diagram;
			}
		}

		LOGGER.info("The view '" + viewName + "' was not found. Creating it...");

		// Créer la commande
		AddDiagramCommand cmd = new ArcArchimateDiagramModel_theViewUtils.AddDiagramCommand(diagramsFolder, viewName);

		// Récupérer le CommandStack de GEF
		CommandStack commandStack = getCommandStackFor(diagramsFolder);
		if (commandStack != null) {
			commandStack.execute(cmd);
			return cmd.getDiagram();
		} else {
			// Fallback : Créer et ajouter directement
			IArchimateDiagramModel newView = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
			newView.setName(viewName);
			diagramsFolder.getElements().add(newView);
			return newView;
		}
	}

	// Méthode utilitaire pour récupérer le CommandStack de GEF
	private static CommandStack getCommandStackFor(IFolder folder) {
		Object adapter = folder.getAdapter(CommandStack.class);
		if (adapter instanceof CommandStack) {
			return (CommandStack) adapter;
		}
		return null;
	}
	
	
	public static IArchimateDiagramModel getOrCreateViewInDirectory(IArchimateModel model, String viewName, String... pathSegments) {
	    IFolder currentFolder = model.getFolder(FolderType.DIAGRAMS);

	    // Naviguer ou créer les sous-dossiers
	    for (String segment : pathSegments) {
	        IFolder subFolder = currentFolder.getFolders().stream()
	            .filter(f -> segment.equals(f.getName()))
	            .findFirst()
	            .orElse(null);

	        if (subFolder == null) {
	            subFolder = createFolderWithCommand(currentFolder, segment, FolderType.USER);
	        }
	        currentFolder = subFolder;
	    }

	    // Vérifier si la vue existe déjà dans le dossier final
	    for (EObject element : currentFolder.getElements()) {
	        if (element instanceof IArchimateDiagramModel diagram && viewName.equals(diagram.getName())) {
	            LOGGER.info("The view '" + viewName + "' was retrieved and returned.");
	            return diagram;
	        }
	    }

	    LOGGER.info("The view '" + viewName + "' was not found. Creating it in directory: " + String.join("/", pathSegments));

	    // Créer et exécuter la commande pour ajouter la vue
	    AddDiagramCommand cmd = new AddDiagramCommand(currentFolder, viewName);
	    CommandStack commandStack = getCommandStackFor(currentFolder);
	    if (commandStack != null) {
	        commandStack.execute(cmd);
	        return cmd.getDiagram();
	    } else {
	        // Fallback
	        IArchimateDiagramModel newView = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
	        newView.setName(viewName);
	        currentFolder.getElements().add(newView);
	        return newView;
	    }
	}


	
	
	// Méthode utilitaire pour créer un dossier avec une commande GEF
	private static IFolder createFolderWithCommand(IFolder parentFolder, String folderName, FolderType folderType) {
	    // Créer le dossier directement (sans commande)
	    IFolder newFolder = IArchimateFactory.eINSTANCE.createFolder();
	    newFolder.setName(folderName);
	    newFolder.setType(folderType);

	    // Essayer d'utiliser CommandStack si disponible
	    CommandStack commandStack = getCommandStackFor(parentFolder);
	    if (commandStack != null) {
	        Command createFolderCmd = new Command("Create Folder: " + folderName) {
	            @Override
	            public void execute() {
	                parentFolder.getFolders().add(newFolder);
	            }

	            @Override
	            public void undo() {
	                parentFolder.getFolders().remove(newFolder);
	            }
	        };
	        commandStack.execute(createFolderCmd);
	    } else {
	        // Fallback : Ajouter directement
	        parentFolder.getFolders().add(newFolder);
	    }

	    // Retourner le dossier créé
	    return newFolder;
	}
	
	
	
	/**
	 * Commande pour ajouter un diagramme à un dossier voir CommandLine
	 **/
	public static class AddDiagramCommand extends ArcAbstractCommand {
		private final IFolder parentFolder;
		private final String diagramName;
		private IArchimateDiagramModel diagram;
		private boolean wasAdded = false;

		public AddDiagramCommand(IFolder parentFolder, String diagramName) {
			this.parentFolder = parentFolder;
			this.diagramName = diagramName;
			setLabel("Add Diagram: " + diagramName);
		}

		@Override
		public void execute() {
			// Créer le diagramme
			diagram = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
			diagram.setName(diagramName);

			// Ajouter au dossier parent
			parentFolder.getElements().add(diagram);
			wasAdded = true;
		}

		@Override
		public void undo() {
			if (wasAdded && diagram != null) {
				parentFolder.getElements().remove(diagram);
			}
		}

		@Override
		public void redo() {
			if (diagram != null) {
				parentFolder.getElements().add(diagram);
			}
		}

		// Méthode pour récupérer le diagramme créé
		public IArchimateDiagramModel getDiagram() {
			return diagram;
		}
	}

}
