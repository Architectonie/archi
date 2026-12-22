package org.artec.doma.arcon.aaa.one;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;

import org.artec.archi.model.io.ArchiModelXmlImporter;
import org.artec.doma.arcon.aspects.base.taskable.IArcTaskAble;
import org.artec.doma.base.ArchiModelIdentifiedAdapter;
import org.soe.tasking.ITask;
import org.soe.tasking.ITaskEvent;
import org.soe.tasking.Task;
import org.soe.tasking.TaskEvent;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperty;

/**
 * Caractérisation headless d'{@link ArcTaskEvent} pour les lots 0 à 3A du
 * refactoring TaskEvent. Cette classe est volontairement hors {@code src/} :
 * elle n'est pas packagée dans le plugin et se lance avec le classpath listener
 * de développement.
 *
 * <p>Le lot 0 figeait les défauts avec {@code CURRENT_BUG}. Le lot 2 inverse
 * explicitement ces assertions avec {@code checkLot2} : lecture des clés legacy,
 * conservation de la complétion brute et rendus depuis les propriétés. Le lot 3A
 * ajoute le contrat {@link ITaskEvent} et le cadrage sans changer l'initialisation
 * des propriétés ni la priorité actuelle des valeurs de complétion.
 */
public final class ArcTaskEventCharacterization {

    private static int checks;

    private ArcTaskEventCharacterization() {
    }

    public static void main(String[] args) throws Exception {
        constructionInitializesNineArobasedProperties();
        embeddedTaskDelegationIsPreserved();
        taskEventContractAndCadrageAreExposed();
        customTaskContractIsPreservedByAdapter();
        snapshotSemanticsAndNullDetachAreExplicit();
        embeddedTaskStillWinsOverPropertySetters();
        completionRawValuesAndLegacyFallbackAreRead();
        legacyNonArobasedKeysAreRead();
        fourKeySignatureRendersFromProperties();
        primaryProfileDeclaresTemporalIcon();
        realLegacyModelReopens();
        System.out.println("OK ArcTaskEvent lot 3A : " + checks
                + " checks (contrat ITaskEvent, cadrage et préservation des lots 0 à 2)");
    }

    private static void constructionInitializesNineArobasedProperties() {
        ArcTaskEvent event = new ArcTaskEvent();
        Set<String> keys = new HashSet<>();
        for (IProperty property : event.getProperties()) {
            keys.add(property.getKey());
        }

        checkEquals(Set.of("@task.Completion", "@task.Date", "@task.WorkPoints",
                "@task.ImpactPoints", "@task.Interval", "@task.Project", "@task.Service",
                "@task.Label", "@task.Details"), keys, "Clés initialisées");
        checkEquals(9, event.getProperties().size(), "Nombre de propriétés initialisées");
        checkEquals("false", exactValue(event, "@task.Completion"), "Completion initiale");
        checkEquals("", exactValue(event, "@task.Date"), "Date initiale");
        checkEquals("", exactValue(event, "@task.Project"), "Projet initial");
        checkEquals("", exactValue(event, "@task.Service"), "Service initial");
        check(!event.isCompleted(), "Une nouvelle instance n'est pas complétée");
        checkEquals("false", event.getCompletion(), "Completion brute initiale conservée");
    }

    private static void embeddedTaskDelegationIsPreserved() {
        ArcTaskEvent event = new ArcTaskEvent();
        ITask task = Task.builder()
                .completed(true)
                .date("2026-12-20")
                .workPoints(7)
                .impactPoints(3)
                .intervalleDate("2026-12-20", "2026-12-21")
                .projet("[P_10956 - Docker]")
                .service("backend")
                .label("Update Docker configuration")
                .details("Détails")
                .build();

        event.setTask(task);

        check(event.getTask() == task, "Task embarquée conservée");
        checkEquals(task.getDate(), event.getDate(), "Délégation date");
        checkEquals(task.getInterval(), event.getInterval(), "Délégation intervalle");
        checkEquals(task.getProject(), event.getProject(), "Délégation projet");
        checkEquals(task.getService(), event.getService(), "Délégation service");
        checkEquals(task.getLabel(), event.getLabel(), "Délégation label");
        checkEquals(task.getCompletion(), event.getCompletion(), "Délégation completion");
        check(event.isCompleted(), "Délégation isCompleted");
        check(event.toStringMD().contains("Update Docker configuration"), "Rendu MD délégué");
        check(event.toStringYAML().contains("Update Docker configuration"), "Rendu YAML délégué");
        checkEquals("true", exactValue(event, "@task.Completion"), "Synchronisation completion");
        checkEquals("2026-12-20", exactValue(event, "@task.Date"), "Synchronisation date");
        checkEquals("[P_10956 - Docker]", exactValue(event, "@task.Project"), "Synchronisation projet");
    }

