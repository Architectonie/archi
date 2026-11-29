package org.artec.commands;

import org.artec.editor.commands.ArcAbstractCommand;

import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ArchimateFactory;

public class ArcCmdSetUniqueCustomProperty extends ArcAbstractCommand {
	protected final IProperties model;
	protected final String key;
	protected final String value;

	public ArcCmdSetUniqueCustomProperty(IProperties model, IProperty property) {
		super("Fixe l'unique propriété personnalisée");
		this.model = model;
		this.key = property.getKey();
		this.value = property.getValue();
	}
	
	public ArcCmdSetUniqueCustomProperty(IProperties model, String key, String value) {
		super("Fixe l'unique propriété personnalisée");
		this.model = model;
		this.key = key;
		this.value = value;
	}

	@Override
	public void execute() {
		if (canExecute()) {
			model.getProperties().add(ArchimateFactory.eINSTANCE.createProperty(key, value));
		}
	}

	@Override
	public void undo() {
		model.getProperties().remove(ArchimateFactory.eINSTANCE.createProperty(key, value));
	}

	@Override
	public boolean canExecute() {
		return model != null && key != null && value != null;
	}
}