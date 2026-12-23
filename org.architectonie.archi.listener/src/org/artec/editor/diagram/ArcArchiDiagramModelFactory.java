package org.artec.editor.diagram;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;

import org.artec.doma.arcon.ArcFileArterfact;
import org.artec.doma.arcon.ArcModel;
import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.entities.ArcTechnicalProcess;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aspects.base.taskable.ArcTaskEventControl;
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
import org.eclipse.emf.ecore.EAnnotation;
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

	/** Nom de fallback posé avant createArcon quand le provider Archi retourne un nom vide (EClass custom). */
	private static final String DEFAULT_TASK_EVENT_NAME = "TaskEvent";

	private static final Set<String> SUPPORTED_MARKERS = Set.of(
			ArcModel.ARC_TYPE,
			ArcFeature.ARC_TYPE,
			IArcPackage.ARC_TYPE__JIRA_EVENT,
			IArcPackage.ARC_TYPE__PROJECT_WP,
			ArcFileArterfact.ARC_TYPE,
			ArcJourney.ARC_TYPE,
			ArcJourney.ARC_SUBTYPE_UNIQ_DAILY_JOURNEY,
			ArcSimplObservedFileArtefact.ARC_TYPE,
			ArcTechnicalProcess.ARC_TYPE,
			ArcSimplePeriObservedFileArtefact.ARC_TYPE,
			ArcTask.ARC_TYPE,
			IArcPackage.ARC_TYPE__TASK_EVENT);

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
		String type = getMarkerType();
		validateMarker(type);
		Object fromArchi = createBaseObject();
		if (fromArchi instanceof IDiagramModelArchimateObject) {
			IDiagramModelArchimateObject dmo = (IDiagramModelArchimateObject) fromArchi;
			IArchimateElement archiElement = dmo.getArchimateElement();

			if (type != null) {
				System.out.println("Arc-EClass Marker: " + type); // Affiche "DEFAULT_MARKER"

				IArcLightOn newArcon = null;
				boolean profileEmbeddedByCreation = false;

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
					// @FEAT_0013 — feature ACTIVE depuis le lot M1 (2026-12-23). Si désactivée, on
					// throw IllegalArgumentException (même type que le default « marker inconnu »).
					// Revue M1 (réserve 5) : ce throw intervient APRÈS la création de l'objet Archi
					// de base (createBaseObject) — l'objet n'est pas attaché au modèle, et sur les
					// chemins non-palette l'exception peut être avalée par un catch (Throwable) :
					// l'échec est alors tracée dans les logs, pas silencieux métier. Le gating de
					// référence reste celui du contrôleur (ArcControllerOfJourney).
					if (!org.artec.archi.model.feature.ArcFeatures.isActive(
							org.artec.archi.model.feature.ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
						throw new IllegalArgumentException("Marker Arc inconnu (FEAT_0013 désactivée): " + type);
					}
					newArcon = ArcControllerOfJourney.createArcon(archiElement, dmo);
					break;
				case ArcJourney.ARC_SUBTYPE_UNIQ_DAILY_JOURNEY:
					// @FEAT_0013_2 — même gating FEAT_0013 (lot M1), mêmes réserves que ci-dessus.
					if (!org.artec.archi.model.feature.ArcFeatures.isActive(
							org.artec.archi.model.feature.ArcFeatureId.FEAT_0013_TASK_JOURNEY)) {
						throw new IllegalArgumentException("Marker Arc inconnu (FEAT_0013 désactivée): " + type);
					}
					// First Time - a journey in a model could be unique - should be - must be....
					// Try to find a model one !
					newArcon = ArcControllerOfJourney.createDMOOnArcon_Cmd(dmo, archiElement);
				
					break;
					
				case ArcSimplObservedFileArtefact.ARC_TYPE:
					newArcon = ArcSimplObservedFileArtefact.createArcon(archiElement, dmo);

					break;
				case ArcTechnicalProcess.ARC_TYPE:
					// @FEAT_041 — lot M2 (2026-12-23) : même pattern de gating que FEAT_0013
					// (throw IllegalArgumentException si désactivée, après createBaseObject).
					if (!org.artec.archi.model.feature.ArcFeatures.isActive(
							org.artec.archi.model.feature.ArcFeatureId.FEAT_041_TECHNICAL_PROCESS)) {
						throw new IllegalArgumentException("Marker Arc inconnu (FEAT_041 désactivée): " + type);
					}
					newArcon = ArcTechnicalProcess.createArcon(archiElement, dmo);
					break;
				case ArcSimplePeriObservedFileArtefact.ARC_TYPE:
					newArcon = ArcSimplePeriObservedFileArtefact.createArcon(archiElement, dmo);

					break;
				case ArcTask.ARC_TYPE:
					newArcon = ArcControllerOfTask.createArcon(archiElement, dmo);
					break;
				case IArcPackage.ARC_TYPE__TASK_EVENT:
					// 4E2.1 : création explicite du Control, y compris avant l'attachement
					// du nouvel élément par le command Archi. Le Control pose déjà le profil.
					// B1 : pour une EClass custom, ArchiLabelProvider.getDefaultName retourne ""
					// (aucun provider enregistré par identité de EClass). Poser un fallback
					// déterministe AVANT createArcon ; le nommage historique plus bas écrasera
					// ce nom et la resync label/data déjà en place alignera le Control.
					// Garde alignée sur la précondition du Control (trim().length() <= 1).
					if (archiElement.getName() == null || archiElement.getName().trim().length() <= 1) {
						archiElement.setName(DEFAULT_TASK_EVENT_NAME);
					}
					newArcon = ArcTaskEventControl.createArcon(archiElement, dmo, getActiveModel());
					// Lot 4F : TaskEvent hérite du label Expression de Task (conditionnel dynamique).
					ArcTaskEventControl.forceLabelExpression(dmo);
					profileEmbeddedByCreation = true;
					break;
				default:
					throw new IllegalArgumentException("Marker Arc inconnu: " + type);

				}

				// __________________________________________
				// Profile embeddings
				
				IProfile primaryProfileToSearch = profileEmbeddedByCreation ? null
						: newArcon.createArcOnPrimaryProfile();
				if (primaryProfileToSearch != null) {
					IArchimateModel currentModel = getActiveModel();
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
					markEObject((EClass) getObjectType(), archiElement, newArcon);

				} catch (ArcAdaptationException e) {
					// TODO Auto-generated catch block
					e.printStackTrace();
				}

				String naming_clipboard_computed_name = null;
				String naming_marked_name = getDefaultNameMarker();

				String[] data = checkClipboardForData();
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

				// Le nommage historique a lieu après la création des Arcons. Pour TaskEvent,
				// garder le label persisté et le data object alignés sur le nom final.
				if (newArcon instanceof ArcTaskEventControl taskEventControl
						&& !Objects.equals(archiElement.getName(),
								taskEventControl.getProperty(ArcTaskEventControl.PROPERTY_LABEL))) {
					String finalName = archiElement.getName();
					taskEventControl.setArobasedProperty(ArcTaskEventControl.PROPERTY_LABEL, finalName);
					taskEventControl.getData().setLabel(finalName);
				}
			}

		}
		return fromArchi;
	}

	/** Refuse tout marker non déclaré avant la création de l'objet Archi de base. */
	private static void validateMarker(String type) {
		if (type != null && !SUPPORTED_MARKERS.contains(type)) {
			throw new IllegalArgumentException("Marker Arc inconnu: " + type);
		}
	}

	/** Lit le marker métier avant toute création, pour permettre sa validation précoce. */
	String getMarkerType() {
		if (!(getObjectType() instanceof EClass eClass)) {
			return null;
		}
		EAnnotation annotation = eClass.getEAnnotation(IArcPackage.ARC__ARCHI_OVER__NAMESPACE);
		return annotation == null ? null
				: annotation.getDetails().get(IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE);
	}

	/** Marque l'élément ; point d'extension headless pour les caractérisations. */
	void markEObject(EClass template, IArchimateElement element, IArcLightOn arcon)
			throws ArcAdaptationException {
		IArcPackage.eINSTANCE.markEObject(template, element, arcon);
	}

	/** Lit le nom par défaut du marker ; point d'extension headless. */
	String getDefaultNameMarker() {
		return IArcPackage.eINSTANCE.getArcEClassMarker((EClass) getObjectType(),
				IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__DEFAULT_NAME);
	}

	/** Résout le modèle actif ; point d'extension headless pour les caractérisations. */
	IArchimateModel getActiveModel() {
		return ArcArchimateViewUtils.getActiveModel();
	}

	/** Lit le presse-papiers ; point d'extension headless pour les caractérisations. */
	String[] checkClipboardForData() {
		return ArcClipboardUtils.checkClipboardForData();
	}

	/** Crée l'objet Archi de base, en conservant le fallback historique des modèles Arc. */
	Object createBaseObject() {
		try {
			return super.getNewObject();
		} catch (ClassCastException cex) {
			return ArcArchimateViewUtils.createArcModel_but_Vieweable_via_Command();
		}
	}

}