    private static void taskEventContractAndCadrageAreExposed() {
        ArcTaskEvent fromProperties = new ArcTaskEvent();
        checkLot3A(fromProperties instanceof ITaskEvent, "ArcTaskEvent expose le contrat ITaskEvent");
        checkLot3A(fromProperties instanceof ITask, "ArcTaskEvent reste une ITask");
        checkLot3A(!fromProperties.hasCadrage(), "Un intervalle vide ne matérielise pas de cadrage");
        checkLot3A(fromProperties.getTaskEvent() instanceof TaskEvent,
                "Les propriétés sont exposées via un instantané TaskEvent");

        setExactProperty(fromProperties, "@task.Interval", "2026-12-20_2026-12-21");
        checkLot3A(fromProperties.hasCadrage(), "Le cadrage canonique est lu depuis les propriétés");
        checkLot3A(fromProperties.getTaskEvent().hasCadrage(),
                "L'instantané TaskEvent porte le même cadrage canonique");

        ArcTaskEvent legacyInterval = new ArcTaskEvent();
        setExactProperty(legacyInterval, "task.Interval", "2026-06-08_2026-06-09");
        checkLot3A(legacyInterval.hasCadrage(), "Le cadrage legacy non arobé reste lisible");

        TaskEvent embedded = TaskEvent.builder()
                .date("2026-12-20")
                .intervalleDate("2026-12-20", "2026-12-21")
                .label("Événement embarqué")
                .build();
        ArcTaskEvent embeddedArc = new ArcTaskEvent();
        embeddedArc.setTaskEvent(embedded);
        checkLot3A(embeddedArc.getTask() == embedded, "L'API historique getTask reste compatible");
        checkLot3A(embeddedArc.getTaskEvent() == embedded, "Le TaskEvent embarqué est délégué sans copie");
        checkLot3A(embeddedArc.hasCadrage(), "Le cadrage du TaskEvent embarqué est délégué");

        ArcTaskEvent punctualArc = new ArcTaskEvent();
        punctualArc.setTaskEvent(TaskEvent.builder()
                .date("2026-12-20")
                .label("Événement ponctuel")
                .build());
        checkLot3A(!punctualArc.hasCadrage(), "Un TaskEvent embarqué sans intervalle reste ponctuel");

        ITask ordinaryTask = Task.builder()
                .completed(true)
                .date("2026-12-20")
                .workPoints(7)
                .impactPoints(3)
                .intervalleDate("2026-12-20", "2026-12-21")
                .projet("Projet ordinaire")
                .service("Service ordinaire")
                .label("Task ordinaire")
                .details("Détails ordinaires")
                .build();
        ArcTaskEvent compatibleArc = new ArcTaskEvent();
        compatibleArc.setTask(ordinaryTask);
        checkLot3A(compatibleArc.getTask() == ordinaryTask,
                "setTask(ITask) conserve l'objet historique et son identité");
        checkLot3A(compatibleArc.getTaskEvent() != ordinaryTask,
                "Une Task ordinaire est adaptée par une vue ITaskEvent distincte");
        checkLot3A(compatibleArc.getTaskEvent() == compatibleArc.getTaskEvent(),
                "L'adaptateur d'une task embarquée est stable entre les lectures");
        checkEquals(ordinaryTask.getDate(), compatibleArc.getTaskEvent().getDate(),
                "L'adaptation d'une Task ordinaire conserve la date");
        checkEquals(ordinaryTask.getInterval(), compatibleArc.getInterval(),
                "Les getters historiques utilisent la délégation TaskEvent");
        checkEquals(ordinaryTask.getCompletion(), compatibleArc.getCompletion(),
                "L'adaptation conserve la complétion brute");
        checkEquals(ordinaryTask.getWorkPoints(), compatibleArc.getWorkPoints(),
                "L'adaptation conserve les points de travail");
        checkEquals(ordinaryTask.getImpactPoints(), compatibleArc.getImpactPoints(),
                "L'adaptation conserve les points d'impact");
        checkEquals(ordinaryTask.getProject(), compatibleArc.getProject(),
                "L'adaptation conserve le projet");
        checkEquals(ordinaryTask.getService(), compatibleArc.getService(),
                "L'adaptation conserve le service");
        checkEquals(ordinaryTask.getDetails(), compatibleArc.getDetails(),
                "L'adaptation conserve les détails");
        checkEquals(ordinaryTask.toStringMD(), compatibleArc.toStringMD(),
                "Le rendu MD d'une Task ordinaire reste identique");
        checkEquals(ordinaryTask.toStringYAML(), compatibleArc.toStringYAML(),
                "Le rendu YAML d'une Task ordinaire reste identique");
        checkLot3A(compatibleArc.hasCadrage(), "Le cadrage d'une Task ordinaire adaptée est conservé");
    }

