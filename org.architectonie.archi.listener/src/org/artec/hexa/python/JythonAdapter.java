package org.artec.hexa.python;

import java.io.File;
import java.io.IOException;
import java.net.URL;

import org.artec.base.Capability;
import org.artec.base.Infon;
import org.eclipse.core.runtime.FileLocator;
import org.eclipse.core.runtime.Path;
import org.osgi.framework.Bundle;
import org.osgi.framework.FrameworkUtil;
import org.python.core.PyObject;
import org.python.util.PythonInterpreter;

/**
 * 
 * https://www.jython.org/download
 */
public class JythonAdapter implements PythonPort {
    @Override
    public Object execute(Infon<?> infon, String script, String scriptTitle) throws PythonExecutionException {
    	String pythonHome = "";
    	try {
    		pythonHome = configure_jython();
    		System.setProperty("python.import.site", "false");
    	}
    	catch (PythonExecutionException ex) {
    		System.setProperty("python.import.site", "false");
    		pythonHome = "undefined.";
    	}
		
        // --- Préambule ---
        System.out.println(
            String.format(
                "[Exa.gonale::Jython] %s | Python 2.7.3 (Jython) \n    — python.home=%s",
                new java.util.Date(),
                pythonHome
            )
        );
        System.out.println("[Script] " + scriptTitle);

        // --- Vérification des capacités ---
        if (!infon.getCapabilities().contains(Capability.EMBEDDED_PYTHON)) {
            throw new PythonExecutionException("Contrat non respecté : EMBEDDED_PYTHON requis.");
        }

        // --- Exécution ---
        PythonInterpreter pyInterp = new PythonInterpreter();
        try {
            pyInterp.set("data", infon.getPayload());
            pyInterp.exec(script);
            PyObject result = pyInterp.get("result");
            if (result == null) {
                throw new PythonExecutionException("Le script n'a pas défini de variable 'result'.");
            }
            return result.__tojava__(Object.class);
        } catch (Exception e) {
            throw new PythonExecutionException(
                String.format("Échec du script '%s' : %s", scriptTitle, e.getMessage()),
                e
            );
        }
    }

	private String configure_jython() throws PythonExecutionException {
		// --- Configuration de python.home ---
		try {
	    	Bundle bundle = FrameworkUtil.getBundle(JythonAdapter.class);
	        URL jythonJarUrl = FileLocator.find(bundle, new Path("lib/jython-standalone-2.7.4.jar"), null);
	        File jythonJarFile;
	
				jythonJarFile = new File(FileLocator.resolve(jythonJarUrl).getPath());
	
	        String pythonHome = jythonJarFile.getParent(); // Chemin du dossier contenant le JAR
	
	        // Définir python.home
	        System.setProperty("python.home", pythonHome);
	        return pythonHome;
		} catch (IOException e) {
			// TODO Auto-generated catch block
            throw new PythonExecutionException("La librairie Jython n'est pas disponible... " + e);
		} catch (Exception e) {
			// TODO Auto-generated catch block
	        throw new PythonExecutionException("La librairie Jython n'est pas disponible... " + e);
		}
	}
}