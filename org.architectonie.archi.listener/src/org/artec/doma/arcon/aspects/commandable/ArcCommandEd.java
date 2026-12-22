package org.artec.doma.arcon.aspects.commandable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.arcon.aspects.base.commandable.ArcPropertyResolverForArchi;
import org.artec.doma.arcon.aspects.base.commandable.IArcCommandAble;
import org.artec.hexa.inliner.ClipboardUtil;
import org.artec.hexa.iridium.ArcIridiumManager;
import org.eclipse.emf.common.util.EList;
import org.eclipse.jface.action.Action;
import org.iridium.proc.java.executor.IdriCallable;
import org.iridium.proc.java.executor.IdriConsumer;

import com.archimatetool.model.IArchimateConcept;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IArchimateRelationship;
import com.archimatetool.model.IDiagramModelArchimateComponent;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.AccessRelationship;
import com.archimatetool.model.impl.SpecializationRelationship;

/**
 * FEAT_0020_1. - Aspect @CommandAble
 * 
 * Il existe des variables et des références à ces variables
 * 
 * @path @path --> Il existe des commamdes
 * @cmd @cmd.do_something.@start
 * @cmd @cmd.do_somthing($result$).@start
 * 
 *      Pour un path
 * 
 */
public class ArcCommandEd extends ArcLightArcOnArchiElement implements IArcCommandAble {

	private static final String _VAR_PREFIX__FORWARD = ".forward.";
	private static final String _VAR_PREFIX__FROM = ".from.";

	static Log LOGGER = ArcPluginLogger.getLogger(ArcCommandEd.class);

	public ArcCommandEd() {
		super();

	}

	public ArcCommandEd(IArchimateConcept archimateElement) {
		super(archimateElement);

	}

	@Override
	public IProfile createArcOnPrimaryProfile() {
		// TODO Auto-generated method stub
		return null;
	}

	// --- Action pour rafraîchir UNIQUEMENT le DMO sélectionné ---
	static public class CompletingTaskAction extends Action {
		IDiagramModelArchimateComponent selectedComponent;

		public CompletingTaskAction(IDiagramModelArchimateComponent selected) {
			setText("Execute...");
			selectedComponent = selected;

		}

		public CompletingTaskAction(IDiagramModelArchimateComponent selected, String actionLabel) {
			setText(actionLabel);
			selectedComponent = selected;

		}

		@Override
		public void run() {
			if (selectedComponent != null) {
				LOGGER.info("Auto-Completion of " + selectedComponent.getName());
				ArcCommandEd.setArobasedProperty(selectedComponent.getArchimateConcept(), PROPERTY_CMD_MAIN, "...");
				ArcCommandAbleViews.updateArconView(selectedComponent.getArchimateConcept(), selectedComponent);
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour le rafraîchissement");
			}
		}
	}

	// --- Action Runner..
	static public abstract class ExecutingTaskAction extends Action {
		IDiagramModelArchimateComponent selectedComponent;

		protected String actionLabel = null;
		
		public ExecutingTaskAction(IDiagramModelArchimateComponent selected) {
			this.actionLabel = "Execute...";
			setText(actionLabel);
			this.selectedComponent = selected;

		}

		public ExecutingTaskAction(IDiagramModelArchimateComponent selected, String actionLabel,
				String actionCmdResolved) {
			this.actionLabel = actionLabel;
			setText(actionLabel);
			this.selectedComponent = selected;
			setToolTipText(actionCmdResolved);

		}

		@Override
		public void run() {
			if (selectedComponent != null) {
				LOGGER.debug("Run invoke inner_run of " + selectedComponent.getName());
				inner_run();
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour l'execution !");
			}
		}

		public abstract void inner_run();
	}

	
	// --- Action Runner but via Delegation..
	static public class ExecutingTaskDelegatedAction<T> extends ExecutingTaskAction {

		// static IridExecutorManager executorManager =
		// IridExecutorManager.newFixedThreadPool("ArchiCoop Thread Pool");

