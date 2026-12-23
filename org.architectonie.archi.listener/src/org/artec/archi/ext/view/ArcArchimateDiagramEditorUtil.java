package org.artec.archi.ext.view;

import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.base.abs.IArcImages;
import org.artec.doma.arcon.entities.ArcFeature;
import org.artec.editor.diagram.ArcArchiDiagramModelFactory;
import org.artec.editor.diagram.ArcModelCreationDropTargetListener;
import org.artec.editor.diagram.ArcModelCreationToolEntry;

import org.artec.view.ArcImageFactory;
import org.artec.view.ArcVisualIdentity;
import org.eclipse.gef.GraphicalViewer;
import org.eclipse.gef.palette.CombinedTemplateCreationEntry;
import org.eclipse.gef.palette.PaletteContainer;
import org.eclipse.gef.palette.PaletteEntry;
import org.eclipse.gef.palette.PaletteGroup;
import org.eclipse.gef.palette.PaletteSeparator;

import org.eclipse.ui.IEditorDescriptor;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IEditorRegistry;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.internal.registry.EditorRegistry;

import com.archimatetool.canvas.CanvasModelFactory;
import com.archimatetool.canvas.ICanvasImages;
import com.archimatetool.canvas.Messages;
import com.archimatetool.canvas.model.ICanvasPackage;
import com.archimatetool.editor.diagram.ArchimateDiagramEditor;


/**
 * 
 */
public class ArcArchimateDiagramEditorUtil {

	static Log LOGGER = ArcPluginLogger.getLogger(ArcArchimateDiagramEditorUtil.class);

	private static final Set<GraphicalViewer> DROP_TARGET_VIEWERS =
			Collections.newSetFromMap(new WeakHashMap<>());

	/**
	 * Décore la palette de l'éditeur. JAMAIS d'exception propagée : un crash de la palette
	 * ne doit pas empêcher l'ouverture/la présentation du Diagram.
	 */
	public static final void addPalette(ArchimateDiagramEditor editor) {
		try {
			doAddPalette(editor);
		} catch (Throwable t) {
			LOGGER.warn("[Palette] addPalette a échoué (ignoré : la vue reste ouverte) : " + t);
		}
	}

	/** Enregistre le drop indépendamment du marqueur de décoration de la palette. */
	static void registerArcModelDropTarget(GraphicalViewer viewer) {
		if (viewer == null) {
			LOGGER.warn("[Palette] Drop ArcModel non enregistré : graphical viewer absent");
			return;
		}
		synchronized (DROP_TARGET_VIEWERS) {
			if (DROP_TARGET_VIEWERS.contains(viewer)) {
				return;
			}
			viewer.addDropTargetListener(new ArcModelCreationDropTargetListener());
			DROP_TARGET_VIEWERS.add(viewer);
		}
	}

