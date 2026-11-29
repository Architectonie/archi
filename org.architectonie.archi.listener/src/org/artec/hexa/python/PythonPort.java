package org.artec.hexa.python;

import org.artec.base.Infon;

interface PythonPort {
    Object execute(Infon<?> infon, String script, String scriptTitle) throws PythonExecutionException;
}
