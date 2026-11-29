package org.artec.doma;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import com.archimatetool.editor.utils.StringUtils;
import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.util.ArchimateModelUtils;
import com.archimatetool.model.util.UUIDFactory;

public class ArcEventsImport {

    private IArchimateModel targetModel;
    
    IArchimateModel newModel;
    
    // New relations
    Map<String, IArchimateRelationship> newRelations = new HashMap<>();
    
    // New properties
    Map<IProperties, List<IProperty>> newProperties = new HashMap<>();

    // IArchimateRelationship -> Source/Target IDs in two String array objects [0] and [1]
    Map<IArchimateRelationship, String[]> relationshipSourceTargets = new HashMap<>();
    
    // Lookup cache
    Map<String, IArchimateModelObject> objectLookup = new HashMap<>();
    
    
    /**
     * Create an Archimate Element from a given eventRecord
     * See ref : private void createElementFromRecord(evtRecord evtRecord) throws EventParseException {
     * @throws ArcEventParseException 
     */
    
    private void createElementFromEvent(HashMap<String, String> evtRecord) throws ArcEventParseException {
    	// ID
        String id = evtRecord.get(0);
        
        if(!StringUtils.isSet(id)) {
            id = generateID();
        }
        else {
            checkIDForInvalidCharacters(id);
        }
        
        // Class type
        String type = evtRecord.get(1);
        EClass eClass = (EClass)IArchimatePackage.eINSTANCE.getEClassifier(type);
        // Can only be Archimate element type
        if(!ArcEClassFactory.getFactory().isArchimateElementEClass(eClass)) {
            throw new ArcEventParseException(Messages.EventImporter_3);
        }

        IArchimateElement element = (IArchimateElement)findObjectInModel(id, eClass);
        if(element == null) {
            element = (IArchimateElement)IArchimateFactory.eINSTANCE.create(eClass);
            element.setId(id);
            newModel.getDefaultFolderForObject(element).getElements().add(element);
            objectLookup.put(element.getId(), element);
        }

        String name = normalise(evtRecord.get(2));
        element.setName(name);

        String documentation = evtRecord.get(3);
        element.setDocumentation(documentation);

        // If we have a specialization name then create and add a new Profile
        // Specialization is optional
        String specializationName = evtRecord.size() > 4 ? evtRecord.get(4) : null;
        if(StringUtils.isSet(specializationName)) {
            setProfileForNewConcept(element, specializationName);
        }
    }

    private String generateID() {
        return UUIDFactory.createID(null);
    }
    
    void checkIDForInvalidCharacters(String id) throws ArcEventParseException {
        if(!id.matches("^[a-zA-Z0-9._-]+$")) { //$NON-NLS-1$
            throw new ArcEventParseException("My - Exception " + id); // Messages.CSVImporter_12 + id);
        }
    }


    
    /**
     * Find an existing object in the target model given its id and class type. Return null if not found.
     */
    EObject findObjectInModel(String id, EClass eClass) throws ArcEventParseException {
        EObject eObject = objectLookup.get(id);
        
        // Found an element with this id
        if(eObject != null) {
            // class matches
            if(eClass != null && eClass.isInstance(eObject)) {
                return eObject;
            }
            // Not the right class, so that's an error we should report
            else {
                throw new ArcEventParseException(Messages.EventImporter_9 + id);
            }
        }
        
        // Not found
        return null;
    }
    
    /**
     * Find a referenced concept in the model
     */
    IArchimateConcept findReferencedConcept(String id) throws ArcEventParseException {
        EObject eObject = objectLookup.get(id);
        
        // Not found
        if(eObject == null) {
            throw new ArcEventParseException(Messages.EventImporter_10 + id);
        }
        
        // Check eClass type
        if(!ArcEClassFactory.getFactory().isArchimateConceptEClass(eObject.eClass())) {
            throw new ArcEventParseException(Messages.EventImporter_11 + id);
        }

        return (IArchimateConcept)eObject;
    }
    

    /**
     * Set a profile for a newly created concept
     */
    private void setProfileForNewConcept(IArchimateConcept newConcept, String specializationName) {
        // Do we have a matching Profile in the model?
        IProfile profile = ArchimateModelUtils.getProfileByNameAndType(newModel, specializationName, newConcept.eClass().getName());
        
        // No, so create a new Profile
        if(profile == null) {
            profile = IArchimateFactory.eINSTANCE.createProfile();
            profile.setName(specializationName);
            profile.setConceptType(newConcept.eClass().getName());
            newModel.getProfiles().add(profile);
        }
        
        // Assign it
        newConcept.getProfiles().add(profile);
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
    
}
