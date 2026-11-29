package org.artec.doma.arcon;

import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.eclipse.emf.ecore.EFactory;

public interface IArcFactory extends EFactory{
	
	/**
	 * 
	 */
    IArcFactory eINSTANCE = org.artec.doma.arcon.impl.ArcFactoryImpl.init();

    ArcJiraEvent createArcJiraEvent();
    ArcProjectWorkPackage createArcProjectWorkPackage();
    ArcTaskEvent createArcTaskEvent();
}