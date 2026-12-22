package org.artec.features.time;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.archi.ext.view.ArcArchimateDiagramEditorUtil;
import org.artec.archi.model.abs.IArcArchimateCst;
import org.artec.base.TemporalUtil;
import org.artec.base.usergroup.ArcLiveUserGroup;
import org.artec.doma.ArcDiagramModelObjectUtils;
import org.artec.doma.ArcDiagramModelUtils;
import org.artec.doma.ArcElementConceptFactory;
import org.artec.doma.ArcEventParseException;
import org.artec.doma.ArcVisualDiagramModelObjectFactory;
import org.artec.doma.arcon.aspects.base.observable.base.IArcComputedWorkPointable;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.arcon.base.ArcLabelExpressionUtil;
import org.artec.doma.arcon.controllers.aspects.base.taskable.ArcControllerOfJourney;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.eclipse.draw2d.geometry.Dimension;
import org.eclipse.gef.commands.Command;
import org.soe.accroc.PointsTravail;

import com.archimatetool.editor.Logger;
import com.archimatetool.editor.diagram.ArchimateDiagramEditor;
import com.archimatetool.editor.diagram.ArchimateDiagramModelFactory;
import com.archimatetool.editor.ui.factory.IGraphicalObjectUIProvider;
import com.archimatetool.editor.ui.factory.ObjectUIFactory;
import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IBounds;
import com.archimatetool.model.IConnectable;
import com.archimatetool.model.IDiagramModel;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.impl.ArchimateConcept;
import com.archimatetool.model.impl.ArchimateDiagramModel;
import com.archimatetool.model.impl.ArchimateFactory;
import com.archimatetool.model.impl.ArchimateRelationship;

/**
 * 
 * This implementation was accelerated , NOT-BY-AIG, but by Test Driven
 * Discipline ! See com.archimatetool.editor.model.ModelCheckerTests to handle
 * the Derivation Point which is THIS !
 * 
 */
public class ArchiEntityManager {

	private static Log logger = ArcPluginLogger.getLogger(ArchiEntityManager.class);

	private static final String USER_ACRONYME = " @" + ArcLiveUserGroup.give_UserAcronym();
	public static final String NO_LABEL = null;
	public static final ArchiEntityManager INSTANCE = new ArchiEntityManager();

	final static int width_max(int nb_of_char_max) {
		return 50 + nb_of_char_max * 7;
	}

	final static int height_max(int nb_of_char_max) {
		return 5 + nb_of_char_max * 22;
	}

	static final int DEFAULT_1_LINE_HEIGHT = height_max(1);
	static final int DEFAULT_2_LINES_HEIGHT = height_max(2);

	public class ModelAndView {

		IDiagramModelArchimateComponent view = null;
		IArchimateConcept model = null;

		public IDiagramModelArchimateComponent getView() {
			return view;
		}

		public void setView(IDiagramModelArchimateComponent view) {
			this.view = view;
		}

		public IArchimateConcept getModel() {
			return model;
		}

		public void setModel(IArchimateConcept model) {
			this.model = model;
		}

		public ModelAndView(IArchimateConcept existingElement, IDiagramModelArchimateComponent view_on) {
			model = existingElement;
			view = view_on;
		}

		public int getViewX() {
			if (getView() instanceof IDiagramModelArchimateObject) {
				return ((IDiagramModelArchimateObject) getView()).getBounds().getX();
			} else
				return width_max(5);
		}

		public int getViewY() {
			if (getView() instanceof IDiagramModelArchimateObject) {
				return ((IDiagramModelArchimateObject) getView()).getBounds().getY();
			} else
				return height_max(5);
		}
	}

	public static String getCurrentYear() {
		LocalDate today = LocalDate.now();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy");
		return today.format(formatter);
	}

	public static String getCurrentYearMonth() {
		LocalDate today = LocalDate.now();
		DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM");
		return today.format(formatter);
	}

