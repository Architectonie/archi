package org.artec.doma.arcon.impl.profile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.artec.doma.arcon.aaa.one.ArcTaskEvent;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/** Caractérisation headless des legacy TaskEvent lors de la décoration d'un DMO. */
public final class ArcProfileDecoratorUtilsCharacterization {

    private static int checks;

    private ArcProfileDecoratorUtilsCharacterization() {
    }

    public static void main(String[] args) {
        assertUnchangedAndColored("TaskEvent seul", new String[] { "arc.ArcTaskEvent" },
                "#A55BF0", "#441A6E");
        assertUnchangedAndColored("TaskEvent + Risk", new String[] { "arc.ArcTaskEvent", "arc.ArcRisk" },
                "#A55BF0", "#441A6E");
        assertUnchangedAndColored("TaskEvent + Task", new String[] { "arc.ArcTaskEvent", "arc.ArcTask" },
                "#A55BF0", "#441A6E");
        assertUnchangedAndColored("Task + TaskEvent", new String[] { "arc.ArcTask", "arc.ArcTaskEvent" },
                "#A55BF0", "#441A6E");
        assertUnchangedAndColored("TaskEvent + Journey", new String[] { "arc.ArcTaskEvent", "arc.ArcJourney" },
                "#ffb7b7", "#ad7c7c");
        assertUnchangedAndColored("Journey + TaskEvent", new String[] { "arc.ArcJourney", "arc.ArcTaskEvent" },
                "#ffb7b7", "#ad7c7c");
        assertUnchangedAndColored("TaskEvent + Feature — veto protecteur validé",
                new String[] { "arc.ArcTaskEvent", "arc.ArcFeature" }, "#A55BF0", "#441A6E");
        assertHistoricalInstanceUnchanged();
        System.out.println("OK ArcProfileDecoratorUtils : " + checks + " checks");
    }

    private static void assertUnchangedAndColored(String label, String[] profileNames,
            String expectedFill, String expectedLine) {
        IArchimateElement element = IArchimateFactory.eINSTANCE.createImplementationEvent();
        element.setName("Legacy name");
        element.setDocumentation("Legacy doc");
        element.setId("id-legacy-element");
        addProperty(element, "@task.Label", "Legacy label");
        for (String profileName : profileNames) {
            IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
            profile.setName(profileName);
            profile.setConceptType("ImplementationEvent");
            profile.setId("id-" + profileName);
            element.getProfiles().add(profile);
        }
        IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmo.setArchimateElement(element);

        String before = snapshot(element);
        ArcProfileDecoratorUtils.applyDecoration(dmo, element);
        String after = snapshot(element);

        check(before.equals(after), label + " — le concept legacy ne doit pas être modifié\nAVANT: " + before
                + "\nAPRÈS: " + after);
        check(expectedFill.equals(dmo.getFillColor()), label + " — couleur de remplissage préservée");
        check(expectedLine.equals(dmo.getLineColor()), label + " — couleur de contour préservée");
        check(dmo.getLineStyle() == IDiagramModelObject.LINE_STYLE_SOLID,
                label + " — style de ligne préservé");
        check(dmo.getLineWidth() == 3, label + " — épaisseur de ligne préservée");
    }

    private static void assertHistoricalInstanceUnchanged() {
        ArcTaskEvent element = new ArcTaskEvent();
        element.setName("Legacy heavy instance");
        element.setDocumentation("Legacy heavy doc");
        element.setId("id-legacy-heavy-instance");
        IDiagramModelArchimateObject dmo = IArchimateFactory.eINSTANCE.createDiagramModelArchimateObject();
        dmo.setArchimateElement(element);

        String before = snapshot(element);
        ArcProfileDecoratorUtils.applyDecoration(dmo, element);
        String after = snapshot(element);

        check(before.equals(after), "Instance historique — aucune mutation du concept");
        check("#A55BF0".equals(dmo.getFillColor()), "Instance historique — présentation TaskEvent");
        check("#441A6E".equals(dmo.getLineColor()), "Instance historique — contour TaskEvent");
    }

    private static void addProperty(IArchimateElement element, String key, String value) {
        IProperty property = IArchimateFactory.eINSTANCE.createProperty();
        property.setKey(key);
        property.setValue(value);
        element.getProperties().add(property);
    }

    private static String snapshot(IArchimateElement element) {
        List<String> properties = new ArrayList<>();
        for (IProperty property : element.getProperties()) {
            properties.add(property.getKey() + "=" + property.getValue());
        }
        Collections.sort(properties);
        List<String> profiles = new ArrayList<>();
        for (IProfile profile : element.getProfiles()) {
            profiles.add(profile.getName() + "@" + profile.getId());
        }
        Collections.sort(profiles);
        return "id=" + element.getId() + "|name=" + element.getName() + "|doc=" + element.getDocumentation()
                + "|properties=" + properties + "|profiles=" + profiles;
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
