package org.artec.doma.arcon.impl.profile;

import java.util.List;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.ArcDiagramModelArchimateObjectUtils;
import org.artec.doma.ArcDiagramModelUtils;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.editor.commands.ArcAbstractHandler;
import org.eclipse.core.commands.ExecutionEvent;
import org.eclipse.core.commands.ExecutionException;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.commands.CommandStack;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PlatformUI;

import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.editor.diagram.DiagramEditorInput;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelComponent;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;

/**
 * FEAT_005 - Specialization modification (Profile / Primary Profile) Event
 * Sourcing
 * 
 * Merge concept of - Eclipse core AbstractHandler - Eclipse GEF Command ,
 * CommanStack, CommandStackEventListener
 */
public class ProfileChangeHandler extends ArcAbstractHandler implements IProfileChangeListener {
	
	static Log LOGGER = ArcPluginLogger.getLogger(ProfileChangeHandler.class);
	public static final ProfileChangeHandler INSTANCE = new ProfileChangeHandler();
	private CommandStack commandStack;
	private ProfileChangeEventAdapter eventAdapter;

	private ProfileChangeHandler() {
		// Initialisation lazy
	}

	public void startListening() {
		if (commandStack != null) {
			return; // Déjà initialisé
		}
		// null-safe : au partOpened / init précoce, aucun modèle actif n'est encore disponible
		com.archimatetool.model.IArchimateModel activeModel = ArcArchimateViewUtils.getActiveModel();
		if (activeModel == null) {
			return;
		}
		commandStack = ArcArchimateModelUtils.getCommandStack(activeModel);
		if (commandStack != null) {
			eventAdapter = new ProfileChangeEventAdapter(this);
			commandStack.addCommandStackEventListener(eventAdapter);
		}
	}

	public void stopListening() {
		if (commandStack != null && eventAdapter != null) {
			commandStack.removeCommandStackEventListener(eventAdapter);
			commandStack = null;
			eventAdapter = null;
		}
	}

	@Override
	public Object execute(ExecutionEvent event) throws ExecutionException {
		// Exemple : Rafraîchir manuellement le DMO pour tous les éléments
		refreshAllDMO();
		return null;
	}

	@Override
	public void handleProfileChange(IArchimateElement element, IProfile oldProfile, IProfile newProfile) {
		LOGGER.info("🔹 Changement de profile sur : " + element.getName());
		if (isEligibleProfile(newProfile)) {
			activateFeatureForProfile(element, newProfile);
			refreshDMO(element, true);
		}
	}

	private boolean isEligibleProfile(IProfile profile) {
		// Exemple : Vérifier si le profile est dans une liste autorisée
		return profile != null;
	}

	private void activateFeatureForProfile(IArchimateElement element, IProfile profile) {
		// Logique métier pour activer vos fonctionnalités
		LOGGER.info("✅ Activation des fonctionnalités pour le profile : " + profile.getName());
	}

	/**
	 * Rafraichi tout les DMO concernés par cet element.
	 *   Recherche donc tout ses DMOs (dans le model Archimate de cet Element et cherchant dans tout les Diagrames du model donc..)
	 *     
	 *   
	 * @param element
	 * @ param onlyCurrentDiagram  par defaut , limite le refresh aux entités visuelles concernées mais dans le diagramme visuel courant (actif) 
	 * 
	 */
	/**
	 * Rafraîchit tous les DMO concernés par cet élément.
	 * Recherche donc tous ses DMO (dans le modèle Archimate de cet élément et dans tous les diagrammes du modèle).
	 *
	 * @param element L'élément Archimate dont les DMO doivent être rafraîchis.
	 * @param onlyCurrentDiagram Si vrai, limite le refresh aux DMO présents dans le diagramme actif.
	 */
	public void refreshDMO(IArchimateConcept element, boolean onlyCurrentDiagram) {
	    refreshDMO(element, onlyCurrentDiagram, false);
	}

