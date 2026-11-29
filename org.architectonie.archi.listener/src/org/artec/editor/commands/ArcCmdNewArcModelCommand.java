package org.artec.editor.commands;

import org.eclipse.gef.commands.Command;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProperty;

public class ArcCmdNewArcModelCommand extends ArcCompoundCommandAbstract {

	private final IProperty property;

	public ArcCmdNewArcModelCommand(IProperty property) {
		super("Créer un archimate modèle (via CmdLine Provider), puis avec propriété personnalisée");
		this.property = property;

		// assertNotNull(model);
		//
		// assertNotNull(model.getAdapter(IArchiveManager.class));
		// assertNotNull(model.getAdapter(CommandStack.class));

		// EditorModelManagerTests
		Command createModelCommand = new ArcCmdNewArchimateEmptyModel();
		add(createModelCommand);

		// 2. Ajouter la commande d'ajout de propriété (après exécution de la première
		// commande)
		// Comme on ne peut pas accéder au modèle avant l'exécution, on utilise un
		// listener ou on surcharge add/execute.
		// Ici, on va surcharger la méthode execute() de la CompoundCommand pour gérer
		// l'ordre.
	}

	@Override
	public void execute() {
		// Exécuter la première commande (création du modèle)
		super.execute();

		// Récupérer le modèle depuis la première commande
		ArcCmdNewArchimateEmptyModel createModelCommand = (ArcCmdNewArchimateEmptyModel) getCommands().get(0);
		IArchimateModel model = createModelCommand.getModel();

		// Ajouter et exécuter la commande d'ajout de propriété
		if (model != null) {
			ArcCmdAddCustomPropertyCommand addPropertyCommand = new ArcCmdAddCustomPropertyCommand(model, property);
			add(addPropertyCommand);
			addPropertyCommand.execute(); // Exécuter immédiatement
		}
	}
}