	IBounds special_create_bounds_constraint(int posX, int posY, int width, int height) {
		IBounds myConstraintOnMonth = ArcDiagramModelUtils.create_Bounds_NoConstraint();
		myConstraintOnMonth.setX(posX); // translation
		myConstraintOnMonth.setY(posY); // translation

		myConstraintOnMonth.setWidth(width);
		myConstraintOnMonth.setHeight(height);
		return myConstraintOnMonth;
	}

	/**
	 * "Add Now + {Your} Grouping Crée une entité de type "Implementation Event"
	 * avec un nom unique basé sur la date du jour.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @return L'entité créée ou existante.
	 * @throws Throwable
	 */
	public ModelAndView find_or_create_then_show_Unique_ImplementationEvent_NowEvent(IArchimateModel model,
			int x_shifting, int y_shifting, String labelExpression) throws Throwable {

		// Vérifier si l'entité existe déjà
		IArchimateConcept existingElement = find_or_create_Unique_ImplementationEvent_NowEvent(model);

		if (existingElement != null) {

			IBounds myConstraint = special_create_bounds_constraint(x_shifting + width_max(5),
					y_shifting + height_max(3), width_max(12), DEFAULT_1_LINE_HEIGHT);

			return show_element(myConstraint, existingElement, labelExpression);

		} else
			return null;
	}

	/**
	 * "Add Journey Crée une entité de type Journey (date + 'you')
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @return L'entité créée ou existante et sa View.
	 * @throws Throwable
	 */
	public ModelAndView find_or_create_then_show_Unique_Journey(IArchimateModel model, int x_shifting, int y_shifting,
			String labelExpression) throws Throwable {

		// Vérifier si l'entité existe déjà
		ArcJourney existingElement = find_or_create_Unique_Journey(model);

		if (existingElement != null) {

			IBounds myConstraint = special_create_bounds_constraint(x_shifting + width_max(5),
					y_shifting + height_max(3), width_max(12), DEFAULT_1_LINE_HEIGHT);

			return show_element(myConstraint, existingElement.getArchimateConcept(), labelExpression);

		} else
			return null;
	}

