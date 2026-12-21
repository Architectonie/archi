package org.architectonie.archi.views;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;

import org.eclipse.gef.EditPart;
import org.eclipse.jface.viewers.StructuredSelection;

import com.archimatetool.model.IApplicationComponent;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IAssociationRelationship;
import com.archimatetool.model.IDiagramModelArchimateConnection;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IFolder;
import com.archimatetool.model.IProperty;

/**
 * Caractérisation headless d'{@link ArcPropertiesView}, volontairement hors {@code src/}.
 * Elle vérifie les notifications EMF et le mapping des sélections sans créer de Display SWT.
 */
public final class ArcPropertiesViewCharacterization {

    private static int checks;

    private ArcPropertiesViewCharacterization() {
    }

    public static void main(String[] args) {
        modelNotificationsTriggerRefresh();
        descendantNotificationsAreIgnored();
        switchingTargetDetachesPreviousProperties();
        explicitSelectionRequiresEnabledSourceAndEntity();
        toggleVisualStateIsExplicit();
        selectionMappingSupportsDiagramObjectsConnectionsAndEmptySelection();
        System.out.println("OK ArcPropertiesView : " + checks
                + " checks (notifications EMF, connexions et sélections explicites)");
    }

    private static void modelNotificationsTriggerRefresh() {
        IApplicationComponent element = IArchimateFactory.eINSTANCE.createApplicationComponent();
        IProperty property = IArchimateFactory.eINSTANCE.createProperty("key", "value");
        element.getProperties().add(property);

        AtomicInteger refreshes = new AtomicInteger();
        ArcPropertiesView.ModelAdapter adapter =
                new ArcPropertiesView.ModelAdapter(refreshes::incrementAndGet);
        adapter.attachTo(element);

        property.setValue("value-2");
        checkEquals(1, refreshes.get(), "Modification de la valeur d'une propriété");

        property.setKey("key-2");
        checkEquals(2, refreshes.get(), "Modification de la clé d'une propriété");

        element.setName("Renamed");
        checkEquals(3, refreshes.get(), "Modification du nom de l'entité");

        IProperty added = IArchimateFactory.eINSTANCE.createProperty("added", "");
        element.getProperties().add(added);
        checkEquals(4, refreshes.get(), "Ajout d'une propriété");

        added.setValue("new-value");
        checkEquals(5, refreshes.get(), "La nouvelle propriété est écoutée après son ajout");

        element.getProperties().remove(added);
        checkEquals(6, refreshes.get(), "Suppression d'une propriété");

        added.setValue("ignored");
        checkEquals(6, refreshes.get(), "Une propriété retirée n'est plus écoutée");

        element.setDocumentation("Documentation sans effet sur la table");
        checkEquals(6, refreshes.get(), "Un événement hors propriétés/nom est ignoré");

        adapter.detach();
        property.setValue("value-3");
        checkEquals(6, refreshes.get(), "Le désenregistrement arrête les notifications");
    }

    private static void descendantNotificationsAreIgnored() {
        IFolder folder = IArchimateFactory.eINSTANCE.createFolder();
        IApplicationComponent child = IArchimateFactory.eINSTANCE.createApplicationComponent();
        IProperty childProperty = IArchimateFactory.eINSTANCE.createProperty("child", "value");
        child.getProperties().add(childProperty);
        folder.getElements().add(child);

        AtomicInteger refreshes = new AtomicInteger();
        ArcPropertiesView.ModelAdapter adapter =
                new ArcPropertiesView.ModelAdapter(refreshes::incrementAndGet);
        adapter.attachTo(folder);

        child.setName("Child renamed");
        checkEquals(0, refreshes.get(), "Le nom d'un descendant ne recharge pas le dossier");

        childProperty.setValue("changed");
        checkEquals(0, refreshes.get(), "La propriété d'un descendant ne recharge pas le dossier");

        folder.setName("Folder renamed");
        checkEquals(1, refreshes.get(), "Le nom du dossier sélectionné reste écouté");

        IProperty folderProperty = IArchimateFactory.eINSTANCE.createProperty("folder", "");
        folder.getProperties().add(folderProperty);
        checkEquals(2, refreshes.get(), "Une propriété directe du dossier est ajoutée à l'écoute");

        folderProperty.setValue("folder-value");
        checkEquals(3, refreshes.get(), "Une propriété directe du dossier reste écoutée");
        adapter.detach();
    }

    private static void switchingTargetDetachesPreviousProperties() {
        IApplicationComponent first = IArchimateFactory.eINSTANCE.createApplicationComponent();
        IProperty firstProperty = IArchimateFactory.eINSTANCE.createProperty("first", "value");
        first.getProperties().add(firstProperty);
        IApplicationComponent second = IArchimateFactory.eINSTANCE.createApplicationComponent();
        IProperty secondProperty = IArchimateFactory.eINSTANCE.createProperty("second", "value");
        second.getProperties().add(secondProperty);

        AtomicInteger refreshes = new AtomicInteger();
        ArcPropertiesView.ModelAdapter adapter =
                new ArcPropertiesView.ModelAdapter(refreshes::incrementAndGet);
        adapter.attachTo(first);
        adapter.attachTo(second);

        firstProperty.setValue("ignored");
        checkEquals(0, refreshes.get(), "L'ancienne propriété n'est plus écoutée après A -> B");

        first.setName("Ignored");
        checkEquals(0, refreshes.get(), "L'ancien nom n'est plus écouté après A -> B");

        secondProperty.setValue("observed");
        checkEquals(1, refreshes.get(), "La propriété de la nouvelle cible est écoutée");

        second.setName("Observed");
        checkEquals(2, refreshes.get(), "Le nom de la nouvelle cible est écouté");
        adapter.detach();
    }

