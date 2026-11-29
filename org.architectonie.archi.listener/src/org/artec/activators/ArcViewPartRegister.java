package org.artec.activators;

import java.util.List;
import java.util.Map;

import org.apache.commons.logging.Log;
import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.artec.doma.ArcArchiProfileUtils;
import org.artec.doma.ArcDiagramModelObjectUtils;
import org.artec.doma.OldVexGroupingPopupMenuContributor;
import org.artec.doma.arcon.impl.profile.ArcProfileDecoratorUtils;
import org.artec.view.ArcPaletteView;
import org.artec.view.dnd.ArcUriDNDropSupport;
import org.eclipse.emf.common.util.EList;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkbenchWindow;
import org.eclipse.ui.PlatformUI;

import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProfiles;
import com.archimatetool.model.util.ArchimateModelUtils;

public class ArcViewPartRegister {

	private static IPartListener partListener;
	private static final Log LOGGER = ArcPluginLogger.getLogger(ArcViewPartRegister.class);

	/**
	 * Enregistre un écouteur pour les éditeurs ouverts.
	 * 
	 * @param window2
	 */
	public static void registerPartListener(IWorkbenchWindow window2) {
		partListener = new ArcPartListener() {
			@Override
			public void partOpened(IWorkbenchPart part) {
				handleEditorOpened(part);
			}

		};

		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		if (window != null) {
			IWorkbenchPage page = window.getActivePage();
			if (page != null) {
				page.addPartListener(partListener);
			}
		}
	}

	/**
	 * Retire l'écouteur des éditeurs.
	 */
	public static void unregisterPartListener() {
		IWorkbenchWindow window = PlatformUI.getWorkbench().getActiveWorkbenchWindow();
		if (window != null) {
			IWorkbenchPage page = window.getActivePage();
			if (page != null) {
				page.removePartListener(partListener);
			}
		}
	}

	/**
	 * Gère l'ouverture d'un éditeur Archi.
	 * 
	 * @param part La partie (éditeur) ouverte.
	 */

	/** Unwrap e4 : le part reçu par IPartListener est un CompatibilityPart ; renvoie la vraie part. */
	private static IWorkbenchPart unwrap(IWorkbenchPart part) {
		if (part instanceof org.eclipse.ui.internal.e4.compatibility.CompatibilityPart cp && cp.getPart() != null) {
			return cp.getPart();
		}
		return part;
	}

	private static void handleEditorOpened(IWorkbenchPart part) {
		part = unwrap(part);
		LOGGER.warn("Part 1 is:" + part.getTitle() + " - " + part.getSite().getRegisteredName());
		if (part instanceof ArchimateDiagramEditor) {
			ArchimateDiagramEditor editorPart = (ArchimateDiagramEditor) part;
			OldVexGroupingPopupMenuContributor.register(editorPart.getGraphicalViewer());
			ArcGroupingPopupMenuContributor.register(editorPart.getGraphicalViewer());
			ArcConceptPopupMenuContributor.register(editorPart.getGraphicalViewer());
		}
		if (part instanceof ArcPaletteView) {
			LOGGER.warn("The Arc Palette try to emerge...");
		} else {
			LOGGER.error("Umable to handle all ArchimateDiagramEditor Vince Extensions...");
		}

	}

	/**
	 * Décore la palette des éditeurs de diagrammes DÉJÀ ouverts dans la fenêtre
	 * (vues restaurées au démarrage : leur partOpened a eu lieu avant l'enregistrement
	 * de notre ArcPartListener). Ne propage jamais rien.
	 */
	/** Viewers déjà décorés (palette + menus contextuels) — garde anti-doublon. */
	private static final java.util.Set<org.eclipse.gef.EditPartViewer> DECORATED_VIEWERS =
			java.util.Collections.newSetFromMap(new java.util.WeakHashMap<>());

	public static void decorateOpenDiagramEditors(IWorkbenchWindow window) {
		if (window == null) {
			return;
		}
		for (IWorkbenchPage page : window.getPages()) {
			for (IEditorPart editor : page.getEditors()) {
				IWorkbenchPart part = unwrap(editor);
				if (part instanceof ArchimateDiagramEditor diagramEditor) {
					try {
						org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil.addPalette(diagramEditor);
						org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil.addSubMenu(diagramEditor);
						org.eclipse.gef.EditPartViewer viewer = diagramEditor.getGraphicalViewer();
						if (viewer != null && DECORATED_VIEWERS.add(viewer)) {
							ArcConceptPopupMenuContributor.register(viewer);
							ArcGroupingPopupMenuContributor.register(viewer);
						}
					} catch (Throwable t) {
						LOGGER.warn("[Palette] décoration d'un éditeur déjà ouvert a levé (ignoré) : " + t);
					}
				}
			}
		}
	}

	/**
	 * Décore les éditeurs déjà ouverts, avec quelques retries bornés (les vues restaurées
	 * au démarrage peuvent terminer leur création après earlyStartup).
	 */
	public static void decorateOpenDiagramEditorsWithRetry(IWorkbenchWindow window) {
		decorateOpenDiagramEditors(window);
		retryDecorate(window, 0);
	}

