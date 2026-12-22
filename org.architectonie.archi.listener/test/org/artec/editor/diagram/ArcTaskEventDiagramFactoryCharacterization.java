package org.artec.editor.diagram;

import java.time.LocalDate;

import org.artec.archi.model.base.ArchiModelUtils;
import org.artec.doma.arcon.IArcPackage;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.aspects.base.taskable.ArcTaskEventControl;
import org.artec.doma.arcon.impl.ArcArchiEntityAdapter;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.artec.doma.base.ArcArchiProperties;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.ecore.EAnnotation;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.EcoreFactory;
import org.soe.basic.abs.IIdentifiable;
import org.soe.tasking.Task;

import com.archimatetool.model.FolderType;
import com.archimatetool.model.IArchimateDiagramModel;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;

/** Caractérisation headless du chemin palette TaskEvent (clic/drop et redo Archi). */
public final class ArcTaskEventDiagramFactoryCharacterization {

    private static int checks;
    private static int failures;

    private ArcTaskEventDiagramFactoryCharacterization() {
    }

    public static void main(String[] args) {
        run("Création clic", () -> verifyCreation("Clic TaskEvent", "001"));
        run("Création drop", () -> verifyCreation("Drop TaskEvent", "001"));
        run("Redo Archi et séquence", ArcTaskEventDiagramFactoryCharacterization::redoAttachmentPreservesSequence);
        run("Undo Archi sans réutilisation d'ID", ArcTaskEventDiagramFactoryCharacterization::undoDoesNotReuseIssuedId);
        run("Création annulée détachée", ArcTaskEventDiagramFactoryCharacterization::cancelledCreationLeavesNoElement);
        run("Nom vide EClass custom (B1)", ArcTaskEventDiagramFactoryCharacterization::blankNameFromCustomEClass);

        if (failures != 0) {
            throw new AssertionError(failures + " cas en échec sur " + checks + " checks");
        }
        System.out.println("OK ArcTaskEventDiagramFactory : " + checks + " checks");
    }