	public ModelAndView find_or_create_then_show_Unique_Now_ImplementationEvent_and_personal_Grouping(
			IArchimateModel model, int x_shifting, int y_shifting, String labelExpression) {
		try {
			ModelAndView now = find_or_create_then_show_Unique_ImplementationEvent_NowEvent(model, x_shifting,
					y_shifting, labelExpression);

			if (now != null) {
				boolean mustBlockDefaultFolderAttribution = false;
				IBounds personal_grouping_constraint = special_create_bounds_constraint(x_shifting + width_max(20),
						y_shifting + height_max(3), // # + height_max(3),
						width_max(50), 200); // translation
				ModelAndView personal_grouping = find_or_create_then_show_Unique_ArchiConcept_ByName(model,
						now.getModel().getName() + USER_ACRONYME, IArcArchimateCst.GROUPING, null, null,
						personal_grouping_constraint, NO_LABEL, mustBlockDefaultFolderAttribution);

				// FEAT_0017_1. - Sur la Timeline - Label Expression pour les w.pts
				ModelAndView trigger = find_or_create_then_show_Unique_ArchiConcept_ByName(model,
						now.getModel().getName() + USER_ACRONYME + " - workon ...",
						IArcArchimateCst.TRIGGERING_RELATIONSHIP, now, personal_grouping, null,
						"${name} "
								+ ArcLabelExpressionUtil
										.getPropertyMarker(IArcComputedWorkPointable.PROPERTY_COMPUTATION_WORK_POINTS)
								+ PointsTravail.UNIT_W_PTS,
						mustBlockDefaultFolderAttribution);
				return now;
			} else
				return null;

		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}

	/**
	 * Add Now + {Your} Grouping + Month and Year FEAT_0019_1
	 * 
	 * @param model
	 * @param x_shifting
	 * @param y_shifting
	 * @param labelExpression
	 * @return
	 */
	public ModelAndView find_or_create_then_show_Unique_Now_ImplementationEvent_and_personal_Grouping_then_MonthYear(
			IArchimateModel model, int x_shifting, int y_shifting, String labelExpression) {

		try {
			Logger.info(AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction.FEAT_0019_1
					+ " - Start executing the command...");

			int now_x = x_shifting;
			int now_y = y_shifting;

			ModelAndView now = find_or_create_then_show_Unique_Now_ImplementationEvent_and_personal_Grouping(model,
					now_x, now_y, NO_LABEL);

			return linkto_monthAndYear(model, now_x, now_y, now);

		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}

	/**
	 * Add Now + {Your} Grouping + Month and Year FEAT_0019_1
	 * 
	 * @param model
	 * @param x_shifting
	 * @param y_shifting
	 * @param labelExpression
	 * @return
	 */
	public ModelAndView find_or_create_then_show_Unique_Journey_then_MonthYear(IArchimateModel model, int x_shifting,
			int y_shifting, String labelExpression) {

		try {
			Logger.info(AddNowAndAttachedGroupAndMonthAndYearOnTimeLineAction.FEAT_0019_1
					+ " - Start executing the command...");

			int now_x = x_shifting;
			int now_y = y_shifting;

			ModelAndView now = find_or_create_then_show_Unique_Journey(model, now_x, now_y, NO_LABEL);

			return linkto_monthAndYear(model, now_x, now_y, now);

		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
		}
		return null;
	}

	/**
	 * @param model
	 * @param now_x
	 * @param now_y
	 * @param to_link
	 * @return to_link l'élement liée à la ligne de temps (futur registre)
	 * @throws Throwable
	 */
	private ModelAndView linkto_monthAndYear(IArchimateModel model, int now_x, int now_y, ModelAndView to_link)
			throws Throwable {
		if (to_link != null) {
			boolean mustBlockDefaultFolderAttribution = false;
			IBounds month_constraint = special_create_bounds_constraint(now_x - width_max(14), now_y, width_max(7),
					DEFAULT_1_LINE_HEIGHT); // translation

			String today_month = LocalDate.now().format(DateTimeFormatter.ISO_LOCAL_DATE);
			ModelAndView month = find_or_create_then_show_Unique_ArchiConcept_ByName(model, getCurrentYearMonth(),
					IArcArchimateCst.GAP, null, null, month_constraint, null, mustBlockDefaultFolderAttribution);
			ModelAndView month_to_now = find_or_create_then_show_Unique_ArchiRelation_ByUniqueRelation_WhateverName(
					model, "of day", IArcArchimateCst.ASSOCIATION_RELATIONSHIP, month, to_link, null, null,
					mustBlockDefaultFolderAttribution);

			IBounds year_constraint = special_create_bounds_constraint(now_x - width_max(20), now_y, width_max(4),
					DEFAULT_1_LINE_HEIGHT); // translation

			ModelAndView year = find_or_create_then_show_Unique_ArchiConcept_ByName(model, getCurrentYear(),
					IArcArchimateCst.GAP, null, null, year_constraint, NO_LABEL, mustBlockDefaultFolderAttribution);

			ModelAndView year_to_month = find_or_create_then_show_Unique_ArchiRelation_ByUniqueRelation_WhateverName(
					model, "of month", IArcArchimateCst.ASSOCIATION_RELATIONSHIP, year, month, null, NO_LABEL,
					mustBlockDefaultFolderAttribution);

			return to_link;
		} else
			return null;
	}

	/**
	 * Crée une entité unique de nom dans le model.
	 *
	 * @param model           Le modèle ArchiMate dans lequel créer l'entité.
	 * @param name
	 * @param type
	 * @param source
	 * @param target
	 * @param bounds
	 * @param labelExpression
	 * @return L'entité créée ou existante.
	 * @throws Throwable
	 */
	public ModelAndView find_or_create_then_show_Unique_ArchiConcept_ByName(IArchimateModel model, String name,
			String type, ModelAndView source, ModelAndView target, IBounds bounds, String labelExpression,
			boolean mustBlockDefaultFolderAttribution) throws Throwable {

		IArchimateConcept sourceModel = (source == null) ? null : (IArchimateConcept) source.getModel();
		IArchimateConcept targetModel = (target == null) ? null : (IArchimateConcept) target.getModel();

		// Vérifier si l'entité existe déjà
		IArchimateConcept existingElement = find_or_create_unique_ArchiConcept_ByName(model, name, type, sourceModel,
				targetModel, labelExpression, mustBlockDefaultFolderAttribution);

		if (existingElement != null) {

			// on view
			ModelAndView model_and_view = show_concept(bounds, existingElement, source, target, labelExpression);

			return model_and_view;
		} else
			return null;
	}

	public ModelAndView find_or_create_then_show_Unique_ArchiRelation_ByUniqueRelation_WhateverName(
			IArchimateModel model, String name, String type, ModelAndView source, ModelAndView target, IBounds bounds,
			String labelExpression, boolean mustBlockDefaultFolderAttribution) throws Throwable {

		IArchimateConcept sourceModel = (source == null) ? null : (IArchimateConcept) source.getModel();
		IArchimateConcept targetModel = (target == null) ? null : (IArchimateConcept) target.getModel();

		// Vérifier si l'entité existe déjà
		IArchimateRelationship existingRElation = find_or_create_unique_ArchiRelation_ByUniqueRelation_WhateverName(
				model, name, type, sourceModel, targetModel, labelExpression, mustBlockDefaultFolderAttribution);

		if (existingRElation != null) {

			// on view
			ModelAndView model_and_view = show_concept(bounds, existingRElation, source, target, labelExpression);

			return model_and_view;
		} else
			return null;
	}

	private ModelAndView show_element(IBounds bounds, IArchimateConcept existingElement, String labelExpression) {
		return (ModelAndView) show_concept(bounds, existingElement, null, null, labelExpression);
	}

	private ModelAndView show_relationship(IBounds bounds, IArchimateConcept existingElement, ModelAndView source,
			ModelAndView target, String labelExpression) {
		return (ModelAndView) show_concept(bounds, existingElement, source, target, labelExpression);
	}

	private ModelAndView show_concept(IBounds bounds, IArchimateConcept existingElement, ModelAndView source,
			ModelAndView target, String labelExpression) {
		if (existingElement instanceof IArchimateElement) {
			IDiagramModelArchimateObject dmo = ArchimateDiagramModelFactory
					.createDiagramModelArchimateObject((IArchimateElement) existingElement);
			// dmo.setArchimateElement((IArchimateElement) existingElement);

			IGraphicalObjectUIProvider provider = (IGraphicalObjectUIProvider) ObjectUIFactory.INSTANCE
					.getProvider(dmo);
			ArchimateDiagramEditor my_diagramEditor = ArcArchimateDiagramEditorUtil.getActiveDiagramEditor();
			IDiagramModel diagramModel = my_diagramEditor.getModel().getDiagramModel();

			Dimension size = provider.getDefaultSize();
			IBounds limitBounds = ArcDiagramModelUtils.get_Bounds_MinMax((ArchimateDiagramModel) diagramModel);

			IBounds computedBounds = ArchimateFactory.eINSTANCE.createBounds(limitBounds.getX() + 10,
					limitBounds.getY() + 10, size.width(), size.height());

			if (bounds != null) {
				// translation relative to the corner left-top
				if (bounds.getX() != 0) {
					computedBounds.setX(limitBounds.getX() + bounds.getX());
				}
				if (bounds.getY() != 0) {
					computedBounds.setY(limitBounds.getY() + bounds.getY());
				}
				// no homotecie
				if (bounds.getHeight() != 0) {
					computedBounds.setHeight(bounds.getHeight());
				}
				if (bounds.getWidth() != 0) {
					computedBounds.setWidth(bounds.getWidth());
				}
			}

			dmo.setBounds(computedBounds);
			my_diagramEditor.getModel().getChildren().add(dmo);

			// __ checker___

			try {
				List<IDiagramModelArchimateObject> idmo_found = ArcVisualDiagramModelObjectFactory.getFactory()
						.highlight_flip_visualDiagramModel(null, existingElement, "#ff0000", "#000000");
				if (idmo_found.isEmpty()) {
					throw new ArcEventParseException("Not found wherease should have been retrived or created.");
				} else {
					assert true;
				}
			} catch (ArcEventParseException e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
			}

			// FEAT_0017 - Support des Label Expression de Archi
			if (labelExpression != null && labelExpression.trim().length() != 0) {
				ArcDiagramModelObjectUtils.setLabelExpression(dmo, labelExpression);
			}

			return new ModelAndView(existingElement, dmo);
		} else if (existingElement instanceof IArchimateRelationship) {
			IArchimateRelationship relationship = (IArchimateRelationship) existingElement;
			MyAddDiagramArchimateConnectionCommand cmd_create_connection = new MyAddDiagramArchimateConnectionCommand(
					source.getView(), target.getView(), relationship);

			cmd_create_connection.execute();
			// IDiagramModelArchimateConnection dmo =
			// ArchimateDiagramModelFactory.createDiagramModelArchimateConnection((IArchimateRelationship)
			// existingElement);
			// ArchimateDiagramEditor my_diagramEditor =
			// MyArchiHelper.getActiveDiagramEditor();

			// AddDiagramArchimateConnectionCommand cmd =
			// AddDiagramArchimateConnectionCommand()

			// my_diagramEditor.getModel().get
			IDiagramModelArchimateConnection ret = cmd_create_connection.getConnection();

			// FEAT_0017 - Support des Label Expression de Archi
			if (labelExpression != null && labelExpression.trim().length() != 0) {
				ArcDiagramModelObjectUtils.setLabelExpression(ret, labelExpression);
			}
			return new ModelAndView(existingElement, ret);
		}

		return new ModelAndView(existingElement, null);
	}

	private class MyAddDiagramArchimateConnectionCommand extends Command {
		private IDiagramModelArchimateConnection fConnection;
		private IConnectable fSource, fTarget;

		public MyAddDiagramArchimateConnectionCommand(IConnectable src, IConnectable tgt,
				IArchimateRelationship relationship) {
			fSource = src;
			fTarget = tgt;
			fConnection = ArchimateDiagramModelFactory.createDiagramModelArchimateConnection(relationship);
		}

		public IDiagramModelArchimateConnection getConnection() {
			return fConnection;
		}

		@Override
		public void execute() {
			fConnection.connect(fSource, fTarget);
		}

		@Override
		public void undo() {
			fConnection.disconnect();
		}

		@Override
		public void redo() {
			fConnection.reconnect();
		}
	}

	/**
	 * Crée une entité de type "Implementation Event" avec un nom unique basé sur la
	 * date du jour.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @return L'entité créée ou existante.
	 * @throws Throwable
	 */
	public IArchimateConcept find_or_create_Unique_ImplementationEvent_NowEvent(IArchimateModel model)
			throws Throwable {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}

		String today = TemporalUtil.build_Now_YYYYtMMtDD();
		String eventName = today;

		// Vérifier si l'entité existe déjà
		boolean mustBlockDefaultFolderAttribution = false;
		IArchimateConcept existingElement = find_or_create_unique_ArchiConcept_ByName(model, eventName,
				IArcArchimateCst.IMPLEMENTATION_EVENT, null, null, null, mustBlockDefaultFolderAttribution);
		return existingElement;
	}

	/**
	 * Entité de type Journey avec un nom unique basé sur la date du jour et votre
	 * identitö.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @return L'entité créée ou existante.
	 * @throws Throwable
	 */
	public ArcJourney find_or_create_Unique_Journey(IArchimateModel model) throws Throwable {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}

		String unique_id_of_your_journey = ArcJourney.give_ActualNameOfJourney();

		// L1 (R2) : dédup ROBUSTE aux legacy non normalisés. Depuis E4, new ArcJourney(el)
		// ne renomme plus automatiquement : une Journey existante dont le nom n'est pas au
		// pattern normalisé n'était plus trouvée par la recherche par nom exact → DOUBLON de
		// Journey quotidienne. On recherche d'abord une Journey du jour existante (profil
		// arc.ArcJourney + date du jour, nom normalisé, ou legacy non daté profilé).
		IArchimateElement existingJourney = ArcControllerOfJourney.findExistingJourneyOfDay(model);
		if (existingJourney != null) {
			// Réouverture : wrap SANS effet de bord, AUCUNE mutation du legacy.
			return new ArcJourney(existingJourney);
		}

		ArcJourney journey = (ArcJourney) ArcControllerOfJourney.search_find_or_createArcon_Cmd(model, unique_id_of_your_journey);

		return journey;
	}

