package org.artec.editor.commands;

import org.artec.doma.arcon.abs.IArcLightOn;

abstract public class ArcAbstractCmdAndMore extends ArcAbstractCommand {
	protected IArcLightOn result = null;
	
	protected ArcAbstractCmdAndMore() {
		super();
	}

	@Override
	public void execute() {
		super.execute();
	}
	
	public IArcLightOn getResult() {
		return result;
	}
	
}