    private static void explicitSelectionRequiresEnabledSourceAndEntity() {
        IApplicationComponent element = IArchimateFactory.eINSTANCE.createApplicationComponent();
        StructuredSelection selection = new StructuredSelection(element);

        checkSame(element, ArcPropertiesView.explicitModelSelection(
                ArcPropertiesView.SelectionSource.MODELS, true, selection),
                "Source Models activée avec entité explicite");
        checkSame(null, ArcPropertiesView.explicitModelSelection(
                ArcPropertiesView.SelectionSource.MODELS, false, selection),
                "Source Models désactivée");
        checkSame(null, ArcPropertiesView.explicitModelSelection(null, true, selection),
                "Source inconnue, comme Properties Standard");
        checkSame(null, ArcPropertiesView.explicitModelSelection(
                ArcPropertiesView.SelectionSource.SEARCH, true, StructuredSelection.EMPTY),
                "Sélection vide ignorée");
        checkSame(null, ArcPropertiesView.explicitModelSelection(
                ArcPropertiesView.SelectionSource.DIAGRAMS, true, new StructuredSelection(new Object())),
                "Sélection sans entité ignorée");
    }

    private static void toggleVisualStateIsExplicit() {
        for (ArcPropertiesView.SelectionSource source : ArcPropertiesView.SelectionSource.values()) {
            String activeLabel = ArcPropertiesView.selectionToggleLabel(source, true);
            String inactiveLabel = ArcPropertiesView.selectionToggleLabel(source, false);
            checkTrue(activeLabel.startsWith("✓ ↔ "), "Label actif de " + source.name());
            checkTrue(inactiveLabel.startsWith("✗ ↔ "), "Label inactif de " + source.name());
            checkTrue(!activeLabel.equals(inactiveLabel), "États visuellement distincts de " + source.name());
            checkTrue(ArcPropertiesView.selectionToggleTooltip(source, true)
                    .contains("Synchronisation ACTIVE"), "Infobulle active de " + source.name());
            checkTrue(ArcPropertiesView.selectionToggleTooltip(source, false)
                    .contains("Synchronisation INACTIVE"), "Infobulle inactive de " + source.name());
        }
    }

    private static void selectionMappingSupportsDiagramObjectsConnectionsAndEmptySelection() {
        IApplicationComponent element = IArchimateFactory.eINSTANCE.createApplicationComponent();
        checkSame(element, ArcPropertiesView.firstModelObject(new StructuredSelection(element)),
                "Sélection directe d'un objet du modèle");

        IDiagramModelArchimateObject diagramObject =
                IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        diagramObject.setArchimateElement(element);
        checkSame(element, ArcPropertiesView.firstModelObject(new StructuredSelection(diagramObject)),
                "Sélection d'un objet de diagramme");

        IAssociationRelationship relationship = IArchimateFactory.eINSTANCE.createAssociationRelationship();
        IDiagramModelArchimateConnection connection =
                IArchimateFactory.eINSTANCE.createDiagramModelArchimateConnection();
        connection.setArchimateRelationship(relationship);
        checkSame(relationship, ArcPropertiesView.firstModelObject(new StructuredSelection(connection)),
                "Sélection d'une connexion de diagramme");

        EditPart connectionEditPart = (EditPart) Proxy.newProxyInstance(
                EditPart.class.getClassLoader(), new Class<?>[] { EditPart.class },
                (proxy, method, args) -> switch (method.getName()) {
                    case "getModel" -> connection;
                    case "toString" -> "ConnectionEditPart";
                    case "hashCode" -> System.identityHashCode(proxy);
                    case "equals" -> proxy == args[0];
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        checkSame(relationship, ArcPropertiesView.firstModelObject(new StructuredSelection(connectionEditPart)),
                "Sélection d'une connexion via son EditPart GEF");

        checkSame(null, ArcPropertiesView.firstModelObject(StructuredSelection.EMPTY),
                "Sélection vide");
        checkSame(null, ArcPropertiesView.firstModelObject(new StructuredSelection(new Object())),
                "Sélection sans objet de modèle");
        checkSame(null, ArcPropertiesView.asModelObject(null), "Candidat null");
    }

    private static void checkTrue(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    private static void checkEquals(int expected, int actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " : expected=<" + expected + "> but was=<" + actual + ">");
        }
    }

    private static void checkSame(Object expected, Object actual, String message) {
        checks++;
        if (expected != actual) {
            throw new AssertionError(message + " : expected same instance");
        }
    }
}