	/**
	 * * Recherche une entité dans le modèle par son nom, ou la creer if required.
	 *
	 * @param model           Le modèle ArchiMate dans lequel rechercher.
	 * @param name            Le nom de l'entité à rechercher.
	 * @param type
	 * @param source
	 * @param target
	 * @param labelExpression
	 * @return L'entité trouvée, ou null si aucune entité ne correspond au nom.
	 * @throws Throwable
	 */
	public IArchimateConcept find_or_create_unique_ArchiConcept_ByName(IArchimateModel model, String name, String type,
			IArchimateConcept source, IArchimateConcept target, String labelExpression,
			boolean mustBlockDefaultFolderAttribution) throws Throwable {
		ArchimateConcept[] search_result = ArcArchimateModelUtils.find_ArchiConcepts_ByName(model, name);
		if (search_result == null || search_result.length == 0) {
			return createArchiConcept_and_DriveIt(model, name, type, null, source, target, labelExpression,
					mustBlockDefaultFolderAttribution);
		} else if (search_result.length == 1) {
			return search_result[0];
		} else
			throw new Exception(
					"Ambiguity in result ! nb of result=" + search_result.length + "in the Search name='" + name + "'");

	}

	/**
	 * FEAT_0014_2 - Recherche d'une entité (archimate concept) par sa Semantique
	 * Naturelle Relationnelle (copy)
	 * 
	 * @param model
	 * @param name
	 * @param type
	 * @param source
	 * @param target
	 * @param labelExpression
	 * @return
	 * @throws Throwable
	 */
	public IArchimateRelationship find_or_create_unique_ArchiRelation_ByUniqueRelation_WhateverName(
			IArchimateModel model, String name, String type, IArchimateConcept source, IArchimateConcept target,
			String labelExpression, boolean mustBlockDefaultFolderAttribution) throws Throwable {

		IArchimateRelationship rel = new ArchimateRelationship() {

		};
		rel.setSource(source);
		rel.setTarget(target);

		IArchimateRelationship[] search_result = ArcArchimateModelUtils.find_ArchiConcepts_butRelation_ByRelation(model,
				rel);
		if (search_result == null || search_result.length == 0) {
			return (IArchimateRelationship) createArchiConcept_and_DriveIt(model, name, type, null, source, target,
					labelExpression, mustBlockDefaultFolderAttribution);
		} else if (search_result.length == 1) {
			return search_result[0];
		} else
			throw new Exception(
					"Ambiguity in result ! nb of result=" + search_result.length + "in the Search name='" + name + "'");

	}

//	/**
//	 * Recherche une entité dans le modèle par son nom, ou la creer if required.
//	 *
//	 * @param model Le modèle ArchiMate dans lequel rechercher.
//	 * @param name  Le nom de l'entité à rechercher.
//	 * @return L'entité trouvée, ou null si aucune entité ne correspond au nom.
//	 * @throws Throwable 
//	 */
//	public static IArchimateConcept find_or_create_Entity_ArchiConcept_ByName(IArchimateModel model, String name, String type) throws Throwable {
//		ArchimateConcept[] search_result = findEntitiesByName(model,name);
//		if (search_result == null || search_result.length==0)  {
//			return createArchiConcept(model, name, type);
//		}
//		else if (search_result.length==1) {
//			return search_result[0];
//		}
//		else throw new Exception("Ambiguity in result ! nb of result=" + search_result.length);
//		
//	}

