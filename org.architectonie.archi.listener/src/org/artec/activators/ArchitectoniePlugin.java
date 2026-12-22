package org.artec.activators;


import org.apache.commons.logging.Log;

import org.artec.com.zeromq.EventStreamSubActivator;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.eclipse.ui.plugin.AbstractUIPlugin;
import org.osgi.framework.BundleContext;


/**
 * The activator class controls the plug-in life cycle
 */
public class ArchitectoniePlugin extends AbstractUIPlugin {

	// The plug-in ID
	public static final String PLUGIN_ID = "org.architectonie.archi.listener"; //$NON-NLS-1$

	// The shared instance
	private static ArchitectoniePlugin plugin;
	

    
    private static final Log logger = ArcPluginLogger.getLogger(ArchitectoniePlugin.class);

    /** Log du plugin, exposé pour les autres classes du bundle (ex: Startup). */
    public static Log getPluginLog() {
        return logger;
    }
    
    
	
    /**
     * @return the shared instance
     */
    public static ArchitectoniePlugin getInstance() {
        return plugin;
    }
	
    
    private EventStreamSubActivator myTimeSeriesSubActivator;
    
    
	/**
	 * The constructor
	 */
	public ArchitectoniePlugin() {
	}

	@Override
	public void start(BundleContext context) throws Exception {
		super.start(context);
		plugin = this;

		// Capture précoce : tee System.out/err + buffer des lignes (Logger - Artec les rejouera à l'ouverture)
		ArcPluginLogger.installEarlyTee();

		ArcPluginLogger.start(context);
		
		// FEAT_023 et autres features : fixation des activations à l'init du plugin
		// (valeurs par défaut en dur dans artec-archi, toutes à true ; ajustables ici)
		org.artec.archi.model.feature.ArcFeatures.init();

		// Lot 4F-B2 : renderer du label Taskable conditionnel dynamique (macro ${if-tasklabel:...}).
		// Enregistré en DERNIER sur le TextRenderer : dans la boucle de stabilisation, les renderers
		// Archi natifs (Name, Properties) passent avant lui et résolvent les expressions imbriquées.
		try {
			org.artec.doma.arcon.base.ArcTaskableLabelRenderer.registerOnDefaultTextRenderer();
		} catch (Throwable t) {
			// robustesse RCP : aucune erreur d'enregistrement ne fait échouer le démarrage du plugin
			ArcPluginLogger.getLogger(ArchitectoniePlugin.class).error("Lot 4F renderer label Taskable non enregistré: " + t.getMessage(), t);
		}

		// FEAT_024 : spécialisation programmatique uniquement — la vue « (@@) Properties » partage
		// le contributorId d'Archi ; le bouton Emit est greffé en Java par ArcPropertiesEmitGraft
		// (appelé depuis ArcPropertiesView.createPropertySheetPage). Aucun enregistrement XML custom.

		// FEAT_032 : démarrage du serveur MCP embarqué (si toggle actif) + entretien du registre
		// d'ensembles de modèles ArcArchiModelRegistry (FEAT_033) via listeners IEditorModelManager.
		try {
			org.architectonie.archi.mcp.ArcMcpServerLifecycle.getInstance().start();
		} catch (Throwable t) {
			// robustesse RCP : aucune erreur MCP ne fait échouer le démarrage du plugin
			org.artec.activators.ArcPluginLogger.getLogger(ArchitectoniePlugin.class).error("FEAT_032 MCP lifecycle non démarré: " + t.getMessage(), t);
		}
		
		/*
		EditorModelManager editor = new EditorModelManager();
				
        IEditorModelManager modelManager = IEditorModelManager.INSTANCE; // IEditorModelManager.INSTANCE; // Obtenez le manager de modèle
        List<IArchimateModel> models = modelManager.getModels();
        for (IArchimateModel a_model: models)
        if (a_model != null) {
            ((ArchimateModel) a_model).eAdapters().add(new ArchiModelEntityEventListener());
        }
        */
		

		myTimeSeriesSubActivator = new EventStreamSubActivator();
		myTimeSeriesSubActivator.start(context);
		
		myTimeSeriesSubActivator.autotest();
		

		// @services : Open Web Browser
		//java.awt.Desktop.getDesktop().browse(new java.io.File("/home/vince/Bureau/documentation.html").toURI());
		try {
			org.iridium.ekko.example.ActorHierarchyExperiments.extracted("IridiumSystem");
			
			ArcIridiumManager.getInstance();
			ArcIridiumManager.getInstance().startAutoTest(); // Démarre l'autotest avec les paramètres par défaut
		}
		catch (Exception ex) {
			ex.printStackTrace();
		}

	}

	@Override
	public void stop(BundleContext context) throws Exception {
		plugin = null;
		
        
       
		
		myTimeSeriesSubActivator.stop(context);
		
		ArcPluginLogger.stop(context);
		super.stop(context);
	}

	/**
	 * Returns the shared instance
	 *
	 * @return the shared instance
	 */
	public static ArchitectoniePlugin getDefault() {
		return plugin;
	}
	
	
	


}
