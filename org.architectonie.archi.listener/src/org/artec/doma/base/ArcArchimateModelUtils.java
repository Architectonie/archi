package org.artec.doma.base;

import java.util.ArrayList;
import java.util.NoSuchElementException;

import org.artec.doma.base.predicates.ArcArchimateSeachConstraint;
import org.artec.doma.base.predicates.ArcArchimateSeachConstraintRelation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.gef.commands.CommandStack;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IFolder;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.impl.ArchimateConcept;
import com.archimatetool.model.impl.ArchimateModel;
import com.archimatetool.model.impl.ArchimateRelationship;
import com.archimatetool.model.util.ArchimateModelUtils;

/**
 * 
 * See EditorModelManager
 * See ArchimateTestModel
 */
public class ArcArchimateModelUtils {

	public static IArchimateModel createANewModel() {
        return  IEditorModelManager.INSTANCE.createNewModel();
	}
	
	/**
     * Set a profile for a newly created concept
     */
    public static IProfile findOrBuild_ProfileForNewConcept(IArchimateModel model, IArchimateConcept newConcept, String specializationName) {
        // Do we have a matching Profile in the model?
        IProfile profile = ArchimateModelUtils.getProfileByNameAndType(model, specializationName, newConcept.eClass().getName());
        
        // No, so create a new Profile
        if(profile == null) {
            profile = IArchimateFactory.eINSTANCE.createProfile();
            profile.setName(specializationName);
            profile.setConceptType(newConcept.eClass().getName());
            model.getProfiles().add(profile);
        }
        
        // Assign it
        newConcept.getProfiles().add(profile);
        
        return profile;
    }
    
    /**
     * 
     * @param model
     * @return
     */
    public static CommandStack getCommandStack(IArchimateModel model) {
    	return (CommandStack) model.getAdapter(CommandStack.class);
    }
    
    
	/**
	 * FEAT_0014_1 -  Recherche d'une entité (archimate concept) par son nom réputé suffisament clair pour être une clé naturelle
	 * 
	 * Recherche une entité dans le modèle par son nom.
	 *
	 * @param model Le modèle ArchiMate dans lequel rechercher.
	 * @param name  Le nom de l'entité à rechercher.
	 * @return L'entité trouvée, ou Exception si aucune entité ne correspond au nom.
	 */
	public static ArchimateConcept find_unique_ArchiConcept_ByName(IArchimateModel model, String name) {
		ArchimateConcept[] found =  find_ArchiConcepts_ByName(model, name);
		if (found.length==0) {
			throw new NoSuchElementException();
		}
		else if  (found.length>1) {
			throw new IllegalStateException("There are more than one 'concept' retreaved from name '"+ name +"'");
		}
		else return found[0];
	}
    
	/**
	 * FEAT_0014_1_1 -  Recherche des entités éligibles (archimate concept) par nom réputé suffisament clair pour être une clé naturelle
	 * 
	 * Recherche une entité dans le modèle par son nom.
	 *
	 * @param model Le modèle ArchiMate dans lequel rechercher.
	 * @param name  Le nom de l'entité à rechercher.
	 * @return L'entité trouvée, ou null si aucune entité ne correspond au nom.
	 */
	public static ArchimateConcept[] find_ArchiConcepts_ByName(IArchimateModel model, String name) {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}
		ArchimateModel real_model = (ArchimateModel) model;
		
		EClass[] entities =  ArchimateModelUtils.getAllArchimateClasses();
		ArrayList<ArchimateConcept> result = new ArrayList<ArchimateConcept>();
	