    private static void customTaskContractIsPreservedByAdapter() {
        ITask custom = new ITask() {
            @Override public String getLabel() { return "Custom"; }
            @Override public String getDate() { return "2026-12-20"; }
            @Override public String getCompletion() { return "80%"; }
            @Override public String getWorkPoints() { return "7"; }
            @Override public String getImpactPoints() { return "3"; }
            @Override public String getInterval() { return "2026-12-20_2026-12-21"; }
            @Override public String getProject() { return "Projet custom"; }
            @Override public String getService() { return "Service custom"; }
            @Override public String getDetails() { return "Détails custom"; }
            @Override public boolean isCompleted() { return true; }
            @Override public String toStringMD() { return "CUSTOM_MD"; }
            @Override public String toStringYAML() { return "CUSTOM_YAML"; }
        };
        ArcTaskEvent event = new ArcTaskEvent();
        event.setTask(custom);

        checkLot3A(event.isCompleted(), "L'adaptateur préserve isCompleted polymorphe");
        checkEquals("CUSTOM_MD", event.toStringMD(), "Le rendu MD custom est délégué");
        checkEquals("CUSTOM_YAML", event.toStringYAML(), "Le rendu YAML custom est délégué");
        checkLot3A(event.getTaskEvent().isCompleted(),
                "La vue ITaskEvent préserve aussi isCompleted polymorphe");
        checkEquals("CUSTOM_MD", event.getTaskEvent().toStringMD(),
                "La vue ITaskEvent préserve le rendu custom");
        checkLot3A(event.hasCadrage(), "Le cadrage de la task custom reste dérivé de son intervalle");
    }

    private static void snapshotSemanticsAndNullDetachAreExplicit() {
        ArcTaskEvent event = new ArcTaskEvent();
        ITaskEvent first = event.getTaskEvent();
        ITaskEvent second = event.getTaskEvent();
        checkLot3A(first != second, "Chaque lecture sans task embarquée crée un instantané detached");
        ((TaskEvent) first).setLabel("Modification detached");
        checkEquals("", event.getTaskLabel(), "Une mutation d'instantané n'est pas propagée aux propriétés");

        event.setTaskEvent(null);
        check(event.getTask() == null, "setTaskEvent(null) détache l'objet historique");
        checkLot3A(event.getTaskEvent() != null, "Sans task embarquée, une vue par propriétés reste disponible");
        checkLot3A(!event.hasCadrage(), "Après détachement null, le cadrage vide est conservé");
    }

    private static void embeddedTaskStillWinsOverPropertySetters() {
        ArcTaskEvent event = new ArcTaskEvent();
        event.setTask(Task.builder().date("2026-12-20").label("A").build());
        event.setTaskLabel("B");

        checkEquals("B", exactValue(event, "@task.Label"), "Le setter historique modifie la propriété");
        checkEquals("A", event.getLabel(), "La task embarquée reste la source des getters ITask");
        checkEquals("A", event.getTaskEvent().getLabel(), "La vue ITaskEvent suit la task embarquée");
    }

