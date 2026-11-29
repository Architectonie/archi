package org.artec.archi.unused.archanet;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.base.ArcPropertyList;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IProperty;

/**
 * Résolveur de variables utilisant un graphe de dépendances de type
 * "container". Résout les variables de type @cmd et $var$ en remontant les
 * dépendances structurelles (héritage, agrégation, composition, réalisation)
 * entre les concepts Archimate.
 */
public class VariableResolverWithGraph {
	private final ContainerDependencyGraph dependencyGraph;

	/**
	 * Constructeur.
	 * 
	 * @param dependencyGraph Le graphe de dépendances de type "container" à
	 *                        utiliser.
	 */
	public VariableResolverWithGraph(ContainerDependencyGraph dependencyGraph) {
		this.dependencyGraph = Objects.requireNonNull(dependencyGraph,
				"Le graphe de dépendances ne peut pas être null.");
	}

	// --- Méthodes publiques pour résoudre les variables ---

	/**
	 * Résout une variable dans un contexte donné.
	 * 
	 * @param variable   La variable à résoudre (ex: "@cmd" ou "$var$").
	 * @param properties Les propriétés disponibles pour la résolution.
	 * @param context    Le contexte (concept Archimate) dans lequel la variable est
	 *                   résolue.
	 * @return La valeur résolue de la variable, ou la variable elle-même si non
	 *         résolue.
	 */
	public String resolveVariable(String variable, Map<String, String> properties, IArchimateConcept context) {
		if (variable == null || variable.isEmpty()) {
			return variable;
		}

		// 1. Résoudre les variables de type "@cmd"
		if (variable.startsWith("@")) {
			return resolveArobaseVariable(variable, properties, context);
		}
		// 2. Résoudre les variables de type "$var$"
		else if (variable.startsWith("$") && variable.endsWith("$")) {
			return resolveDollarVariable(variable, properties, context);
		}
		// 3. Retourner la variable non résolue
		return variable;
	}

	/**
	 * Résout une variable de type "@cmd".
	 * 
	 * @param variable   La variable (ex: "@cmd").
	 * @param properties Les propriétés disponibles.
	 * @param context    Le contexte (concept Archimate).
	 * @return La valeur résolue, ou la variable elle-même si non trouvée.
	 */
	private String resolveArobaseVariable(String variable, Map<String, String> properties, IArchimateConcept context) {
		String cmd = variable.substring(1).trim();
		// 1. Chercher dans les propriétés du contexte actuel
		if (properties.containsKey(cmd)) {
			return properties.get(cmd);
		}
		// 2. Chercher dans les propriétés des parents (via les dépendances "container")
		for (IArchimateConcept parent : dependencyGraph.getParentConcepts(context)) {
			String resolved = resolveArobaseVariable(variable, getPropertiesForConcept(parent), parent);
			if (!resolved.equals(variable)) {
				return resolved;
			}
		}
		// 3. Retourner la variable non résolue
		return variable;
	}

	/**
	 * Résout une variable de type "$var$".
	 * 
	 * @param variable   La variable (ex: "$var$").
	 * @param properties Les propriétés disponibles.
	 * @param context    Le contexte (concept Archimate).
	 * @return La valeur résolue, ou la variable elle-même si non trouvée.
	 */
	private String resolveDollarVariable(String variable, Map<String, String> properties, IArchimateConcept context) {
		String var = variable.substring(1, variable.length() - 1).trim();
		// 1. Chercher dans les propriétés du contexte actuel
		if (properties.containsKey(var)) {
			return properties.get(var);
		}
		// 2. Chercher dans les propriétés des parents (via les dépendances "container")
		for (IArchimateConcept parent : dependencyGraph.getParentConcepts(context)) {
			String resolved = resolveDollarVariable(variable, getPropertiesForConcept(parent), parent);
			if (!resolved.equals(variable)) {
				return resolved;
			}
		}
		// 3. Retourner la variable non résolue
		return variable;
	}

	// --- Méthodes utilitaires ---

	/**
	 * Obtient les propriétés d'un concept Archimate sous forme de Map<String,
	 * String>.
	 * 
	 * @param concept Le concept Archimate.
	 * @return Une Map des propriétés (clé -> valeur).
	 */
	private Map<String, String> getPropertiesForConcept(IArchimateConcept concept) {
		Map<String, String> properties = new HashMap<>();
		ArcPropertyList props = ArcArchiProperties.getPropertyList(concept.getProperties());
		if (props != null) {
			for (IProperty prop : props.getProperties()) {
				properties.put(prop.getKey(), prop.getValue());
			}
		}
		return properties;
	}

