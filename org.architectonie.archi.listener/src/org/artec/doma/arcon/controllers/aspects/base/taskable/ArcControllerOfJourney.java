package org.artec.doma.arcon.controllers.aspects.base.taskable;

import java.util.NoSuchElementException;

import org.artec.archi.model.abs.IArcArchimateCst;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.taskable.ArcJourney;
import org.artec.doma.base.ArcArchimateModelUtils;
import org.artec.doma.view.ArcArchimateViewUtils;
import org.artec.editor.commands.on.journey.ArcCmdAddDMOAndMore;
import org.artec.editor.commands.on.journey.ArcCmdSearchOrCreate;
import org.artec.editor.diagram.ArcArchiDiagramModelFactory;
import org.artec.features.time.ArchiEntityManager;
import org.eclipse.gef.commands.CommandStack;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

public class ArcControllerOfJourney {

	
    static public IArcLightOn createDMOOnArcon(IDiagramModelArchimateObject dmo, IArchimateElement archiElement) {
		try {
			boolean mustBlockDefaultFolderAttribution = false;
			IArcLightOn newArcon = ArcControllerOfJourney.search_find_or_createArcon(ArcArchimateViewUtils.getActiveModel(), ArcJourney.give_ActualNameOfJourney(), archiElement, dmo, mustBlockDefaultFolderAttribution);
			
			// Otherwise Create one.,,
			if (newArcon!=null) {
				dmo.setArchimateConcept(((ArcJourney)newArcon).getArchimateConcept());
			}
			else {
				newArcon = ArcControllerOfJourney.createArcon(archiElement, dmo);
			}
			return newArcon;
	
		} catch (Throwable e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return null;
		}

	}
    static public IArcLightOn createDMOOnArcon_Cmd(IDiagramModelArchimateObject dmo, IArchimateElement archiElement) {
    	
    	
    	ArcCmdAddDMOAndMore cmd = new ArcCmdAddDMOAndMore(dmo,archiElement);
    	CommandStack cmdStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
    	cmdStack.execute(cmd);
    	IArcLightOn value = cmd.getResult();
    	
    	if (value==null) {
    		throw new IllegalStateException("Was Unable To Create an Arcon's DMO");
    	}
    	else return value;
    	
	}
    

    static public IArcLightOn search_find_or_createArcon_Cmd(IArchimateModel currentModel, String name_but_also_identity) {
    	
    	// 
    	ArcCmdSearchOrCreate cmd = new ArcCmdSearchOrCreate(currentModel,name_but_also_identity);
    	CommandStack cmdStack = ArcArchimateModelUtils.getCommandStack(ArcArchimateViewUtils.getActiveModel());
    	cmdStack.execute(cmd);
    	IArcLightOn value = cmd.getResult();
    	
    	if (value==null) {
    		throw new IllegalStateException("Was Unable To Create an Arcon's DMO");
    	}
    	else return value;
    	
	}
	// 
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney createArcon(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = ArcControllerOfJourney.updateArconView(archiElement,dmo);
		lightArcon.setArobasedProperty(ArcJourney.PROPERTY_TASK_WORK_POINTS,
				"480");
	
		return (org.artec.doma.arcon.aspects.base.taskable.ArcJourney)lightArcon;
	}
	public static final IArchimateElement NO_DEFAULT_ARCHI_element = null;
	public static final IDiagramModelArchimateObject NO_DEFAULT_ARCHI_diagram_object = null;
	/**
	 * Search a ArcJourney from Name (date + user id) in the model, then use the Journey 
	 * @throws Throwable 
	 * @FEAT_0013_2 - Recherche avant Creation de la 'Journey' Courante
	 *  
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney search_find_or_createArcon(IArchimateModel currentModel, String name_but_also_identity) throws Throwable {
		boolean mustBlockDefaultFolderAttribution = false;
		return search_find_or_createArcon(currentModel,name_but_also_identity,NO_DEFAULT_ARCHI_element,NO_DEFAULT_ARCHI_diagram_object, mustBlockDefaultFolderAttribution);
	}
	/**
	 * Search a ArcJourney from Name (date + user id) in the model, then use the Journey 
	 * @throws Throwable 
	 * @FEAT_0013_2 - Recherche avant Creation de la 'Journey' Courante
	 *  
	 */
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney search_find_or_createArcon(IArchimateModel currentModel, String name_but_also_identity, IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo, boolean mustBlockDefaultFolderAttribution) throws Throwable {
		
		IArchimateConcept archConcept = null;
		try {
			archConcept =  ArchiEntityManager.INSTANCE.find_or_create_unique_ArchiConcept_ByName(currentModel, name_but_also_identity,IArcArchimateCst.IMPLEMENTATION_EVENT,  NO_DEFAULT_ARCHI_element,NO_DEFAULT_ARCHI_element,null, mustBlockDefaultFolderAttribution);
		}
		catch (NoSuchElementException ex) {
			IDiagramModelArchimateObject tempDmo  =  (IDiagramModelArchimateObject) new ArcArchiDiagramModelFactory(IArcPackage.eINSTANCE.getArcJourneyCommand()).getNewObject();
			if (dmo==null)  {
				dmo = tempDmo;
				archConcept = tempDmo.getArchimateConcept();
			}
			else {
				throw new IllegalStateException("None IDiagramModelArchimateObject was defined... neither from Palette, neithier from Menu or from a Factory: id of entity should be : " + name_but_also_identity);
			}
		}
			
		if (dmo==null) {
			// Exceptional case from the Menu (and not from the Palette)
			dmo = ArcArchiDiagramModelFactory.createDiagramModelArchimateObject((IArchimateElement) archConcept);
		}
		
		if (archConcept != null) {
			org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = ArcControllerOfJourney.updateArconView((IArchimateElement) archConcept,dmo);
			return lightArcon;
			
		}
		else throw new IllegalStateException("None IArchimateConcept was defined... neither from Palette, neithier from Menu or from a Factory: id of entity should be : " + name_but_also_identity);
	
		
		
	}
	// 
	public static org.artec.doma.arcon.aspects.base.taskable.ArcJourney updateArconView(IArchimateElement archiElement,
			IDiagramModelArchimateObject dmo) {
		org.artec.doma.arcon.aspects.base.taskable.ArcJourney lightArcon = new org.artec.doma.arcon.aspects.base.taskable.ArcJourney(archiElement);
		
		ArcControllerOfTask.updateArconView(archiElement, dmo);
	
		dmo.setFillColor("#ffb7b7");
		dmo.setLineColor("#ad7c7c");
		dmo.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmo.setLineWidth(3);
	
		return (org.artec.doma.arcon.aspects.base.taskable.ArcJourney)lightArcon;
	}
    
}
