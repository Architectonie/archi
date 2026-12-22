package org.artec.editor.diagram;

import org.artec.doma.arcon.IArcPackage;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;

/** Caractérisation headless de la validation des markers du factory de diagramme. */
public final class ArcArchiDiagramModelFactoryCharacterization {

    private static int checks;

    private ArcArchiDiagramModelFactoryCharacterization() {
    }

    public static void main(String[] args) {
        ProbeFactory unknown = new ProbeFactory("MarkerInconnuB2");
        boolean rejected = false;
        try {
            unknown.getNewObject();
        } catch (IllegalArgumentException expected) {
            rejected = true;
        }
        check(rejected, "Un marker inconnu doit être rejeté");
        check(!unknown.baseCreationAttempted, "Un marker inconnu ne doit créer aucun objet de base");

        ProbeFactory known = new ProbeFactory("ArcTask");
        known.getNewObject();
        check(known.baseCreationAttempted, "Un marker connu conserve la création de base");

        ProbeFactory noMarker = new ProbeFactory(null);
        noMarker.getNewObject();
        check(noMarker.baseCreationAttempted, "L'absence de marker conserve le comportement historique");

        EClass realUnknownTemplate = templateWithMarker("MarkerInconnuReelB2");
        RealProbeFactory realUnknown = new RealProbeFactory(realUnknownTemplate);
        boolean realRejected = false;
        try {
            realUnknown.getNewObject();
        } catch (IllegalArgumentException expected) {
            realRejected = true;
        }
        check(realRejected, "La vraie lecture EAnnotation rejette un marker inconnu");
        check(!realUnknown.baseCreationAttempted, "La vraie EClass inconnue ne crée aucun objet de base");

        EClass realKnownTemplate = templateWithMarker("ArcTask");
        RealProbeFactory realKnown = new RealProbeFactory(realKnownTemplate);
        realKnown.getNewObject();
        check(realKnown.baseCreationAttempted, "La vraie EClass connue conserve la création de base");

        System.out.println("OK ArcArchiDiagramModelFactory : " + checks + " checks");
    }

    private static final class ProbeFactory extends ArcArchiDiagramModelFactory {
        private final String marker;
        private boolean baseCreationAttempted;

        private ProbeFactory(String marker) {
            super((EClass) null);
            this.marker = marker;
        }

        @Override
        String getMarkerType() {
            return marker;
        }

        @Override
        Object createBaseObject() {
            baseCreationAttempted = true;
            return null;
        }
    }

    private static EClass templateWithMarker(String marker) {
        EClass template = EcoreFactory.eINSTANCE.createEClass();
        template.setName("Template-" + marker);
        EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
        annotation.setSource(IArcPackage.ARC__ARCHI_OVER__NAMESPACE);
        annotation.getDetails().put(IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE, marker);
        template.getEAnnotations().add(annotation);
        return template;
    }

    /** Utilise la vraie lecture EAnnotation ; seule la création UI est simulée. */
    private static final class RealProbeFactory extends ArcArchiDiagramModelFactory {
        private boolean baseCreationAttempted;

        private RealProbeFactory(EClass template) {
            super(template);
        }

        @Override
        Object createBaseObject() {
            baseCreationAttempted = true;
            return null;
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