    private static void completionRawValuesAndLegacyFallbackAreRead() {
        ArcTaskEvent hundred = new ArcTaskEvent();
        setExactProperty(hundred, "@task.Completion", "100%");
        checkLot2(hundred.isCompleted(), "100% est reconnu comme complété");
        checkEquals("100%", hundred.getCompletion(), "100% brut est conservé");

        ArcTaskEvent partial = new ArcTaskEvent();
        setExactProperty(partial, "@task.Completion", "80%");
        checkLot2(!partial.isCompleted(), "80% n'est pas une complétion complète");
        checkEquals("80%", partial.getCompletion(), "La valeur partielle 80% est conservée");

        ArcTaskEvent bool = new ArcTaskEvent();
        setExactProperty(bool, "@task.Completion", "true");
        check(bool.isCompleted(), "La valeur true est reconnue");
        checkEquals("true", bool.getCompletion(), "La valeur true est restituée");

        ArcTaskEvent legacy = new ArcTaskEvent();
        setExactProperty(legacy, "task.Completed", "true");
        checkLot2(legacy.isTaskCompleted(), "Le false initialisé ne masque pas task.Completed=true");
        checkEquals("true", legacy.getCompletion(), "La complétion legacy true est restituée");

        ArcTaskEvent canonicalWins = new ArcTaskEvent();
        setExactProperty(canonicalWins, "@task.Completion", "80%");
        setExactProperty(canonicalWins, "task.Completed", "true");
        checkEquals("80%", canonicalWins.getCompletion(), "Une valeur canonique partielle reste prioritaire");
        check(!canonicalWins.isTaskCompleted(), "La priorité canonique partielle est respectée");

        ArcTaskEvent nonArobasedCanonical = new ArcTaskEvent();
        setExactProperty(nonArobasedCanonical, "task.Completion", "80%");
        checkEquals("80%", nonArobasedCanonical.getCompletion(), "task.Completion non arobé est restitué");
        check(!nonArobasedCanonical.isTaskCompleted(), "task.Completion=80% reste partiel");

        ArcTaskEvent aliased = new ArcTaskEvent();
        setExactProperty(aliased, Task.PROPERTY_COMPLETION_LEGACY, "x");
        checkLot2(aliased.isTaskCompleted(), "L'alias @task.Completed=x est reconnu");
        checkEquals("x", aliased.getCompletion(), "La valeur brute de l'alias est conservée");
    }

    private static void legacyNonArobasedKeysAreRead() {
        ArcTaskEvent event = new ArcTaskEvent();
        setExactProperty(event, "task.Completed", "true");
        setExactProperty(event, "task.Date", "2026-06-08");
        setExactProperty(event, "task.Project", "[P_10956 - Docker]");
        setExactProperty(event, "task.Service", "backend");
        setExactProperty(event, "task.Label", "Legacy");

        checkEquals("2026-06-08", event.getTaskDate(), "task.Date non arobé est lu");
        checkEquals("[P_10956 - Docker]", event.getTaskProject(), "task.Project non arobé est lu");
        checkEquals("backend", event.getTaskService(), "task.Service non arobé est lu");
        checkEquals("Legacy", event.getTaskLabel(), "task.Label non arobé est lu");
        checkLot2(event.isTaskCompleted(), "task.Completed non arobé est lu");
        checkEquals("true", event.getCompletion(), "Completion legacy brute restituée");
        checkLot2(event.toStringMD().contains("Legacy"), "Le MD utilise les propriétés legacy");
        checkLot2(event.toStringMD().contains("2026-06-08"), "Le MD utilise la date legacy");
        checkLot2(event.toStringMD().contains("[P_10956 - Docker]"), "Le MD utilise le projet legacy");
        checkLot2(event.toStringYAML().contains("Legacy"), "Le YAML utilise les propriétés legacy");

        ArcTaskEvent canonicalLabel = new ArcTaskEvent();
        setExactProperty(canonicalLabel, "@task.Label", "Canonical");
        setExactProperty(canonicalLabel, "task.Label", "Legacy");
        checkEquals("Canonical", canonicalLabel.getTaskLabel(), "Un label canonique non vide reste prioritaire");
    }

