package org.artec.doma.arcon.impl;

import org.artec.doma.arcon.ArcProjectWorkPackage;
import org.artec.doma.arcon.IArcFactory;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.aaa.one.ArcJiraEvent;
import org.artec.doma.arcon.aaa.one.ArcTaskEvent;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EObject;
import org.eclipse.emf.ecore.EPackage;
import org.eclipse.emf.ecore.impl.EFactoryImpl;
import org.eclipse.emf.ecore.plugin.EcorePlugin;
import org.soe.accroc.ArcAccrocheurUtil;
import org.soe.accroc.IProject;
import org.soe.tasking.ITask;
import org.soe.tasking.Task;

/**
 * FEAT_007 - Factory of Arcon Concept from inlining.
 */
public class ArcFactoryImpl extends EFactoryImpl implements IArcFactory {

	/**
	 * Creates the default factory implementation. <!-- begin-user-doc --> <!--
	 * end-user-doc -->
	 * 
	 * @generated
	 */
	public static IArcFactory init() {
		try {
			IArcFactory theArchimateFactory = (IArcFactory) EPackage.Registry.INSTANCE.getEFactory(IArcPackage.eNS_URI);
			if (theArchimateFactory != null) {
				return theArchimateFactory;
			}
		} catch (Exception exception) {
			EcorePlugin.INSTANCE.log(exception);
		}
		return new ArcFactoryImpl();
	}

	/**
	 * Creates an instance of the factory. <!-- begin-user-doc --> <!-- end-user-doc
	 * -->
	 * 
	 * @generated
	 */
	public ArcFactoryImpl() {
		super();
	}

	/**
	 * <!-- begin-user-doc --> <!-- end-user-doc -->
	 * 
	 * @generated
	 */
	@Override
	public EObject create(EClass eClass) {
		switch (eClass.getClassifierID()) {
		case IArcPackage.ARC_TYPE__JIRA_EVENT_ID:
			return createArcJiraEvent();
//		case IArcPackage.ARC_TYPE__TASK_EVENT__ID:
//			return createArcTaskEvent();
		case IArcPackage.ARC_TYPE__PROJECT_WP__ID:
			return createArcProjectWorkPackage();
		default:
			throw new IllegalArgumentException("The class '" + eClass.getName() + "' is not a valid classifier"); //$NON-NLS-1$ //$NON-NLS-2$
		}
	}

	@Override
	public ArcJiraEvent createArcJiraEvent() {
		ArcJiraEvent event = new ArcJiraEvent();
		return event;
	}

	@Override
	public ArcProjectWorkPackage createArcProjectWorkPackage() {
		IProject projet = (IProject) ArcAccrocheurUtil.getInstance().parseSingle("P_2023 - Cloud Migration");
		ArcProjectWorkPackage event = new ArcProjectWorkPackage();
		event.setProject(projet);
		return event;
	}

	@Override
	public ArcTaskEvent createArcTaskEvent() {
		ArcTaskEvent event = new ArcTaskEvent();
		ITask task = Task.builder().projet("[P_10956 - Docker]").label("Update Docker configuration").build();
		event.setTask(task);
		return event;
	}
}