package org.artec.editor.diagram;

import java.util.ArrayList;
import java.util.List;

import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.ArcTechnicalProcess;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.observable.base.ArcSimplePeriObservedFileArtefact;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.aspects.base.taskable.ArcTask;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfTask;
import org.artec.doma.arcon.entities.ArcFeature;
import org.artec.doma.arcon.impl.ArcAdaptationException;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.view.dnd.ArcClipboardUtils;

/**
 * This program and the accompanying materials
 * are made available under the terms of the License
 * which accompanies this distribution in the file LICENSE.txt
 */

import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.emf.ecore.EClass;
import org.soe.accroc.ArcAccrocheurUtil;
import org.soe.accroc.IAccrocheur;

import com.archimatetool.editor.ArchiPlugin;
import com.archimatetool.editor.diagram.ArchimateDiagramModelFactory;
import com.archimatetool.editor.diagram.ICreationFactory;
import com.archimatetool.editor.preferences.IPreferenceConstants;
import com.archimatetool.editor.ui.ColorFactory;
import com.archimatetool.editor.ui.factory.IGraphicalObjectUIProvider;
import com.archimatetool.editor.ui.factory.ObjectUIFactory;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;

/**
 * Artec Diagram Model Factory for creating objects from the Palette in the
 * Archimate Diagram Editor (Extension)
 * 
 * @author Vince
 */
public class ArcArchiDiagramModelFactory extends ArchimateDiagramModelFactory implements ICreationFactory {

	public ArcArchiDiagramModelFactory(EClass template, Object property) {
		super(template, property);
	}

	public ArcArchiDiagramModelFactory(EClass template) {
		super(template);

	}

	/**
	 * Factory method for creating a new IDiagramModelArchimateObject for an
	 * IArchimateElement
	 * 
	 * @param element
	 * @return a new IDiagramModelArchimateObject
	 */
	public static IDiagramModelArchimateObject createDiagramModelArchimateObject(IArchimateElement element) {
		IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
		dmo.setArchimateElement(element);
		// Figure Type
		dmo.setType(ArchiPlugin.getInstance().getPreferenceStore()
				.getInt(IPreferenceConstants.DEFAULT_FIGURE_PREFIX + element.eClass().getName()));

		// Add new bounds with a default user size
		IGraphicalObjectUIProvider provider = (IGraphicalObjectUIProvider) ObjectUIFactory.INSTANCE.getProvider(dmo);
		Dimension size = provider.getDefaultSize();
		dmo.setBounds(0, 0, size.width, size.height);

		dmo.setTextPosition(provider.getDefaultTextPosition());
		dmo.setTextAlignment(provider.getDefaultTextAlignment());

		// Set user default colors as set in prefs
		ColorFactory.setDefaultColors(dmo);

		// Gradient
		dmo.setGradient(ArchiPlugin.getInstance().getPreferenceStore().getInt(IPreferenceConstants.DEFAULT_GRADIENT));

		return dmo;
	}

	/**
	 * Factory method for creating a new IDiagramModelArchimateConnection for an
	 * IRelationship
	 * 
	 * @param element
	 * @return a new IDiagramModelArchimateConnection
	 */
	public static IDiagramModelArchimateConnection createDiagramModelArchimateConnection(
			IArchimateRelationship relation) {
		IDiagramModelArchimateConnection connection = IArchimateFactory.eINSTANCE
				.createDiagramModelArchimateConnection();
		connection.setArchimateRelationship(relation);

		IGraphicalObjectUIProvider provider = (IGraphicalObjectUIProvider) ObjectUIFactory.INSTANCE
				.getProvider(connection);
		connection.setTextAlignment(provider.getDefaultTextAlignment());

		// Set user default colors as set in prefs
		ColorFactory.setDefaultColors(connection);

		return connection;
	}

