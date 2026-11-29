package org.artec.editor.commands;

import org.apache.commons.cli.CommandLine;
import org.apache.commons.cli.Option;

import com.archimatetool.commandline.CommandLineState;
import com.archimatetool.commandline.providers.CreateEmptyModelProvider;
import com.archimatetool.model.IArchimateModel;

/**
 * Archi has no IArchimateModel createNewModel()  Command !
 * So I must do it...
 * 
 * I localise:
 *    Archi CommandLine Test : com.archimatetool.commandline.providers.CreateEmptyModelProviderTests
 *    Archi Editor Test : com.archimatetool.editor.model.impl.EditorModelManagerTests
 *    
 */
public class ArcCmdNewArchimateEmptyModel extends ArcAbstractCommand {
	
	/**
	 * See CreateEmptyModelProvider.OPTION_CREATE_EMPTY_MODEL visibility reducted
	 */
    static final String OPTION_CREATE_EMPTY_MODEL = "createEmptyModel";
    private IArchimateModel model;  // Stocker le modèle créé
    
	public ArcCmdNewArchimateEmptyModel() {
        super("Créer un modèle avec propriété personnalisée");
	}
	
    @Override
    public void execute() {
        // 1. Ajouter la commande originale (création du modèle)
        CreateEmptyModelProvider provider = new CreateEmptyModelProvider();
        CommandLineState.setModel(null);
        
        CommandLine commandLine = CommandLine.builder()
                .addOption(new Option(OPTION_CREATE_EMPTY_MODEL, null))
                .build();
        
        try {
			provider.run(commandLine);
			this.model = CommandLineState.getModel();  // Stocker le modèle
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}

        
		//        assertNotNull(model);
		//        
		//        assertNotNull(model.getAdapter(IArchiveManager.class));
		//        assertNotNull(model.getAdapter(CommandStack.class));
	} 
    
    @Override
    public void undo() {
        // Logique d'annulation si nécessaire
    }

    @Override
    public boolean canExecute() {
        return true;  // À adapter selon vos besoins
    }
    
    // Accesseur pour récupérer le modèle
    public IArchimateModel getModel() {
        return model;
    }

}
