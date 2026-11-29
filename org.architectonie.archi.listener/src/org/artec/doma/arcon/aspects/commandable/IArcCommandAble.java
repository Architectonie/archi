package org.artec.doma.arcon.aspects.commandable;



import org.artec.doma.arcon.ArcTechnicalProcess;
import org.artec.doma.arcon.aspects.abs.IArcAspectAble;
import org.artec.doma.base.ArcArchiProperties;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.ITechnologyElement;
import com.archimatetool.model.impl.ArchimateConcept;

/**
 * FEAT_0020_1. -  Aspect @CommandAble
 * 
 * 
 * Est commandEd un Concept qui dispose de :  @cmd  ou  @cmd.Main
 *  
 */
public interface IArcCommandAble extends IArcAspectAble {

	public static final String _SS_MARKER = "$$";

	public static final String _SS_REPLACER = "\\$\\$";
	
	public static final char _S_MARKER_CHAR = '$';

	public static final String _S_MARKER = "$";

	public static final String _S_REPLACER = "\\$";
	
	String VARIABLE_MARKER = "$";
	
	String ASPECT_NAME = "§ Commandable §";
	String ASPECT_COMMANDABLE_AROBASE_NAME = "@cmd";

	
	String PROPERTY_ASPECT_COMMANDABLE_AROBASE_ = ASPECT_COMMANDABLE_AROBASE_NAME + "";
	String DEFAULT_CMD_VALUE = "${name}";
	String DEFAULT_PATH_CMD_VALUE = "cd ${name}";
	
	String ASPECT_COMMANDABLE_MARKER_START = "@start";
	
    String PROPERTY_CMD_MAIN = "@cmd.Main";
    String PROPERTY_CMD_DETAILS = "@cmd.Main.Details";
    
    String ASPECT_CMD__LABEL_DEFAULT__NAME_VERSION = "${name} - ${property:$version}";
    
    String SAMPLE__EXPORT = "export AKKA_VERSION=2.10.20";

    String SAMPLE__CMD = "@cmd.get.computed.@result.$name";

    public String VAR_REF__NAME = "${name}";
    
    String TEMPLATE_LABEL = "${name} " + System.lineSeparator() + "--- " + System.lineSeparator() + " ${property:$version}";
    	
    /**
     * 
     * @param instance
     * @return
     */
	@SuppressWarnings("rawtypes")
	static Class isReallyCommandAble(Object instance) {
		if (instance!=null && (instance  instanceof ITechnologyElement)) {
			return ArcCommandEd.class;
		}
		else return null;
	}

	/**
	 * Est commandEd un Concept qui dispose de :  @cmd  ou  @cmd.Main
	 * @param instance
	 * @return
	 */
	static boolean isReallyCommandEd(Object instance) {
		if (instance instanceof ArchimateConcept concept) {
			boolean is = ArcArchiProperties.findPropertyByKey(concept, ASPECT_COMMANDABLE_AROBASE_NAME) != null;
			is = is || ArcArchiProperties.findPropertyByKey(concept, PROPERTY_CMD_MAIN) != null;
			return is;
		} else
			return false;
	}

	public static boolean isDoubleGuardedVariable(String s) {
		return s!=null && s.trim().startsWith(_SS_MARKER) && s.trim().endsWith(_SS_MARKER) && s.trim().length()>=5;
	}
	
	public static boolean isSimpleGuardedVariable(String s) {
		return s!=null && s.trim().startsWith(_S_MARKER) && s.trim().endsWith(_S_MARKER) && s.trim().length()>=3 && s.trim().charAt(1)!=_S_MARKER_CHAR;
	}
	
	public static void init_or_reint_uri(ArcCommandEd element) {
		element.init_or_reint_attribut(PROPERTY_ASPECT_COMMANDABLE_AROBASE_, DEFAULT_CMD_VALUE);
	}

	/**
	 * FEAT_
	 * 
	 * @param archiConcept
	 * @param dmao
	 * @return
	 */
	public static ArcCommandEd updateArconView(IArchimateConcept archiConcept,
			IDiagramModelArchimateComponent dmac) {
		ArcCommandEd lightArcon = new ArcCommandEd(archiConcept);
		init_or_reint_uri(lightArcon);

		if (dmac instanceof IDiagramModelArchimateObject dmao) {
			dmao.setFillColor(ArcTechnicalProcess.FILL_GREEN_EXECUTABLE_33CC33);
			dmao.setLineColor(ArcTechnicalProcess.LINE_GREEN_EXECUTABLE_22AA22);
			dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
			dmao.setLineWidth(3);

			//lightArcon.feedback_on__execute_one_observation(dmao);
		}

		return lightArcon;
	}

}
