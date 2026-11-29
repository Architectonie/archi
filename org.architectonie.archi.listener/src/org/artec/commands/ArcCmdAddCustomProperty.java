package org.artec.commands;

import org.artec.editor.commands.ArcAbstractCommand;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProperty;

public class ArcCmdAddCustomProperty extends ArcAbstractCommand {
	protected final IArchimateModel model;
	protected final IProperty property;

	public ArcCmdAddCustomProperty(IArchimateModel model, IProperty property) {
		super("Ajouter une propriété personnalisée");
		this.model = model;
		this.property = property;
	}
	
	public ArcCmdAddCustomProperty(IArchimateModel model) {
		super("Ajouter une propriété personnalisée");
		this.model = model;
		this.property = null;
	}

	@Override
	public void execute() {
		if (canExecute()) {
			model.getProperties().add(property);
		}
	}

	@Override
	public void undo() {
		model.getProperties().remove(property);
	}

	@Override
	public boolean canExecute() {
		return model != null && property != null;
	}
}