	/**
	 * Lot R1 (2026-12-23) — refresh avec mode <b>forceObservable</b> : propagé jusqu'à
	 * {@code ArcProfileDecoratorUtils.applyDecoration}, qui soumet alors l'observation
	 * Observable au pool <b>Iridium</b> (manager global existant) avec observation forcée
	 * (bypass du throttle de pression). Utilisé par « Refresh Selected DMO ».
	 * La résolution (PlatformUI, parcours des DMO) reste sur le thread UI — seule l'I/O
	 * d'observation part dans le pool.
	 */
	public void refreshDMO(IArchimateConcept element, boolean onlyCurrentDiagram, boolean forceObservable) {
	    LOGGER.info("    - Start refreshing (limited to current diagram=" + onlyCurrentDiagram
	    		+ ", forceObservable=" + forceObservable + ") for " +
	                element.getClass().getSimpleName() + ":" + element.getName());

	    
	    // Local DMO

	    // Récupérer le modèle Archimate parent de l'élément
	    IArchimateModel archimateModel = element.getArchimateModel();
	    if (archimateModel == null) {
	        LOGGER.warn("No ArchimateModel found for element: " + element.getName());
	        return;
	    }

	    // Récupérer le diagramme actif (si onlyCurrentDiagram = true)
	    IArchimateDiagramModel currentDiagram = null;
	    if (onlyCurrentDiagram) {
	        currentDiagram = getActiveDiagramModel();
	        if (currentDiagram == null) {
	            LOGGER.warn("No active diagram found. Aborting refresh for current diagram only.");
	            return;
	        }
	        
	    }

	    // Parcourir tous les diagrammes du modèle
	    for (IDiagramModel diagram : archimateModel.getDiagramModels()) {
	        // Si on limite au diagramme courant, sauter les autres
	        if (onlyCurrentDiagram && diagram != currentDiagram && !(diagram instanceof IArchimateDiagramModel)) {
	            continue;
	        }

	        // List<IDiagramModelObject>  dmos = ArcDiagramModelUtils.getAllDiagramModelObjects((IArchimateDiagramModel)diagram);
	        
	        List<IDiagramModelComponent>  dm_list = ArcDiagramModelUtils.getAllDiagramModelComponents((IArchimateDiagramModel)diagram);
	        // dmaoElement.
	        // Parcourir tous les enfants du diagramme (les DMO)
	        for (IDiagramModelComponent dmc : dm_list) {
	            if (dmc instanceof IDiagramModelArchimateObject dmao) {
	                IArchimateConcept dmaoElement = ArcDiagramModelArchimateObjectUtils.getArchimateElement(dmao);
	                
	                // Vérifier si le DMO correspond à l'élément passé en paramètre
	                if (dmaoElement != null && dmaoElement.equals(element)) {
	                    LOGGER.info("Refreshing DMO: " + dmao.getName() + " (ID: " + dmao.getId() + ")");
	                    refreshSingleDMO(dmao, diagram, forceObservable);
	                }
	            }
	            else if (dmc instanceof IDiagramModelArchimateConnection dmac) {
	                IArchimateConcept dmacElement = dmac.getArchimateConcept();

	                // Vérifier si le DMO correspond à l'élément passé en paramètre
	                if (dmacElement != null && dmacElement.equals(element)) {
	                    LOGGER.info("Refreshing DMO: " + dmacElement.getName() + " (ID: " + dmacElement.getId() + ")");
	                    refreshSingleDMO(dmac, diagram, forceObservable);
	                }
	            }
	        }
	    }
	}

	/**
	 * Rafraîchit un seul DMO dans son contexte diagramme.
	 * @param dmo Le DMO à rafraîchir.
	 * @param diagram Le diagramme parent du DMO.
	 */
	private void refreshSingleDMO(IDiagramModelArchimateComponent dmo, IDiagramModel diagram) {
	    refreshSingleDMO(dmo, diagram, false);
	}

	/**
	 * Lot R1 — refreshSingleDMO avec propagation du mode <b>forceObservable</b> vers
	 * {@code ArcProfileDecoratorUtils.applyDecoration}. Corrige aussi le no-op silencieux :
	 * un éditeur introuvable est désormais tracée (warn + log vue).
	 */
	private void refreshSingleDMO(IDiagramModelArchimateComponent dmo, IDiagramModel diagram, boolean forceObservable) {
	    // 1. Récupérer l'éditeur associé au diagramme (si ouvert)
	    IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	    if (page != null) {
	        IEditorPart editor = page.findEditor(new DiagramEditorInput(diagram));
	        if (editor instanceof ArchimateDiagramEditor) {
	            ArchimateDiagramEditor diagramEditor = (ArchimateDiagramEditor) editor;
	            LOGGER.warn("@actual : Refreshed DMO in editor: " + diagramEditor.getTitle());
	            ArcProfileDecoratorUtils.applyDecoration(dmo, dmo.getArchimateConcept(), forceObservable);

	        } else {
	        	// Lot R1 — no-op silencieux corrigé : tracer l'éditeur introuvable.
	        	LOGGER.warn("Refresh DMO : éditeur non trouvé pour le diagramme de « "
	        			+ dmo.getName() + " » — rien à rafraîchir (diagramme ouvert ?)");
	        	org.artec.activators.ArcPluginLogger.logToView("Refresh DMO",
	        			"# éditeur non trouvé pour « " + dmo.getName() + " » — ouvrir le diagramme puis réessayer");
	        }
	    } else {
	    	LOGGER.warn("Refresh DMO : pas de page active — rien à rafraîchir pour « " + dmo.getName() + " »");
	    }
	}

	/**
	 * Récupère le diagramme actif (celui ouvert dans l'éditeur actif).
	 * @return Le modèle du diagramme actif, ou null si aucun n'est ouvert.
	 */
	private IArchimateDiagramModel getActiveDiagramModel() {
	    IWorkbenchPage page = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	    if (page != null) {
	        IEditorPart activeEditor = page.getActiveEditor();
	        if (activeEditor instanceof ArchimateDiagramEditor) {
	            return ((ArchimateDiagramEditor) activeEditor).getModel();
	        }
	    }
	    return null;
	}

	/**
	 * FEAT_006 - Refresh DMO (one for all)
	 */
	public void refreshAllDMO() {
		IArchimateModel model = ArcArchimateViewUtils.getActiveModel();
		if (model != null) {
			Iterable<EObject> iterable = () -> model.eAllContents();
			int count = 1;
			int over = 1;
			for (EObject element : iterable) {
				if (element instanceof IArchimateElement) {
					count++;
					LOGGER.info("  - Refreshing required : " + count + "/" + over);
					refreshDMO((IArchimateElement) element, true);
				}
				over++;
			}
		}
	}

}