    private static void fourKeySignatureRendersFromProperties() {
        ArcTaskEvent event = new ArcTaskEvent();
        event.getProperties().clear();
        setExactProperty(event, "@task.Project", "");
        setExactProperty(event, "@task.Service", "");
        setExactProperty(event, "@task.Label", "Test");
        setExactProperty(event, "@task.Details", "");
        event.setName("");

        checkEquals(4, event.getProperties().size(), "Noyau legacy à quatre clés");
        checkEquals("Test", event.getTaskLabel(), "Label du noyau legacy lisible");
        checkEquals("", event.getTaskProject(), "Projet optionnel du noyau legacy");
        checkEquals("", event.getTaskService(), "Service optionnel du noyau legacy");
        checkEquals("Task Event: Test", event.getName(), "Nom déduit du label");
        checkLot2(event.toStringMD().startsWith("[ ]"), "Le MD dérive la complétion absente");
        checkLot2(event.toStringMD().contains("Test"), "Le MD contient le label des propriétés");
        checkLot2(event.toStringYAML().contains("label: Test"), "Le YAML contient le label des propriétés");
        check(IArcTaskAble.isReallyTasked(event), "Type concret Taskable par construction");
        check(IArcTaskAble.isAbleViaSubArcType(event) == ArcTaskEvent.class,
                "Handler concret ArcTaskEvent détecté");
    }

    private static void primaryProfileDeclaresTemporalIcon() {
        IProfile profile = new ArcTaskEvent().createArcOnPrimaryProfile();
        checkEquals("arc.ArcTaskEvent", profile.getName(), "Nom du profil palette legacy");
        checkEquals("ImplementationEvent", profile.getConceptType(), "Concept du profil palette legacy");
        checkEquals("images/clipboard_organization_list_planning_task_event_icon_265393.16.png",
                profile.getImagePath(), "Icône 16 px déclarée par l'ancien profil encore utilisé en 4D2");
    }

    private static void realLegacyModelReopens() throws Exception {
        String resource = "legacy/task/VBO_064_ArchiCoop.gen_0.task-legacy.archimate";
        IArchimateModel model;
        try (InputStream input = Thread.currentThread().getContextClassLoader()
                .getResourceAsStream(resource)) {
            check(input != null, "Ressource legacy réelle introuvable : " + resource);
            model = ArchiModelXmlImporter.INSTANCE.loadFromModelXml(input, resource);
        }

        IArchimateElement element = ArchiModelIdentifiedAdapter.wrapIdentified(model)
                .getAllElements().stream()
                .filter(candidate -> "id-738f2ac1c5d04191ac8e4bcc69269a8d".equals(candidate.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Élément TaskEvent legacy introuvable"));

        checkEquals("Task event de Test", element.getName(), "Nom du modèle legacy préservé");
        checkEquals(4, element.getProperties().size(), "Quatre propriétés du modèle legacy préservées");
        check(findExact(element, "@task.Project") != null, "Clé Project legacy préservée");
        check(findExact(element, "@task.Service") != null, "Clé Service legacy préservée");
        check(findExact(element, "@task.Details") != null, "Clé Details legacy préservée");
        checkEquals("Test", exactValue(element, "@task.Label"), "Label du modèle legacy préservé");
        check(element.getProfiles().stream().anyMatch(profile ->
                "arc.ArcTaskEvent".equals(profile.getName())
                        && "id-849923b0023f43668581de55946cf311".equals(profile.getId())),
                "Profil arc.ArcTaskEvent et id legacy préservés");
    }

    private static void setExactProperty(IArchimateElement element, String key, String value) {
        IProperty property = findExact(element, key);
        if (property == null) {
            property = IArchimateFactory.eINSTANCE.createProperty();
            property.setKey(key);
            element.getProperties().add(property);
        }
        property.setValue(value);
    }

    private static String exactValue(IArchimateElement element, String key) {
        IProperty property = findExact(element, key);
        return property == null ? null : property.getValue();
    }

    private static IProperty findExact(IArchimateElement element, String key) {
        for (IProperty property : element.getProperties()) {
            if (key.equals(property.getKey())) {
                return property;
            }
        }
        return null;
    }

    private static void checkLot2(boolean condition, String message) {
        check(condition, "LOT2 — " + message);
    }

    private static void checkLot3A(boolean condition, String message) {
        check(condition, "LOT3A — " + message);
    }

    private static void checkEquals(Object expected, Object actual, String message) {
        checks++;
        if (expected == null ? actual != null : !expected.equals(actual)) {
            throw new AssertionError(message + " : expected=<" + expected + "> but was=<" + actual + ">");
        }
    }

    private static void check(boolean condition, String message) {
        checks++;
        if (!condition) {
            throw new AssertionError(message);
        }
    }
}