	public IArchimateConcept createImplementationEvent_and_DriveIt(IArchimateModel model, String name,
			String opt_path) {

		try {
			IArchimateConcept concept = createImplementationEvent(model, name);

			// Ajouter l'élément au dossier par défaut
			model.getFolder(FolderType.IMPLEMENTATION_MIGRATION).getElements().add(concept);

			System.out.println("Événement créé : " + name);
			return concept;
		} catch (Exception ex) {
			System.err.println("Error in create event concept");
			ex.printStackTrace();
		} finally {

		}
		return null;

	}

	/**
	 * 
	 * @param model
	 * @param name
	 * @param type
	 * @param opt_path
	 * @param source
	 * @param target
	 * @param labelExpression
	 * @return
	 */
	public IArchimateConcept createArchiConcept_and_DriveIt(IArchimateModel model, String name, String type,
			String opt_path, IArchimateConcept source, IArchimateConcept target, String labelExpression,
			boolean mustBlockDefaultFolderAttribution) {

		try {
			IArchimateConcept concept = createArchiConcept(model, name, type, mustBlockDefaultFolderAttribution);

			// on model.
			if (concept instanceof ArchimateRelationship) {
				ArchimateRelationship relation = (ArchimateRelationship) concept;
				relation.setSource(source);
				relation.setTarget(target);

			}

			if (opt_path != null) {
				// Drive it to the good location on Trees
				// @TODO
				logger.warn("@TODO : implement guiding to deep tree folder...");
				model.getDefaultFolderForObject(concept).getElements().add(concept);

			} else {
				logger.warn("Should Drive by defaulz to the default Archi Folder...");
			}

			System.out.println("Événement créé : " + name);
			return concept;
		} catch (Exception ex) {
			System.err.println("Error in create event concept");
			ex.printStackTrace();
		} finally {

		}
		return null;

	}

