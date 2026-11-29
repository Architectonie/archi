package org.artec.hexa.python;


import java.util.Map;
import java.util.Set;

import org.artec.base.Capability;
import org.artec.base.Infon;
import org.artec.base.StandardInfon;

public class ExaPythonMain {
	
	public static void main(String[] args) {
        // 1. Création d'un Infon compatible Jython
		Map<String, Integer> data = Map.of("a", 1, "b", 2);
		Set<Capability> capabilities = Set.of(Capability.PYTHON_SCRIPTABLE, Capability.EMBEDDED_PYTHON);
		Infon<Map<String, Integer>> infon = new StandardInfon<>(data, capabilities, "python:3:dict");

		// 2. Script avec intitulé
		String scriptTitle = "Calcul de la somme et du produit";
		String script = ""
		    + "sum_ab = data['a'] + data['b']\n"
		    + "product_ab = data['a'] * data['b']\n"
		    + "result = {'sum': sum_ab, 'product': product_ab}";

        // 2. Initialisation du core et registration du port Jython
        ExagonCore core = new ExagonCore();
        core.registerPort(Capability.EMBEDDED_PYTHON, new JythonAdapter());

        // 3. Exécution d'un script Python
        try {
            Object result = core.route(infon, script, scriptTitle);
            System.out.println("Result: " + result); // Affiche {sum=3}
        } catch (PythonExecutionException e) {
            e.printStackTrace();
        }
    }	
}
