package org.artec.hexa.python;

public class PythonExecutionException extends Exception {
    private static final long serialVersionUID = -6355132688039122090L;
	public PythonExecutionException(String message) { super(message); }
    public PythonExecutionException(String message, Throwable cause) { super(message, cause); }
}