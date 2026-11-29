package org.artec.doma.arcon.base;

/**
 * @See : https://github.com/archimatetool/archi/wiki/Label-Expressions
 */
public interface ArcLabelExpressionUtil {

	String D_NAME = "${name}";
	String D_TYPE  = "${type}";
	CharSequence D_SPECIALIZATION = "${specialization}";
	String LABEL__FOLDER__VIEW__FIRST_GROUP__TASK_LABEL__TYPE = "$vfolder{name} - $parent{name} \n $composition:source{name} - ${property:@task.Label} \n [${type}]";
	String LABEL__NAME__aro_TASK_LABEL__aro_TASK_COMPLETION = "${name} - ${property:@task.Label} [${property:@task.Completion}]";
	static String getPropertyMarker(String string) {

		return "${property:" + string + "}";
	}

}
