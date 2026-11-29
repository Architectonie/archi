package org.artec.editor.commands;

import org.artec.doma.arcon.ArcModel;

import com.archimatetool.editor.model.impl.EditorModelManager;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.impl.ArchimateModel;

/**
 * Archi has no IArchimateModel createNewModel() Command ! So I must do it...
 * 
 * I localise: Archi CommandLine Test :
 * com.archimatetool.commandline.providers.CreateEmptyModelProviderTests Archi
 * Editor Test : com.archimatetool.editor.model.impl.EditorModelManagerTests
 * 
 */
public class ArcCmdNewArchimateEmptyModelViewableCommand extends ArcAbstractCommand {

	/**
	 * See CreateEmptyModelProvider.OPTION_CREATE_EMPTY_MODEL visibility reducted
	 */
	static final String OPTION_CREATE_EMPTY_MODEL = "createEmptyModel";
	private IArchimateModel model; // Stocker le modèle créé
	private ArcModel arcModel = null;

	public ArcCmdNewArchimateEmptyModelViewableCommand() {
		super("Créer un modèle avec propriété personnalisée");
	}

	@Override
	public void execute() {
		// 1. Ajouter la commande originale (création du modèle)
		model = (ArchimateModel) EditorModelManager.INSTANCE.createNewModel();
		arcModel = new ArcModel(model);
	}

	@Override
	public void undo() {
		// Logique d'annulation si nécessaire
	}

	@Override
	public boolean canExecute() {
		return true; 
	}

	// Accesseur pour récupérer le modèle
	public IArchimateModel getModel() {
		return model;
	}

	public ArcModel getArcModel() {
		return arcModel;
	}

}
