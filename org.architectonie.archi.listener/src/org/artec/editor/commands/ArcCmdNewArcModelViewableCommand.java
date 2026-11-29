package org.artec.editor.commands;

import org.artec.commands.ArcCmdArchiPropertiesSetNaturalID;
import org.artec.commands.ArcCmdArchiPropertiesSetNaturalNamespace;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.abs.ArcNaming;
import org.eclipse.gef.commands.Command;



public class ArcCmdNewArcModelViewableCommand extends ArcCompoundCommandAbstract {

	public ArcCmdNewArcModelViewableCommand() {
		super("Créer un archimate modèle (via CmdLine Provider), puis avec propriété personnalisée");

		// assertNotNull(model);
		//
		// assertNotNull(model.getAdapter(IArchiveManager.class));
		// assertNotNull(model.getAdapter(CommandStack.class));

		// EditorModelManagerTests
		Command createModelCommand = new ArcCmdNewArchimateEmptyModelViewableCommand();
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
		ArcCmdNewArchimateEmptyModelViewableCommand createModelCommand = (ArcCmdNewArchimateEmptyModelViewableCommand) getCommands()
				.get(0);
		ArcModel model = createModelCommand.getArcModel();

		// Ajouter et exécuter la commande d'ajout de propriété
		if (model != null) {
			ArcAbstractCommand addNaturalIDCommand = new ArcCmdArchiPropertiesSetNaturalID(model.getArchimateModel(), model.getArchimateModel().getName());
			add(addNaturalIDCommand);
			addNaturalIDCommand.execute(); // Exécuter immédiatement
			ArcAbstractCommand addNaturalNamespaceCommand = new ArcCmdArchiPropertiesSetNaturalNamespace(model.getArchimateModel(), ArcNaming.DEFAULT_NAMESPACE);
			add(addNaturalNamespaceCommand);
			addNaturalNamespaceCommand.execute(); // Exécuter immédiatement
		}
	}
}
