package org.artec.editor.diagram;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;

import org.eclipse.gef.dnd.TemplateTransfer;
import org.eclipse.gef.palette.CombinedTemplateCreationEntry;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.jface.util.DelegatingDropAdapter;
import org.eclipse.swt.dnd.DND;
import org.eclipse.swt.dnd.DropTargetEvent;

import com.archimatetool.editor.diagram.ICreationFactory;
import com.archimatetool.editor.diagram.IDiagramModelEditor;
import com.archimatetool.editor.diagram.dnd.PaletteTemplateTransferDropTargetListener;

/** Caractérisation headless du glisser-déposer ArcModel et de l'ordre des listeners. */
public final class ArcModelCreationDropTargetCharacterization {

    private static int checks;

    private ArcModelCreationDropTargetCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        ArcModelCreationToolEntry entry = new ArcModelCreationToolEntry(
                new ImageDescriptor() { }, new ImageDescriptor() { });
        Object template = entry.getTemplate();
        check(entry instanceof CombinedTemplateCreationEntry,
                "L'entrée doit rester draggable par TemplateTransferDragSourceListener");
        check(template instanceof ICreationFactory,
                "Le template doit pouvoir être refusé par le listener Archi standard");
        check(!((ICreationFactory) template).isUsedFor(null),
                "Le listener Archi standard doit laisser le drop au listener ArcModel");

        boolean factoryGuarded = false;
        try {
            ((ICreationFactory) template).getNewObject();
        } catch (UnsupportedOperationException expected) {
            factoryGuarded = true;
        }
        check(factoryGuarded, "Aucune factory GEF ne doit fabriquer un objet pour un ArcModel racine");

        TemplateTransfer transfer = TemplateTransfer.getInstance();
        try {
            transfer.setTemplate(template);
            DropTargetEvent event = newDropEvent();
            PaletteTemplateTransferDropTargetListener standardListener =
                    new PaletteTemplateTransferDropTargetListener(newEditorStub());
            check(!standardListener.isEnabled(event),
                    "Le listener Archi standard doit refuser le template ArcModel avant CreateRequest");

            ProbeDropTargetListener dedicatedListener = new ProbeDropTargetListener();
            check(dedicatedListener.getTransfer() == transfer,
                    "Le listener dédié doit utiliser le même TemplateTransfer");
            check(dedicatedListener.isEnabled(event),
                    "Le listener dédié doit accepter le template ArcModel");

            DelegatingDropAdapter adapter = new DelegatingDropAdapter();
            adapter.addDropTargetListener(standardListener);
            adapter.addDropTargetListener(dedicatedListener);
            adapter.dragEnter(event);
            adapter.drop(event);
            check(dedicatedListener.creations == 1,
                    "Un drop doit exécuter exactement une action ArcModel");
            check(event.detail == DND.DROP_COPY,
                    "Le drop ArcModel accepté doit conserver l'opération COPY");

            transfer.setTemplate(new Object());
            check(!dedicatedListener.isEnabled(newDropEvent()),
                    "Le listener dédié doit ignorer les templates étrangers");

            transfer.setTemplate(template);
            ProbeDropTargetListener failingListener = new ProbeDropTargetListener();
            failingListener.failCreation = true;
            DropTargetEvent failingEvent = newDropEvent();
            failingListener.drop(failingEvent);
            check(failingListener.creations == 1,
                    "Le drop en échec doit avoir tenté une seule action");
            check(failingEvent.detail == DND.DROP_NONE,
                    "Un échec métier doit terminer le drop en DROP_NONE sans exception SWT");
        } finally {
            transfer.setTemplate(null);
        }

        System.out.println("OK ArcModelCreationDropTarget : " + checks + " checks");
    }

    private static IDiagramModelEditor newEditorStub() {
        return (IDiagramModelEditor) Proxy.newProxyInstance(
                ArcModelCreationDropTargetCharacterization.class.getClassLoader(),
                new Class<?>[] { IDiagramModelEditor.class },
                (proxy, method, args) -> {
                    if (method.getReturnType() == boolean.class) {
                        return false;
                    }
                    if (method.getReturnType() == int.class) {
                        return 0;
                    }
                    return null;
                });
    }

    private static DropTargetEvent newDropEvent() throws Exception {
        // DropTargetEvent exige normalement un Widget SWT vivant. L'allocation sans
        // constructeur suffit ici : seuls ses champs publics sont lus par les listeners.
        Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        field.setAccessible(true);
        sun.misc.Unsafe unsafe = (sun.misc.Unsafe) field.get(null);
        DropTargetEvent event = (DropTargetEvent) unsafe.allocateInstance(DropTargetEvent.class);
        event.dataTypes = TemplateTransfer.getInstance().getSupportedTypes();
        event.detail = DND.DROP_COPY;
        return event;
    }

    private static final class ProbeDropTargetListener extends ArcModelCreationDropTargetListener {
        private int creations;
        private boolean failCreation;

        @Override
        protected Runnable newCreationAction() {
            return () -> {
                creations++;
                if (failCreation) {
                    throw new IllegalStateException("Échec simulé du drop ArcModel");
                }
            };
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