	/**
	 * Vérifie si une valeur contient des variables non résolues.
	 * 
	 * @param value La valeur à vérifier.
	 * @return true si la valeur contient des variables non résolues, false sinon.
	 */
	public boolean hasUnresolvedVariables(String value) {
		if (value == null) {
			return false;
		}
		// Vérifier les variables de type "@cmd"
		if (value.contains("@")) {
			return true;
		}
		// Vérifier les variables de type "$var$"
		if (value.matches(".*\\$\\w+\\$.*")) {
			return true;
		}
		return false;
	}

	/**
	 * Résout toutes les variables dans une Map de propriétés, en tenant compte des
	 * dépendances.
	 * 
	 * @param properties Les propriétés à résoudre.
	 * @param context    Le contexte (concept Archimate) pour la résolution.
	 * @return Une nouvelle Map avec les variables résolues.
	 */
	public Map<String, String> resolveAllVariables(Map<String, String> properties, IArchimateConcept context) {
		Map<String, String> resolvedProperties = new HashMap<>(properties);
		boolean changed;
		int iterations = 0;
		final int MAX_ITERATIONS = 10; // Éviter les boucles infinies

		do {
			changed = false;
			iterations++;
			if (iterations > MAX_ITERATIONS) {
				throw new IllegalStateException(
						"Trop d'itérations pour résoudre les variables. Dépendances circulaires possibles.");
			}

			Map<String, String> newResolvedProperties = new HashMap<>(resolvedProperties);
			for (Map.Entry<String, String> entry : resolvedProperties.entrySet()) {
				String key = entry.getKey();
				String value = entry.getValue();

				if (value != null && hasUnresolvedVariables(value)) {
					// Résoudre les variables dans la valeur
					String newValue = resolveVariableInString(value, resolvedProperties, context);
					if (!newValue.equals(value)) {
						newResolvedProperties.put(key, newValue);
						changed = true;
					}
				}
			}
			resolvedProperties = newResolvedProperties;
		} while (changed);

		return resolvedProperties;
	}

	/**
	 * Résout toutes les variables dans une chaîne de caractères.
	 * 
	 * @param value      La chaîne à résoudre.
	 * @param properties Les propriétés disponibles.
	 * @param context    Le contexte (concept Archimate).
	 * @return La chaîne avec les variables résolues.
	 */
	private String resolveVariableInString(String value, Map<String, String> properties, IArchimateConcept context) {
		// Résoudre les variables de type "@cmd"
		String resolvedValue = value;
		int atIndex;
		while ((atIndex = resolvedValue.indexOf('@')) != -1) {
			int endIndex = resolvedValue.indexOf(' ', atIndex);
			if (endIndex == -1) {
				endIndex = resolvedValue.length();
			}
			String variable = resolvedValue.substring(atIndex, endIndex);
			String resolvedVariable = resolveVariable(variable, properties, context);
			resolvedValue = resolvedValue.replace(variable, resolvedVariable);
		}

		// Résoudre les variables de type "$var$"
		int dollarIndex;
		while ((dollarIndex = resolvedValue.indexOf('$')) != -1) {
			int endDollarIndex = resolvedValue.indexOf('$', dollarIndex + 1);
			if (endDollarIndex != -1) {
				String variable = resolvedValue.substring(dollarIndex, endDollarIndex + 1);
				String resolvedVariable = resolveVariable(variable, properties, context);
				resolvedValue = resolvedValue.replace(variable, resolvedVariable);
			} else {
				break; // Pas de '$' fermant, on arrête
			}
		}

		return resolvedValue;
	}

	// --- Méthodes pour résoudre les variables dans un graphe complet ---

	/**
	 * Résout toutes les variables pour tous les concepts du graphe, en tenant
	 * compte des dépendances.
	 * 
	 * @return Une Map associant chaque concept à ses propriétés résolues.
	 */
	public Map<IArchimateConcept, Map<String, String>> resolveAllVariablesForGraph() {
		Map<IArchimateConcept, Map<String, String>> resolvedConcepts = new HashMap<>();
		List<IArchimateConcept> sortedConcepts = dependencyGraph.topologicalSort();

		// Résoudre les variables dans l'ordre des dépendances
		for (IArchimateConcept concept : sortedConcepts) {
			Map<String, String> properties = getPropertiesForConcept(concept);
			Map<String, String> resolvedProperties = resolveAllVariables(properties, concept);
			resolvedConcepts.put(concept, resolvedProperties);
		}

		return resolvedConcepts;
	}
}