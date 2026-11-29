package org.artec.doma;

import org.artec.doma.base.ArcArchimateModelUtils;

import com.archimatetool.editor.utils.StringUtils;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.util.UUIDFactory;

public class ArcElementConceptFactory {

	private static final ArcElementConceptFactory _factory = new ArcElementConceptFactory();
	
	public static final ArcElementConceptFactory getFactory() {
		return _factory;
	}
	
	
	/**
	 * Crée une entité de type "archi" avec un nom spécifié.
	 *
	 * @param model Le modèle ArchiMate dans lequel créer l'entité.
	 * @param name  Le nom de l'entité à créer.
	 * @return L'entité créée.
	 * @throws ArcEventParseException 
	 */
	public IArchimateConcept createArchiConcept(IArchimateModel model, String type, String id, String name, String docu, String[] profiles, boolean mustBlockDefaultFolderAttribution) throws ArcEventParseException {

		IArchimateConcept concept = (IArchimateConcept) create_inModel_archiConcept_Completed(model, type, id, name, docu, profiles, mustBlockDefaultFolderAttribution);
		
		System.out.println("Concept créé : " + name);
		return concept;
	}

	
	
	// _____ Helpers _____
	
	public IArchimateConcept create_archiConcept(String type) throws ArcEventParseException {
		IArchimateConcept archiConcept = (IArchimateConcept) ArcEObjectFactory.getFactory().createArchiEObject_fromType_asConceptName(type);
		return archiConcept;
	}
	
	

	public IArchimateConcept create_archiConcept(String type, String id) throws ArcEventParseException  {
		IArchimateConcept archiConcept = create_archiConcept(type);	
		archiConcept = archiConcept_affect_ID(archiConcept,id);
		return archiConcept;
	}
	
	public IArchimateConcept create_archiConcept(String type, String id, String name) throws ArcEventParseException  {
		IArchimateConcept archiConcept = create_archiConcept(type, id);
		archiConcept = archiConcept_affect_name(archiConcept, name);
		return archiConcept;
	
	}
	
	
	public IArchimateConcept create_inModel_archiConcept(IArchimateModel model, String type, String id) throws ArcEventParseException  {
		IArchimateConcept archiConcept = create_archiConcept(type, id);
		model.getDefaultFolderForObject(archiConcept).getElements().add(archiConcept);
		return archiConcept;
	
	}

	/**
	 * THE CREATION 
	 * @param model
	 * @param type
	 * @param id
	 * @param name
	 * @return
	 * @throws ArcEventParseException
	 */
	public IArchimateConcept create_inModel_archiConcept(IArchimateModel model, String type, String id, String name, boolean mustBlockDefaultFolderAttribution) throws ArcEventParseException  {
		IArchimateConcept archiConcept = create_archiConcept(type, id, name);
		if (!mustBlockDefaultFolderAttribution) {
			model.getDefaultFolderForObject(archiConcept).getElements().add(archiConcept);
		}

		return archiConcept;
	
	}
	
	public IArchimateConcept create_inModel_archiConcept_Completed(IArchimateModel model, String type, String id, String name, String docu, String[] profiles, boolean mustBlockDefaultFolderAttribution) throws ArcEventParseException  {
		IArchimateConcept archiConcept = create_inModel_archiConcept(model, type, id, name, mustBlockDefaultFolderAttribution);

		archiConcept.setDocumentation(docu);

		return archiConcept;
	
	}
	
	
	protected IArchimateConcept archiConcept_affect_ID(IArchimateConcept archiConcept, String id) throws ArcEventParseException  {
        
        if(!StringUtils.isSet(id)) {
            id = generateID();
        }
        else {
            checkIDForInvalidCharacters(id);
        }
        
        archiConcept.setId(id);
        return archiConcept;
	}
	
    private String generateID() {
        return UUIDFactory.createID(null);
    }
    
    
    void checkIDForInvalidCharacters(String id) throws ArcEventParseException {
        if(!id.matches("^[a-zA-Z0-9._-]+$")) { //$NON-NLS-1$
            throw new ArcEventParseException("My - Exception " + id); // Messages.CSVImporter_12 + id);
        }
    }
    
	protected IArchimateConcept archiConcept_affect_name(IArchimateConcept archiConcept, String name) throws ArcEventParseException  {
        
        String normalized = normalise(name);
        
        archiConcept.setName(normalized);
        return archiConcept;
	}

    /**
     * Return a normalised String.
     * Fields such as Name and Properties should not have these characters.
     * A Null string is returned as an empty string
     * All types of CR and LF and TAB characters are converted to single spaces
     */
    String normalise(String s) {
        if(s == null) {
            return ""; //$NON-NLS-1$
        }
        
        // Newlines and Tabs
        s = s.replaceAll("(\r\n|\r|\n|\t)", " ");  //$NON-NLS-1$//$NON-NLS-2$
        
        return s;
    }
    
    /**
     * Set a profile for a newly created concept
     */
    public void setProfileForNewConcept(IArchimateConcept newConcept, IArchimateModel model, String specializationName) {
        ArcArchimateModelUtils.findOrBuild_ProfileForNewConcept(model, newConcept, specializationName);
    }

	
}
