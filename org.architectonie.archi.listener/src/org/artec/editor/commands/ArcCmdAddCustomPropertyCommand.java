package org.artec.editor.commands;

import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProperty;

public class ArcCmdAddCustomPropertyCommand extends ArcAbstractCommand {
	private final IArchimateModel model;
    private final IProperty property;

    public ArcCmdAddCustomPropertyCommand(IArchimateModel model, IProperty property) {
        super("Ajouter une propriété personnalisée");
        this.model = model;
        this.property = property;
    }

    @Override
    public void execute() {
        model.getProperties().add(property);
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