    private static void verifyCreation(String name, String expectedSequence) {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        LocalDate before = LocalDate.now();
        Creation creation = create(model, name);
        LocalDate after = LocalDate.now();

        IArchimateElement element = creation.element;
        ArcTaskEventControl control = creation.control;
        checkNull(element.eContainer(), "getNewObject ne doit pas attacher l'élément à la place du command");
        checkEquals(ID_PREFIX + expectedSequence, value(element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Identité naturelle séquencée");
        String date = value(element, Task.PROPERTY_DATE);
        check(date != null && (date.equals(before.toString()) || date.equals(after.toString())),
                "Date du jour ISO attendue, reçue=" + date);
        checkEquals(element.getName(), value(element, Task.PROPERTY_LABEL),
                "Le label persisté suit le renommage final de la factory");
        checkEquals(element.getName(), control.getData().getLabel(),
                "Le data object suit aussi le renommage final");
        checkEquals(element.getName(), control.getProperty(Task.PROPERTY_LABEL),
                "Le Control relit le label final");
        checkEquals(1, element.getProfiles().size(), "Un seul profil sur l'élément");
        checkEquals(1, model.getProfiles().size(), "Un seul profil mutualisé dans le modèle");
        checkEquals("arc.ArcTaskEvent", element.getProfiles().get(0).getName(), "Profil TaskEvent");
        checkEquals("#A55BF0", creation.dmo.getFillColor(), "Couleur de fond historique");
        checkEquals("#441A6E", creation.dmo.getLineColor(), "Couleur de ligne historique");
        checkEquals(IDiagramModelObject.LINE_STYLE_SOLID, creation.dmo.getLineStyle(), "Style de ligne");
        checkEquals(3, creation.dmo.getLineWidth(), "Épaisseur de ligne");
        checkEquals(IArcPackage.ARC_TYPE__TASK_EVENT, creation.adapter.getMarker(), "Marker EMF préservé");
    }

    private static void redoAttachmentPreservesSequence() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        Creation first = create(model, "Première création");
        attachWithArchiRedo(model, first.dmo);
        checkSame(model, first.element.getArchimateModel(), "Le redo attache le premier élément");

        Creation second = create(model, "Seconde création");

        checkEquals(ID_PREFIX + "001", value(first.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Première séquence conservée");
        checkEquals(ID_PREFIX + "002", value(second.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "La séquence tient compte du premier élément attaché");
        checkEquals(1, first.element.getProfiles().size(), "Pas de double profil après redo");
        checkEquals(1, second.element.getProfiles().size(), "Pas de double profil à la seconde création");
        checkEquals(1, model.getProfiles().size(), "Le profil reste mutualisé");
    }

    private static void undoDoesNotReuseIssuedId() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();
        Creation first = create(model, "Création avant undo");
        attachWithArchiRedo(model, first.dmo);
        IArchimateDiagramModel diagram = (IArchimateDiagramModel) first.dmo.getDiagramModel();

        // Simule CreateDiagramArchimateObjectCommand.undo().
        diagram.getChildren().remove(first.dmo);
        first.dmo.removeArchimateConceptFromModel();
        checkNull(first.element.getArchimateModel(), "Undo détache à nouveau l'élément");

        Creation second = create(model, "Création après undo");
        checkEquals(ID_PREFIX + "002", value(second.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "L'ID émis avant undo n'est pas réutilisé");

        // Simule le redo des deux commands : les IDs restent distincts.
        diagram.getChildren().add(first.dmo);
        first.dmo.addArchimateConceptToModel(null);
        attachWithArchiRedo(model, second.dmo);
        checkEquals(ID_PREFIX + "001", value(first.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Redo conserve l'ID initial");
        checkEquals(ID_PREFIX + "002", value(second.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "Redo conserve le second ID");
        checkSame(model, first.element.getArchimateModel(), "Premier élément réattaché");
        checkSame(model, second.element.getArchimateModel(), "Second élément attaché");
    }

    private static void cancelledCreationLeavesNoElement() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();

        Creation creation = create(model, "Création annulée");

        checkNull(creation.element.eContainer(), "Un élément annulé reste détaché");
        check(ArchiModelIdentifiedAdapter.wrapIdentified(model).getAllElements().isEmpty(),
                "Un getNewObject annulé ne laisse aucun élément dans les folders");
        check(model.getDiagramModels().isEmpty(), "Aucun diagramme n'est créé par la factory");
        // M1 — réserve de revue assumée : le profil mutualisé est enregistré sur le modèle
        // dans getNewObject, hors du command Archi. Une annulation le laisse persisté
        // (comportement hérité de findOrBuild_ProfileForNewConcept, pas une régression 4E2).
        // Il est réutilisé par la création suivante ; le retirer casserait la mutualisation.
        checkEquals(1, model.getProfiles().size(),
                "M1 documenté : le profil mutualisé persiste après annulation (hérité, assumé)");

        Creation next = create(model, "Création après annulation");
        checkEquals(ID_PREFIX + "002", value(next.element, IIdentifiable.PROPERTY_NATURAL_ID),
                "L'ID émis pour l'annulation n'est pas réutilisé");
        checkNull(creation.element.eContainer(), "L'élément annulé reste hors du modèle");
        checkNull(next.element.eContainer(), "La création suivante reste également détachée avant redo");
    }

    /**
     * B1 — Dans le vrai flux palette, {@code super.getNewObject()} résout le nom via
     * {@code ArchiLabelProvider.getDefaultName(template)} qui retourne {@code ""} pour une
     * EClass custom (aucun provider enregistré par identité de EClass). Le Control refuse
     * alors la création (précondition nom non blank). La factory doit poser un fallback
     * déterministe avant {@code createArcon}.
     */
    private static void blankNameFromCustomEClass() {
        IArchimateModel model = ArchiModelUtils.INSTANCE.createNewModel();

        // Simule le vrai flux : l'élément arrive avec un nom vide.
        Creation creation = create(model, "");

        check(creation.element.getName() != null && !creation.element.getName().trim().isEmpty(),
                "Un nom de fallback non blank est posé avant createArcon, reçu=<"
                        + creation.element.getName() + ">");
        checkEquals(creation.element.getName(), value(creation.element, Task.PROPERTY_LABEL),
                "Le label persisté suit le nom final même parti d'un nom vide");
        checkEquals(creation.element.getName(), creation.control.getData().getLabel(),
                "Le data object suit aussi le nom final");
        checkEquals(1, creation.element.getProfiles().size(), "Un seul profil malgré le nom vide initial");

        // Edge : un nom d'1 caractère non blank serait refusé par la précondition du Control
        // (trim().length() <= 1) ; la garde du fallback est alignée sur cette précondition.
        Creation singleChar = create(model, "X");
        check(singleChar.element.getName() != null && singleChar.element.getName().trim().length() > 1,
                "Un nom d'1 caractère est aussi remplacé par le fallback, reçu=<"
                        + singleChar.element.getName() + ">");
    }

    private static Creation create(IArchimateModel model, String name) {
        ProbeFactory factory = new ProbeFactory(templateWithMarker(), model, name);
        Object result = factory.getNewObject();
        check(result instanceof IDiagramModelArchimateObject, "La factory retourne un DMO");
        IDiagramModelArchimateObject dmo = (IDiagramModelArchimateObject) result;
        IArchimateElement element = dmo.getArchimateElement();
        ArcArchiEntityAdapter adapter = findMarker(element);
        checkNotNull(adapter, "Le marker ArcArchiEntityAdapter est présent");
        check(adapter.getArcLightOn() instanceof ArcTaskEventControl,
                "Le marker porte le nouveau Control, pas l'ancien adaptateur : "
                        + adapter.getArcLightOn().getClass().getName());
        return new Creation(dmo, element, (ArcTaskEventControl) adapter.getArcLightOn(), adapter);
    }

    private static void attachWithArchiRedo(IArchimateModel model, IDiagramModelArchimateObject dmo) {
        IArchimateDiagramModel diagram = IArchimateFactory.eINSTANCE.createArchimateDiagramModel();
        diagram.setName("Diagramme de caractérisation");
        model.getFolder(FolderType.DIAGRAMS).getElements().add(diagram);
        diagram.getChildren().add(dmo);
        dmo.addArchimateConceptToModel(null);
    }

    private static ArcArchiEntityAdapter findMarker(IArchimateElement element) {
        for (Adapter adapter : element.eAdapters()) {
            if (adapter instanceof ArcArchiEntityAdapter marker) {
                return marker;
            }
        }
        return null;
    }

    private static EClass templateWithMarker() {
        EClass template = EcoreFactory.eINSTANCE.createEClass();
        template.setName("Template-TaskEvent");
        EAnnotation annotation = EcoreFactory.eINSTANCE.createEAnnotation();
        annotation.setSource(IArcPackage.ARC__ARCHI_OVER__NAMESPACE);
        annotation.getDetails().put(IArcPackage.ARC__ARCHI_OVER__MARKER_FIELD__TYPE,
                IArcPackage.ARC_TYPE__TASK_EVENT);
        template.getEAnnotations().add(annotation);
        return template;
    }

    private static String value(IArchimateElement element, String key) {
        return ArcArchiProperties.findPropertyByKey(element, key) == null ? null
                : ArcArchiProperties.findPropertyByKey(element, key).getValue();
    }

    private static final class ProbeFactory extends ArcArchiDiagramModelFactory {
        private final IArchimateModel model;
        private final String elementName;

        private ProbeFactory(EClass template, IArchimateModel model, String elementName) {
            super(template);
            this.model = model;
            this.elementName = elementName;
        }

        @Override
        void markEObject(EClass template, IArchimateElement element, IArcLightOn arcon) {
            element.eAdapters().add(new ArcArchiEntityAdapter(IArcPackage.ARC_TYPE__TASK_EVENT, arcon));
        }

        @Override
        String getDefaultNameMarker() {
            return null;
        }

        @Override
        IArchimateModel getActiveModel() {
            return model;
        }

        @Override
        String[] checkClipboardForData() {
            return null;
        }

        @Override
        Object createBaseObject() {
            IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
            element.setName(elementName);
            IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
            dmo.setArchimateElement(element);
            return dmo;
        }
    }

    private record Creation(IDiagramModelArchimateObject dmo, IArchimateElement element,
            ArcTaskEventControl control, ArcArchiEntityAdapter adapter) {
    }

    private static final String ID_PREFIX = "arc.ArcTaskEvent.TASK_EVENT_";

    private static void run(String name, Runnable test) {
        try {
            test.run();
            System.out.println("OK — " + name);
        } catch (Throwable failure) {
            failures++;
            System.out.println("FAIL — " + name + " : " + failure.getMessage());
            failure.printStackTrace(System.out);
        }
    }

    private static void checkNotNull(Object value, String message) {
        check(value != null, message + " (valeur null)");
    }

    private static void checkNull(Object value, String message) {
        check(value == null, message + " (valeur=" + value + ")");
    }

    private static void checkSame(Object expected, Object actual, String message) {
        check(expected == actual, message + " : instances différentes");
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        check(expected == null ? actual == null : expected.equals(actual),
                message + " : expected=<" + expected + "> but was=<" + actual + ">");
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
