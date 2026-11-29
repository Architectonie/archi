package org.artec.hexa.python;
import java.util.HashMap;
import java.util.Map;

import org.artec.base.Capability;
import org.artec.base.Infon;

public class ExagonCore {
    private final Map<Capability, PythonPort> ports = new HashMap<>();

    public void registerPort(Capability capability, PythonPort port) {
        ports.put(capability, port);
    }

    public Object route(Infon<?> infon, String script, String scriptTitle) throws PythonExecutionException {
        for (Capability capability : infon.getCapabilities()) {
            if (ports.containsKey(capability)) {
                return ports.get(capability).execute(infon, script, scriptTitle);
            }
        }
        throw new PythonExecutionException("No compatible port found for Infon: " + infon.getContractId());
    }
}