	@Override
	public Object getNewObject() {
		Object fromArchi = null;
		try {
			fromArchi = super.getNewObject();
		} catch (ClassCastException cex) {
			fromArchi = ArcArchimateViewUtils.createArcModel_but_Vieweable_via_Command();

		}
		if (fromArchi instanceof IDiagramModelArchimateObject) {
			IDiagramModelArchimateObject dmo = (IDiagramModelArchimateObject) fromArchi;
			IArchimateElement archiElement = dmo.getArchimateElement();

			// 3. Lire le marqueur depuis ... le TEMPLATE !!!!

			String type = IArcPackage.eINSTANCE.getArcEClassMarker((EClass) getObjectType(),
					IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE);

			if (type != null) {
				System.out.println("Arc-EClass Marker: " + type); // Affiche "DEFAULT_MARKER"

				IArcLightOn newArcon = null;

				switch (type) {
				case ArcModel.ARC_TYPE:
					dmo.setFillColor("#E68ECF");
					dmo.setLineColor("#6996B8");
					dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
					dmo.setLineWidth(3);
					break;

				case ArcFeature.ARC_TYPE:
					// @Feature(FEAT_003_1.2 - Feature as Arc Application Function)
					newArcon = ArcFeature.createArcon(archiElement, dmo);
					break;
				case IArcPackage.ARC_TYPE__JIRA_EVENT:
					newArcon = new ArcJiraEvent();
					((ArcJiraEvent) newArcon).registryAndSynchronizeProperties(archiElement);
					dmo.setFillColor("#E68ECF");
					dmo.setLineColor("#6996B8");
					dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
					dmo.setLineWidth(3);
					break;
				case IArcPackage.ARC_TYPE__PROJECT_WP:
					newArcon = ArcProjectWorkPackage.createArcon(archiElement, dmo);

//					((ArcProjectWorkPackage) newArcon).registryAndSynchronizeProperties(archiElement);
//					dmo.setFillColor("#A55BF0");
//					dmo.setLineColor("#441A6E");
//					dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
//					dmo.setLineWidth(3);
					break;
				case ArcFileArterfact.ARC_TYPE:
					newArcon = new ArcFileArterfact(archiElement);
					newArcon.setProperty(ArcFileArterfact.PROPERTY_URI,
							"file:///Pluton/vince/MyPIMS/MyData/_Vince/.perso/");
					dmo.setFillColor("#16912B");
					dmo.setLineColor("#3A7844");
					dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
					dmo.setLineWidth(3);
					break;
				case ArcJourney.ARC_TYPE:
					// @FEAT_0013
					newArcon = ArcControllerOfJourney.createArcon(archiElement, dmo);
					break;
				case ArcJourney.ARC_SUBTYPE_UNIQ_DAILY_JOURNEY:
					// @FEAT_0013_2
					// First Time - a journey in a model could be unique - should be - must be....
					// Try to find a model one !
					newArcon = ArcControllerOfJourney.createDMOOnArcon_Cmd(dmo, archiElement);
			
					break;
					
				case ArcSimplObservedFileArtefact.ARC_TYPE:
					newArcon = ArcSimplObservedFileArtefact.createArcon(archiElement, dmo);

					break;
				case ArcTechnicalProcess.ARC_TYPE:
					newArcon = ArcTechnicalProcess.createArcon(archiElement, dmo);
					break;
				case ArcSimplePeriObservedFileArtefact.ARC_TYPE:
					newArcon = ArcSimplePeriObservedFileArtefact.createArcon(archiElement, dmo);

					break;
				case ArcTask.ARC_TYPE:
					newArcon = ArcControllerOfTask.createArcon(archiElement, dmo);
					break;
				case IArcPackage.ARC_TYPE__TASK_EVENT:
				default:
					newArcon = new ArcTaskEvent();
					((ArcTaskEvent) newArcon).registryAndSynchronizeProperties(archiElement);
					dmo.setFillColor("#A55BF0");
					dmo.setLineColor("#441A6E");
					dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
					dmo.setLineWidth(3);

				}

				// __________________________________________
				// Profile embeddings
				
				IProfile primaryProfileToSearch = newArcon.createArcOnPrimaryProfile();
				if (primaryProfileToSearch != null) {
					IArchimateModel currentModel = ArcArchimateViewUtils.getActiveModel();
					// ArchimateModelUtils.
					IProfile profile = ArcArchimateModelUtils.findOrBuild_ProfileForNewConcept(currentModel,
							archiElement, primaryProfileToSearch.getName());

					// FEAT_004 - Simple Observability (before Complex one)
					if (newArcon instanceof ArcLightArcOnArchiElement) {
						((IArchimateConcept) archiElement).getProfiles().add(profile);
					}
					if (newArcon instanceof IArchimateConcept) {
						((IArchimateConcept) newArcon).getProfiles().add(profile);
						((IArchimateConcept) archiElement).getProfiles().add(profile);
					}
				}

				try {
					IArcPackage.eINSTANCE.markEObject((EClass) getObjectType(), archiElement, newArcon);

				} catch (ArcAdaptationException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}

				String naming_clipboard_computed_name = null;
				String naming_marked_name = IArcPackage.eINSTANCE.getArcEClassMarker((EClass) getObjectType(),
						IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME);

				String[] data = ArcClipboardUtils.checkClipboardForData();
				if (data != null && data.length == 1) {
					List<IAccrocheur> accroch = ArcAccrocheurUtil.getInstance().parse(data[0]);

					// Filtrer les instances de IProject parmi les IAccrocheur
					List<IAccrocheur> projects = new ArrayList<>();
					for (IAccrocheur a : accroch) {
						if (a instanceof IAccrocheur) {
							projects.add((IAccrocheur) a);
						}
					}

					// Exemple d'utilisation : accéder au premier projet si la liste n'est pas vide
					if (!projects.isEmpty()) {
						IAccrocheur p1 = projects.get(0);
						// Faites quelque chose avec p1
						naming_clipboard_computed_name = p1.getValeurCanonique();
					} else {
						System.out.println("Aucun projet trouvé dans les données du presse-papiers.");
					}
				}

				// Cleaning
				if (naming_clipboard_computed_name != null && naming_clipboard_computed_name.length() < 5) {
					naming_clipboard_computed_name = null;
				}

				// _______
				if (naming_marked_name != null && naming_marked_name.contains("{")
						&& naming_marked_name.contains("}")) {
					// subtitution should be active on this entity... so let thing happen"
					

				} else {

					String default_name = null;
					if (naming_clipboard_computed_name == null) {
						default_name = naming_marked_name;
					} else {
						default_name = naming_clipboard_computed_name;
					}

					if (default_name != null) {
						archiElement.setName(default_name);
					} else {
						archiElement.setName(archiElement.getName() + " [" + type + "]");
					}
				}

			}

		}
		return fromArchi;
	}





}