	private static void doAddPalette(ArchimateDiagramEditor editor) {
		if (editor==null) {
			IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
			IWorkbenchPage page = window.getActivePage();
			IEditorRegistry i_registry = PlatformUI.getWorkbench().getEditorRegistry();

			if (i_registry != null) {
				IEditorDescriptor editor_descr = i_registry.getDefaultEditor();
				String label = editor_descr.getLabel();
				String id = editor_descr.getId();
				EditorRegistry registry =  (EditorRegistry) i_registry;
				
				IEditorDescriptor[] editors = registry.getSortedEditorsFromPlugins();
				int i=0;
				while (i<editors.length && editor == null) {
					if (editors[i] instanceof ArchimateDiagramEditor) {
						editor = (ArchimateDiagramEditor) editors[i];
					}
					else {
						i++;
					}
				}
				
			}
		}
		
		if (editor != null) {
			try {
				registerArcModelDropTarget(editor.getGraphicalViewer());
			} catch (Throwable t) {
				LOGGER.warn("[Palette] Enregistrement du drop ArcModel a échoué (la palette continue) : " + t);
			}
	        // Idempotent : la racine de palette porte le marqueur " (Arc Ext.)" dès la 1re
	        // décoration (le label du groupe est réécrit plus bas en " (Arc Ext.2)", donc on
	        // ne peut pas se fier au label du groupe).
	        if (editor.getPaletteRoot().getLabel() != null
        		&& editor.getPaletteRoot().getLabel().contains(ArcVisualIdentity.EXT_NAME_EXT)) {
	        	LOGGER.warn("[Palette] palette déjà décorée pour cet éditeur, rien à faire");
	        	return;
	        }
	        for (PaletteEntry pe : editor.getPaletteRoot().getChildren()) {
	        	if (pe instanceof PaletteGroup
	        			&& (ArcVisualIdentity.EXT_NAME_EXT.equals(pe.getLabel())
	        				|| ArcVisualIdentity.EXT_PALETTE_SUBNAME_EXT.equals(pe.getLabel()))) {
	        		LOGGER.warn("[Palette] palette déjà décorée pour cet éditeur, rien à faire");
	        		return;
	        	}
	        }
	        editor.getPaletteRoot().setLabel(editor.getPaletteRoot().getLabel()+ ArcVisualIdentity.EXT_NAME_EXT);
	        PaletteContainer group = new PaletteGroup("Witness... Canvas mixing");
	        editor.getPaletteRoot().add(group);
	        //editor.getPaletteRoot().setSmallIcon(null);
	        
	        
	        PaletteEntry entry = new CombinedTemplateCreationEntry(
	                Messages.CanvasEditorPalette_2,
	                Messages.CanvasEditorPalette_0,
	                new CanvasModelFactory(ICanvasPackage.eINSTANCE.getCanvasModelBlock()),
	                ICanvasImages.ImageFactory.getImageDescriptor(ICanvasImages.ICON_CANVAS_BLOCK),
	                ICanvasImages.ImageFactory.getImageDescriptor(ICanvasImages.ICON_CANVAS_BLOCK));
	        group.add(entry);
	        editor.getPaletteRoot().add(new PaletteSeparator());
	        
	        //________________________________
	        // @FEAT_0015 -  Palette Organisée
	        
	        editor.getPaletteRoot().add(new PaletteSeparator());
	        
	        PaletteContainer arc_group = new PaletteGroup(ArcVisualIdentity.NAME);
	        editor.getPaletteRoot().add(arc_group);
	        arc_group.setLabel(ArcVisualIdentity.EXT_NAME_EXT);
	        
	        PaletteEntry entry_Create_ArcModel = new ArcModelCreationToolEntry();
	        
	        arc_group.add(entry_Create_ArcModel);
	        
	        
	        PaletteEntry entry_projectWP = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_projectWP,
	                org.artec.doma.Messages.Create_projectWP,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcProjectWorkPackage()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_PROJECT_WP),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_PROJECT_WP_2X)); 
	        
	        arc_group.add(entry_projectWP);
	        
	        // @FEAT_0013 — feature ACTIVE depuis le lot M1 (2026-12-23) : entrées palette Journey
	        // masquées si la feature est désactivée.
	        if (org.artec.archi.model.feature.ArcFeatures.isActive(
	                org.artec.archi.model.feature.ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
	        PaletteEntry entry_CreateJourney = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_JourneyCommand,
	                org.artec.doma.Messages.Create_JourneyCommand,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcJourneyCommand()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcJourney.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcJourney.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_CreateJourney);
	        }
	        
	        
	        PaletteEntry entry_Create_Agile_Feature = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_Feature,
	                org.artec.doma.Messages.Create_Feature,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcAgileFeature()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcFeature.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcFeature.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_Create_Agile_Feature);
	        
	        PaletteEntry entry_jiraEvent = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_JiraEvent,
	                org.artec.doma.Messages.Create_JiraEvent,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcJiraEvent()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_JIRA_EVENT),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_JIRA_EVENT_2X)); 
	        
	        arc_group.add(entry_jiraEvent);
	        
	        PaletteEntry entry_taskEvent = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_taskEvent,
	                org.artec.doma.Messages.Create_taskEvent,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcTaskEvent()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_TASK_EVENT),
	                ArcImageFactory.ImageFactory.getImageDescriptor(IArcImages.ICON_ARC_TASK_EVENT_2X)); 
	        
	        arc_group.add(entry_taskEvent);
	        
	        // @FEAT_0013 
	        PaletteEntry entry_CreateTask = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_TaskCommand,
	                org.artec.doma.Messages.Create_TaskCommand,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcTaskCommand()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcTask.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcTask.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_CreateTask);
	        
	        PaletteEntry entry_Create_ResourceObserver = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_ResourceObserver,
	                org.artec.doma.Messages.Create_ResourceObserver,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcFileArtefact()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcFileArterfact.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcFileArterfact.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_Create_ResourceObserver);
	        
	        PaletteEntry entry_Create_ResourceSimplObserver = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_ResourceSimplObserver,
	                org.artec.doma.Messages.Create_ResourceSimplObserver,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcSimplObservedFileArtefact()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcSimplObservedFileArtefact.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcSimplObservedFileArtefact.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_Create_ResourceSimplObserver);
	        
	        PaletteEntry entry_Create_ResourceSimplePeriObserver = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_ResourceSimplePeriObserver,
	                org.artec.doma.Messages.Create_ResourceSimplePeriObserver,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcSimplePeriObservedFileArtefact()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcSimplePeriObservedFileArtefact.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcSimplePeriObservedFileArtefact.ICON_ARC_2X)); 
	        
	        arc_group.add(entry_Create_ResourceSimplePeriObserver);
	        
	        // @FEAT_041 — lot M2 (2026-12-23) : bouton de Palette Technical Process CONSERVÉ
	        // (arbitrage utilisateur), masqué si la feature est désactivée (défaut active).
	        if (org.artec.archi.model.feature.ArcFeatures.isActive(
	                org.artec.archi.model.feature.ArcFeatureId.FEAT_041_TECHNICAL_PROCESS)) {
	        PaletteEntry entry_Create_TechnicalProcess = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.Create_TechnicalProcessCommand,
	                org.artec.doma.Messages.Create_TechnicalProcessCommand,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcTechnicalProcessCommand()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcTechnicalProcess.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcTechnicalProcess.ICON_ARC_2X));

	        arc_group.add(entry_Create_TechnicalProcess);
	        }
	        
	       
	        
	        // __________________________________________________________
	        // Find before create !
	        

	        editor.getPaletteRoot().add(new PaletteSeparator());
	        PaletteContainer arc_group_finder = new PaletteGroup(ArcVisualIdentity.EXT_PALETTE_SUBNAME);
	        editor.getPaletteRoot().add(arc_group_finder);
	        arc_group.setLabel(ArcVisualIdentity.EXT_PALETTE_SUBNAME_EXT);
	        
	         

	        
	        
	        // @FEAT_0013_2 — même gating FEAT_0013 (lot M1).
	        if (org.artec.archi.model.feature.ArcFeatures.isActive(
	                org.artec.archi.model.feature.ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
	        PaletteEntry entry_FindOrCreateJourney = new CombinedTemplateCreationEntry(
	                org.artec.doma.Messages.SearchOtherCreate_JourneyCommand,
	                org.artec.doma.Messages.SearchOtherCreate_JourneyCommand,
	                new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getUniqueArcJourneyNow_EClass()),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcJourney.ICON_ARC),
	                ArcImageFactory.ImageFactory.getImageDescriptor(ArcJourney.ICON_ARC_2X)); 
	        
	        arc_group_finder.add(entry_FindOrCreateJourney);
	        }
	        
		}

		
		
	}

	public static ArchimateDiagramEditor getActiveDiagramEditor() {
		IWorkbenchPage activePage = PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
		if (activePage != null) {
			IEditorPart activeEditor = activePage.getActiveEditor();
			if (activeEditor instanceof ArchimateDiagramEditor) {
				return (ArchimateDiagramEditor) activeEditor;
			}
		}
		return null;
	}
	
	public static final void addSubMenu(ArchimateDiagramEditor editor) {
		GraphicalViewer graphicalViewer = editor.getGraphicalViewer();
		createActions(editor, graphicalViewer);
	}
	
    /**
     * ArchimateDiagramEditor
     * Add some extra Actions - *after* the graphical viewer has been created
     */

    private static void createActions(ArchimateDiagramEditor editor, GraphicalViewer viewer) {
    	LOGGER.info("CHI.Ext. - Add SubMennu for ArcArchimateDiagramEditor.");
//    	editor.createActions(viewer);
//        
//        ActionRegistry registry = editor.getActionRegistry();
//        registry
//        IAction action;
//        
//        // Generate View For
//        action = new ArcGenerateViewAction(editor);
//        registry.registerAction(action);
//        getSelectionActions().add(action.getId());
    }
}