		for (IFolder folder : (real_model).getFolders()) {

			for (EObject eObj : folder.getElements()) {
				if (eObj instanceof ArchimateConcept) {
					ArchimateConcept element = (ArchimateConcept) eObj;
					if (name.equals(element.getName())) {
						result.add(element);
					}
				}
			}
		}
        return result.toArray(new ArchimateConcept[result.size()]);
	}
	
	// find_ArchiConcepts_butRelation_ByRelation
	
	public static ArchimateRelationship[] find_ArchiConcepts_butRelation_ByRelation(IArchimateModel model, IArchimateRelationship rel) {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}
		ArchimateModel real_model = (ArchimateModel) model;
		
		EClass[] entities =  ArchimateModelUtils.getAllArchimateClasses();
		ArrayList<ArchimateConcept> result = new ArrayList<ArchimateConcept>();
	
		for (IFolder folder : real_model.getFolders()) {

			for (EObject eObj : folder.getElements()) {
				if (eObj instanceof ArchimateRelationship element) {
					if (element.getSource()!=null && rel.getSource().getName() == element.getSource().getName()
							&& element.getTarget()!=null && rel.getTarget().getName() == element.getTarget().getName()) {
						result.add(element);
					}
				}
			}
		}
        return result.toArray(new ArchimateRelationship[result.size()]);
	}
	

	/**
	 * FEAT_0014_2. -  Recherche d'une entité (archimate concept) par sa Semantique Naturelle Relationnelle
	 * 
	 * Recherche une entité dans le modèle par son nom.
	 *
	 * @param model Le modèle ArchiMate dans lequel rechercher.
	 * @param name  Le nom de l'entité à rechercher.
	 * @return L'entité trouvée, ou null si aucune entité ne correspond au nom.
	 */
	public static ArchimateConcept[] find_ArchiConcepts_ByStructural_Relationship(IArchimateModel model, ArcArchimateSeachConstraintRelation searchCstr) {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}
		ArchimateModel real_model = (ArchimateModel) model;
		
		EClass[] entities =  ArchimateModelUtils.getAllArchimateClasses();
		ArrayList<ArchimateConcept> result = new ArrayList<ArchimateConcept>();
	
		for (IFolder folder : ((ArchimateModel) model).getFolders()) {

			for (EObject eObj : folder.getElements()) {
				if (eObj instanceof ArchimateRelationship rel) {
//					if (rel.equals(element.getName())) {
//						result.add(element);
//					}
//					
					searchCstr.test(null);
				}
			}
		}
        return result.toArray(new ArchimateConcept[result.size()]);
		
	}
	
	/**
	 * FEAT_0014_2. -  Recherche d'une entité (archimate concept) par sa Semantique Naturelle Relationnelle
	 * 
	 * Recherche une entité dans le modèle par son nom.
	 *
	 * @param model Le modèle ArchiMate dans lequel rechercher.
	 * @param name  Le nom de l'entité à rechercher.
	 * @return L'entité trouvée, ou null si aucune entité ne correspond au nom.
	 */
	public static ArchimateConcept[] find_ArchiConcepts_ByStructural(IArchimateModel model, ArcArchimateSeachConstraint searchCstr) {
		if (model == null) {
			throw new IllegalArgumentException("Le modèle ne peut pas être null.");
		}
		ArchimateModel real_model = (ArchimateModel) model;
		
		EClass[] entities =  ArchimateModelUtils.getAllArchimateClasses();
		ArrayList<ArchimateConcept> result = new ArrayList<ArchimateConcept>();
	
		for (IFolder folder : ((ArchimateModel) model).getFolders()) {

			for (EObject eObj : folder.getElements()) {
				if (eObj instanceof ArchimateConcept) {
					ArchimateConcept element = (ArchimateConcept) eObj;
//					if (name.equals(element.getName())) {
//						result.add(element);
//					}
				}
			}
		}
        return result.toArray(new ArchimateConcept[result.size()]);
	}
	
	
    /**
     * Find an EObject type in an Archimate Model given its String ID
     * @param model The owning Archimate Model
     * @param id The ID of the object to search for
     * @return The matching EObject in the model given its ID or null if not found
     */
	public EObject findObjectByID(IArchimateModel model, String id) {
		return ArchimateModelUtils.getObjectByID(model, id);
	}
	
}