	private static void retryDecorate(final IWorkbenchWindow window, final int attempt) {
		if (attempt >= 10) {
			return;
		}
		org.eclipse.swt.widgets.Display.getDefault().timerExec(1000,
				() -> retryDecorate(window, attempt + 1));
	}

	public static class ArcPartListener implements IPartListener {

		/**
		 * @VVBO:Extension
		 */
		@Override
		public void partOpened(IWorkbenchPart p_part) {
			IWorkbenchPart part = unwrap(p_part);
			LOGGER.info("@VBO:Extension : IWorkbenchPart Normally Opened :" + part.getTitle() + " - "
					+ part.getSite().getRegisteredName() + " (class=" + part.getClass().getSimpleName() + ")");
			if (part instanceof ArchimateDiagramEditor) {
				LOGGER.info("                IWorkbenchPart Normally Opened - ArchimateDiagramEditor !");

				ArchimateDiagramEditor editorPart = (ArchimateDiagramEditor) part;
				// OldVexGroupingPopupMenuContributor.register(editorPart.getGraphicalViewer());

				ArcConceptPopupMenuContributor.register(editorPart.getGraphicalViewer());
				ArcGroupingPopupMenuContributor.register(editorPart.getGraphicalViewer());
			}
			if (part instanceof ArchimateDiagramEditor editorPart) {
				try {
					ArcArchimateDiagramEditorUtil.addPalette(editorPart);
					ArcArchimateDiagramEditorUtil.addSubMenu(editorPart);
				} catch (Throwable t) {
					// Un crash de la palette/sous-menu ne doit JAMAIS empêcher l'ouverture du Diagram
					LOGGER.warn("[Palette] addPalette/addSubMenu a levé (ignoré : la vue s'ouvre quand même) : " + t);
				}
				
				Display.getDefault().asyncExec(() -> {
					ArchimateDiagramEditor editor = (ArchimateDiagramEditor) part;
					Control control = editor.getGraphicalViewer().getControl();
					ArcUriDNDropSupport.enableURIDrop(editorPart.getGraphicalViewer());

					// ArcUriDNDropSupport.enableManualDnD(editor.getGraphicalViewer());

					// ArcUriDNDropSupport.enableExternalDrop(editor.getGraphicalViewer());

				});
			}

		}

		@Override
		public void partClosed(IWorkbenchPart part) {
			LOGGER.info("Partie fermée : " + part.getTitle());
		}

		@Override
		public void partActivated(IWorkbenchPart part) {
			System.out.println("Partie activée : " + part.getTitle());
			LOGGER.info("@VBO:Extension : IWorkbenchPart Normally partActivated :" + part.getTitle() + " - "
					+ part.getSite().getRegisteredName());
			if (part instanceof ArchimateDiagramEditor) {
				LOGGER.info("                IWorkbenchPart Normally partActivated - ArchimateDiagramEditor !");

				ArchimateDiagramEditor editorPart = (ArchimateDiagramEditor) part;

				IArchimateDiagramModel diagramModel = editorPart.getModel();
				if (diagramModel == null) {
					LOGGER.info("partActivated: éditeur sans modèle encore (init en cours), ignoré");
					return;
				}

				Map<IProfile, List<IProfiles>> orofile_map = ArchimateModelUtils
						.findProfilesUsage(diagramModel.getArchimateModel());

				// FEAT_004 - Simple Observability (before Complex one)
				// Parcourir tous les DMO du diagramme
				for (IDiagramModelObject dmo : diagramModel.getChildren()) {

					if (dmo instanceof IDiagramModelArchimateObject) {
						IDiagramModelArchimateObject dmao = (IDiagramModelArchimateObject) dmo;
						// Chercher si mes propres Profiles (attachés aux entités) identifiés par leur
						// ConcepType et leur Name sont dans les Profiles connus de

						IArchimateElement concept = ArcDiagramModelObjectUtils.getArchimateElement(dmao);

						EList<IProfile> profiles_from_archi_model = ArcDiagramModelObjectUtils.getArchimateElement(dmao)
								.getProfiles();
						if (profiles_from_archi_model != null && profiles_from_archi_model.size() > 0) {
							List<IProfile> filtred_identied_profiles = ArcArchiProfileUtils
									.findMatchingProfiles(profiles_from_archi_model, ArcArchiProfileUtils.ARC_PROFILES);

							if (filtred_identied_profiles != null && filtred_identied_profiles.size() == 1) {
								// DEfine the Entity as if it was a model to follow ....
								IProfile mainArcProfile = filtred_identied_profiles.get(0);
								// FEAT_005 - Specialization modification (Profile / Primary Profile) Event Sourcing
								LOGGER.info("°°°°°°   Youpi for :" + dmao.getName());
								ArcProfileDecoratorUtils.applyDecoration(dmao, concept);

								}
							}

						}
					}
					// Récupérer le Shell principal
					// Shell shell =
					// PlatformUI.getWorkbench().getActiveWorkbenchWindow().getShell();
					// Activer le DropTarget global
					// ArcUriDNDropSupport.enableGlobalURIDrop(shell);
				}
				//
			}

		@Override
		public void partBroughtToTop(IWorkbenchPart part) {
			// TODO Auto-generated method stub
			
		}

		@Override
		public void partDeactivated(IWorkbenchPart part) {
			// TODO Auto-generated method stub
			
		}
	



	}
}