		IdriCallable<T> callable = null;
		Consumer<T> onSuccess;
		Consumer<Throwable> onFailure;

		public ExecutingTaskDelegatedAction(IDiagramModelArchimateComponent selectedComponent, String actionLabel,
				String actionCmdResolved, IdriCallable<T> callable, IdriConsumer<T> onSuccess,
				IdriConsumer<Throwable> onFailure) {
			super(selectedComponent, actionLabel, actionCmdResolved);
			this.callable = callable;
			this.onFailure = onFailure;
			this.onSuccess = onSuccess;
		}

		@Override
		public void run() {
			if (selectedComponent != null) {
				LOGGER.info("Run invoke inner_run of " + selectedComponent.getName());
				inner_run();
			} else {
				LOGGER.warn("Aucun DMO sélectionné pour l'execution déléguée à un Runner (Callable)");
			}
		}

		public void inner_run() {
			LOGGER.info("Run invoke executorManager.submit(Callable...) of " + selectedComponent.getName());
			ArcIridiumManager.getInstance().getExecutorManager().submit(callable, onSuccess, onFailure);
		}
	}

	public class CommandLine {
		public CommandLine(String name, String parameterizedCmd, String evaluatedCmd) {
			super();
			this.name = name;
			this.parameterizedCmd = parameterizedCmd;
			this.cmd = evaluate(evaluatedCmd);
		}

		private String evaluate(String possiblyParameterizedCmd) {
			return possiblyParameterizedCmd;
		}

		String name;
		String parameterizedCmd;
		String cmd;

	}

	public class CommandLineBag extends HashSet<CommandLine> {

		private static final long serialVersionUID = 1220511068190177610L;

	}

	public CommandLineBag buildCommandBag() {
		if (archimateElement == null) {
			return null;
		} else {
			// FEAT_0022 - Cmd Clipboarded with $var$ Resolution
			// Résolution avec IProperties
			Map<String, String> contextualProperties = new HashMap<String, String>();
			contextualProperties.put("$name$", archimateElement.getName());
			contextualProperties.put("$documentation$", archimateElement.getDocumentation());
			if (archimateElement.getPrimaryProfile() != null) {
				contextualProperties.put("$profile$", archimateElement.getPrimaryProfile().getName());
			}
			EList<IArchimateRelationship> targetRelations = archimateElement.getTargetRelationships();
			EList<IArchimateRelationship> sourceRelations = archimateElement.getSourceRelationships();

			if (targetRelations != null) {
				contextualProperties.put("$targetRelationships$", targetRelations.size() + "");
				for (IArchimateRelationship rel : targetRelations) {
					String relation_name = (rel.getName() != null && !rel.getName().trim().isEmpty()) ? rel.getName()
							: null;
					if (relation_name != null) {
						String prefix = _VAR_PREFIX__FROM + relation_name + ".";
						EList<IProperty> propertiesOfSource = rel.getSource().getProperties();

						for (IProperty propOf : propertiesOfSource) {
							addPrefixedPropertyIfVariableTo(contextualProperties, prefix, propOf);
						}
					}
				}
			}
			if (sourceRelations != null) {
				contextualProperties.put("$sourceRelationship$", sourceRelations.size() + "");
				for (IArchimateRelationship rel : sourceRelations) { // accessRelationhip accessType 1 (read) 0 (write)
					String relation_name = (rel.getName() != null && !rel.getName().trim().isEmpty()) ? rel.getName()
							: null;
					if (relation_name != null) {

						String prefix = null;
						if ((rel instanceof AccessRelationship accessRel && accessRel.getAccessType() == 1)
								|| (rel instanceof SpecializationRelationship specRel)) {
							prefix = _VAR_PREFIX__FROM;
						} else {
							prefix = _VAR_PREFIX__FORWARD;
						}
						prefix = prefix + relation_name + ".";
						EList<IProperty> propertiesOf = rel.getTarget().getProperties();

						for (IProperty propOf : propertiesOf) {
							addPrefixedPropertyIfVariableTo(contextualProperties, prefix, propOf);
						}
					}
				}

			}

			ArcEnrichedPropertiesMap enrichedMap = ArcPropertyResolverForArchi
					.resolveVariablesToEnrichedMap(archimateElement, contextualProperties);
			// Map<String, String> solved =
			// ArcPropertyResolverForArchi.resolveVariables(archimateElement);

			CommandLineBag bag = new CommandLineBag();
			for (IProperty p : archimateElement.getProperties()) {
				if (p.getKey().startsWith(ASPECT_COMMANDABLE_AROBASE_NAME)
						&& p.getKey().endsWith(IArcCommandAble.ASPECT_COMMANDABLE_MARKER_START)) {
					CommandLine line = new CommandLine(p.getKey(), p.getValue(),
							enrichedMap.get(p.getKey()).getResolvedValue());
					bag.add(line);
				}
			}
			return bag;

		}

	}