	/**
	 * Crée une entité de type "Implementation Event" avec un nom spécifié.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @param name  Le nom de l'entité à créer.
	 * @return L'entité créée.
	 */
	protected IArchimateConcept createImplementationEvent(IArchimateModel model, String name) {

		IArchimateConcept concept = IArchimateFactory.eINSTANCE.createImplementationEvent();

		concept.setName(name);

		System.out.println("Événement créé : " + name);
		return concept;
	}

	/**
	 * Crée une entité de type "archi" avec un nom spécifié.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @param name  Le nom de l'entité à créer.
	 * @return L'entité créée.
	 */
	protected IArchimateConcept createArchiConcept(IArchimateModel model, String name, String type,
			boolean mustBlockDefaultFolderAttribution) {

		try {

			return ArcElementConceptFactory.getFactory().createArchiConcept(model, type, null, name, "No doc.", null,
					mustBlockDefaultFolderAttribution);

		} catch (ArcEventParseException e) {
			// TODO Auto-generated catch block
			e.printStackTrace();

		}
		return null;

//		try {
//			EClass eClass = (EClass)IArchimatePackage.eINSTANCE.getEClassifier(type);
//		}
//		catch (Exception ex) {
//			System.err.println("My - Exception of Type for eClass");
//			ex.printStackTrace();
//		}
//        
//        IArchimateConcept concept = null;
//        switch(type) {
//        	case IMPLEMENTATION_EVENT_NAME: 
//        		concept = IArchimateFactory.eINSTANCE.createImplementationEvent();
//        		break;
//        	case GROUPING_NAME:
//        		concept= IArchimateFactory.eINSTANCE.createGrouping();
//        		break;
//        	case GAP_NAME:
//        		concept= IArchimateFactory.eINSTANCE.createGap();
//        		break;
//        	case "TriggeringRelationship":
//        		concept=IArchimateFactory.eINSTANCE.createTriggeringRelationship();
//        		break;
//        	case "AssociationRelationship":
//        		concept=IArchimateFactory.eINSTANCE.createAssociationRelationship();
//        		break;
//        }
//		
//        concept.setName(name);
//
//		System.out.println("Événement créé : " + name);
//		return concept;
	}

}