package org.artec.archi.ext.view;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import org.artec.editor.diagram.ArcModelCreationDropTargetListener;
import org.eclipse.gef.GraphicalViewer;

/** Caractérisation headless de l'enregistrement idempotent et retryable du drop ArcModel. */
public final class ArcModelDropRegistrationCharacterization {

    private static int checks;

    private ArcModelDropRegistrationCharacterization() {
    }

    public static void main(String[] args) {
        ArcArchimateDiagramEditorUtil.registerArcModelDropTarget(null);
        check(true, "Un viewer absent ne doit pas interrompre la décoration de palette");

        AtomicInteger registrations = new AtomicInteger();
        AtomicReference<Object> registeredListener = new AtomicReference<>();
        GraphicalViewer viewer = newViewer(registrations, registeredListener, false);
        ArcArchimateDiagramEditorUtil.registerArcModelDropTarget(viewer);
        ArcArchimateDiagramEditorUtil.registerArcModelDropTarget(viewer);
        check(registrations.get() == 1, "Deux décorations du même viewer ne doivent pas doubler le listener");
        check(registeredListener.get() instanceof ArcModelCreationDropTargetListener,
                "Le listener enregistré doit être celui du drop ArcModel");

        AtomicInteger attempts = new AtomicInteger();
        AtomicReference<Object> retryListener = new AtomicReference<>();
        GraphicalViewer retryViewer = newViewer(attempts, retryListener, true);
        boolean firstFailure = false;
        try {
            ArcArchimateDiagramEditorUtil.registerArcModelDropTarget(retryViewer);
        } catch (RuntimeException expected) {
            firstFailure = true;
        }
        check(firstFailure, "Le harnais doit simuler un premier enregistrement en échec");
        ArcArchimateDiagramEditorUtil.registerArcModelDropTarget(retryViewer);
        check(attempts.get() == 2 && retryListener.get() instanceof ArcModelCreationDropTargetListener,
                "Un retry après échec doit pouvoir enregistrer le listener");

        System.out.println("OK ArcModelDropRegistration : " + checks + " checks");
    }

    private static GraphicalViewer newViewer(AtomicInteger attempts,
            AtomicReference<Object> registeredListener, boolean failFirst) {
        return (GraphicalViewer) Proxy.newProxyInstance(
                ArcModelDropRegistrationCharacterization.class.getClassLoader(),
                new Class<?>[] { GraphicalViewer.class },
                (proxy, method, args) -> {
                    if (method.getName().equals("hashCode")) {
                        return System.identityHashCode(proxy);
                    }
                    if (method.getName().equals("equals")) {
                        return proxy == args[0];
                    }
                    if (method.getName().equals("toString")) {
                        return "GraphicalViewerStub";
                    }
                    if (method.getName().equals("addDropTargetListener")) {
                        int attempt = attempts.incrementAndGet();
                        if (failFirst && attempt == 1) {
                            throw new IllegalStateException("Échec simulé d'enregistrement");
                        }
                        registeredListener.set(args[0]);
                        return null;
                    }
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
