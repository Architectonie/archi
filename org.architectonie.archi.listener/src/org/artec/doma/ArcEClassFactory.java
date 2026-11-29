package org.artec.doma;

import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.util.ArchimateModelUtils;
import org.eclipse.emf.ecore.EClass;

public class ArcEClassFactory {

	private static final ArcEClassFactory _factory = new ArcEClassFactory();
	
	protected static final ArcEClassFactory getFactory() {
		return _factory;
	}
	
	static public EClass[] sample_getPhysicalClasses()  {
		return ArchimateModelUtils.getPhysicalClasses();
	}
	
	public EClass getEClass_fromType_asConceptName(String type) throws ArcEventParseException  {
        EClass eClass = (EClass)IArchimatePackage.eINSTANCE.getEClassifier(type);
        // Can only be Archimate element type
        if(!isArchimateConceptEClass(eClass)) {
            throw new ArcEventParseException(Messages.EventImporter_3);
        }
		return eClass;
	}	
	
	
	public EClass getEClass_fromType_asElementName(String type) throws ArcEventParseException  {
        EClass eClass = (EClass)IArchimatePackage.eINSTANCE.getEClassifier(type);
        // Can only be Archimate element type
        if(!isArchimateElementEClass(eClass)) {
            throw new ArcEventParseException(Messages.EventImporter_3);
        }
		return eClass;
	}	
	
	
	
    boolean isArchimateConceptEClass(EClass eClass) {
        return eClass != null && IArchimatePackage.eINSTANCE.getArchimateConcept().isSuperTypeOf(eClass);
    }
    

    
    boolean isArchimateElementEClass(EClass eClass) {
        return eClass != null && IArchimatePackage.eINSTANCE.getArchimateElement().isSuperTypeOf(eClass);
    }
	
}
