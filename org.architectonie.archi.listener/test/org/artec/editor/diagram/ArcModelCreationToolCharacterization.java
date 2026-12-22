package org.artec.editor.diagram;

import java.lang.reflect.Field;

import org.artec.doma.arcon.ArcModel;
import org.eclipse.gef.EditPartViewer;
import org.eclipse.gef.Tool;
import org.eclipse.gef.palette.ToolEntry;
import org.eclipse.gef.tools.CreationTool;
import org.eclipse.jface.resource.ImageDescriptor;
import org.eclipse.swt.SWT;
import org.eclipse.swt.events.MouseEvent;

/** Caractérisation headless de la création d'un ArcModel depuis la palette. */
public final class ArcModelCreationToolCharacterization {

    private static int checks;
    private static final int GEF_BUTTON_LEFT = 1;
    private static final int GEF_BUTTON_RIGHT = 3;

    private ArcModelCreationToolCharacterization() {
    }

    public static void main(String[] args) {
        ImageDescriptor smallIcon = new ImageDescriptor() { };
        ImageDescriptor largeIcon = new ImageDescriptor() { };
        ArcModelCreationToolEntry entry = new ArcModelCreationToolEntry(smallIcon, largeIcon);
        check(SWT.BUTTON1 != GEF_BUTTON_LEFT,
                "SWT.BUTTON1 est un masque de stateMask, pas le numéro de MouseEvent.button");
        check(entry instanceof ToolEntry, "L'entrée ArcModel doit rester une entrée palette");
        check(entry.getTemplate() != null,
                "L'entrée ArcModel conserve son template de glisser-déposer");
        check(ArcModel.MSG_CREATE_TOOLTIPS.equals(entry.getLabel()), "Le libellé palette est préservé");
        check(ArcModel.MSG_CREATE_TOOLTIPS.equals(entry.getDescription()), "La description palette est préservée");
        check(entry.getSmallIcon() == smallIcon, "La petite icône palette est préservée");
        check(entry.getLargeIcon() == largeIcon, "La grande icône palette est préservée");

        Tool createdTool = entry.createTool();
        check(createdTool instanceof ArcModelCreationTool, "L'entrée doit instancier son outil dédié");
        check(!(createdTool instanceof CreationTool),
                "L'outil ArcModel ne doit jamais exécuter un CreateDiagramObjectCommand");

        ProbeTool tool = new ProbeTool();
        tool.initialState();
        tool.hover();
        tool.move();
        tool.drag();
        check(tool.creations == 0, "Survol, déplacement et glisser ne doivent créer aucun modèle");
        check(tool.finishes == 0, "Les événements preliminaires ne terminent pas l'outil");

        check(!tool.up(GEF_BUTTON_RIGHT), "Le bouton droit ne déclenche pas la création ArcModel");
        check(tool.creations == 0 && tool.finishes == 0, "Le bouton droit est sans effet");

        check(tool.up(GEF_BUTTON_LEFT), "Le bouton gauche déclenche l'action ArcModel");
        check(tool.creations == 1, "Un clic gauche exécute exactement une action de création");
        check(tool.finishes == 1, "Le clic gauche termine le cycle de l'outil");
        check(tool.terminal(), "L'outil atteint son état terminal après la création");

        check(!tool.up(GEF_BUTTON_LEFT), "Un évènement après l'état terminal est ignoré");
        check(tool.creations == 1 && tool.finishes == 1, "Aucun second modèle n'est créé après terminaison");

        ProbeTool failingTool = new ProbeTool();
        failingTool.failCreation = true;
        failingTool.initialState();
        check(failingTool.up(GEF_BUTTON_LEFT), "Une erreur métier ne doit pas casser la boucle évènementielle");
        check(failingTool.creations == 1 && failingTool.finishes == 1,
                "L'outil termine proprement même si l'action échoue");
        check(failingTool.terminal(), "L'outil reste terminal après un échec de création");

        System.out.println("OK ArcModelCreationTool : " + checks + " checks");
    }

    private static final class ProbeTool extends ArcModelCreationTool {
        private int creations;
        private int finishes;
        private boolean failCreation;
        private boolean lastUpResult;

        @Override
        protected Runnable newCreationAction() {
            return () -> {
                creations++;
                if (failCreation) {
                    throw new IllegalStateException("Échec simulé de création ArcModel");
                }
            };
        }

        @Override
        protected void handleFinished() {
            finishes++;
        }

        private void initialState() {
            setState(STATE_INITIAL);
        }

        @Override
        protected boolean handleButtonUp(int button) {
            lastUpResult = super.handleButtonUp(button);
            return lastUpResult;
        }

        @Override
        public void setViewer(EditPartViewer viewer) {
            // Pas de Display ni de Control dans ce harnais headless.
        }

        private boolean up(int button) {
            mouseDown(newMouseEvent(button), null);
            mouseUp(newMouseEvent(button), null);
            return lastUpResult;
        }

        private void hover() {
            handleHover();
        }

        private void move() {
            handleMove();
        }

        private void drag() {
            handleDragInProgress();
        }

        private boolean terminal() {
            return isInState(STATE_TERMINAL);
        }
    }

    private static MouseEvent newMouseEvent(int button) {
        try {
            // MouseEvent exige normalement un Widget SWT vivant. Seuls ses champs
            // publics sont lus ici, comme pour le DropTargetEvent du harnais drop.
            Field field = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
            field.setAccessible(true);
            sun.misc.Unsafe unsafe = (sun.misc.Unsafe) field.get(null);
            MouseEvent event = (MouseEvent) unsafe.allocateInstance(MouseEvent.class);
            event.button = button;
            event.x = 15;
            event.y = 25;
            return event;
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
