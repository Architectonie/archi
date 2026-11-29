package org.artec.doma;

import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;

import com.archimatetool.model.IArchimateFactory;

public class ArcEObjectFactory {

	private static final ArcEObjectFactory _factory = new ArcEObjectFactory();
	
	protected static final ArcEObjectFactory getFactory() {
		return _factory;
	}
	
	
	public EObject createArchiEObject_fromType_asConceptName(String type) throws ArcEventParseException  {
		EClass eClass = ArcEClassFactory.getFactory().getEClass_fromType_asConceptName(type);
		
		// Eclass cannot be null, by exception.
		
		EObject eObject = IArchimateFactory.eINSTANCE.create(eClass);
		
		return eObject;
	
	}
}
