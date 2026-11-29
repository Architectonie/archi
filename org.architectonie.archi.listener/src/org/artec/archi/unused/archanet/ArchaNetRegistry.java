package org.artec.archi.unused.archanet;

import java.util.*;

public class ArchaNetRegistry {
    private static final ArchaNetRegistry INSTANCE = new ArchaNetRegistry();
    private final Map<String, IArchaNet> graphs = new HashMap<>();

    private ArchaNetRegistry() {}

    public static ArchaNetRegistry getInstance() {
        return INSTANCE;
    }

    public void registerGraph(String namespace, IArchaNet graph) {
        graphs.put(namespace, graph);
    }

    public IArchaNet getGraph(String namespace) {
        return graphs.get(namespace);
    }

    public Set<String> getAvailableNamespaces() {
        return graphs.keySet();
    }
}