	/**
	 * @param contextualProperties
	 * @param prefix
	 * @param propOf
	 */
	private static final void addPrefixedPropertyIfVariableTo(Map<String, String> contextualProperties, String prefix,
			IProperty propOf) {
		if (propOf.getKey() != null) {
			String trimedKey = propOf.getKey().trim();
			String expandedKey = null;
			if (IArcCommandAble.isDoubleGuardedVariable(trimedKey)) {
				expandedKey = IArcCommandAble._SS_MARKER + prefix
						+ trimedKey.replaceFirst(IArcCommandAble._SS_REPLACER, "");
				contextualProperties.put(expandedKey, propOf.getValue());
			} else if (IArcCommandAble.isSimpleGuardedVariable(trimedKey)) {
				expandedKey = IArcCommandAble._S_MARKER + prefix
						+ trimedKey.replaceFirst(IArcCommandAble._S_REPLACER, "");
				contextualProperties.put(expandedKey, propOf.getValue());
			}

		}
	}

	public static CommandLineBag buildCommandBag(IArchimateConcept archimateElement) {
		ArcCommandEd cmdEd = new ArcCommandEd(archimateElement);
		return cmdEd.buildCommandBag();
	}

	/**
	 * FEAT_0020_1.1. - Command Bag par les menus contextuels
	 * 
	 * @param selectedComponent
	 * @return
	 */
	public static Set<ExecutingTaskAction> buildTaskActionSet(IDiagramModelArchimateComponent selectedComponent) {

		CommandLineBag bag = buildCommandBag(selectedComponent.getArchimateConcept());
		Set<ExecutingTaskAction> ret = new HashSet<ArcCommandEd.ExecutingTaskAction>();
		for (CommandLine cline : bag) {

			ExecutingTaskAction action = new ArcCommandEd.ExecutingTaskAction(selectedComponent, cline.name,
					cline.cmd) {
				@Override
				public void inner_run() {
					// FEAT_0022 - Cmd Clipboarded with $var$ Resolution
					LOGGER.info(cline.parameterizedCmd + " :> is executable... and give :> " + cline.cmd);
					ClipboardUtil.copyToClipboard(cline.cmd);
				}
			};
			ret.add(action);
		}
		return ret;
	}
	

	
	// --- Action Runner..
	static public abstract class ExecutingTaskActionOnModel extends Action {
		IArchimateModel selectedModel;

		protected String actionLabel = null;
		
		public ExecutingTaskActionOnModel(IArchimateModel selected) {
			this.actionLabel = "Execute...";
			setText(actionLabel);
			this.selectedModel = selected;

		}

		public ExecutingTaskActionOnModel(IArchimateModel selected, String actionLabel,
				String actionCmdResolved) {
			this.actionLabel = actionLabel;
			setText(actionLabel);
			this.selectedModel = selected;
			setToolTipText(actionCmdResolved);

		}

		@Override
		public void run() {
			if (selectedModel != null) {
				LOGGER.debug("Run invoke inner_run of " + selectedModel.getName());
				inner_run();
			} else {
				LOGGER.warn("Aucun Model sélectionné pour l'execution !");
			}
		}

		public abstract void inner_run();
	}

}
