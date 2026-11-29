package org.artec.doma.arcon.aspects.base.observable.base;

import java.util.List;
import java.util.Optional;

import org.artec.doma.arcon.ObservationEvent;
import org.artec.doma.arcon.aspects.base.observable.abs.IArcResourceSimplObservable;

/**
 * Interface pour les artefacts observables, avec support de télémétrie de base :
 * - Observations (événements)
 * - Intervalles (durées entre événements)
 * - Assertions (conditions à vérifier)
 * - Mesures (valeurs quantitatives)
 */
public interface IArcResourceHistObservable extends IArcResourceSimplObservable {

    // =============================================
    // Gestion de l'observation
    // =============================================



    /**
     * Méthode appelée par le registre pour notifier un événement.
     * @param event L'événement d'observation.
     */
    void notifyObservationEvent(ObservationEvent event);

    // =============================================
    // Télémétrie : Structures de données
    // =============================================

    /**
     * Récupère l'historique des observations pour cet artefact.
     */
    List<ObservationEvent> getObservationHistory();

    /**
     * Récupère la dernière observation, si elle existe.
     */
    Optional<ObservationEvent> getLastObservation();

    /**
     * Calcule l'intervalle entre deux observations (en ms).
     * @param event1 Première observation.
     * @param event2 Deuxième observation.
     * @return Intervalle en millisecondes.
     */
    default long getIntervalBetween(ObservationEvent event1, ObservationEvent event2) {
        return event2.getTimestamp().toEpochMilli() - event1.getTimestamp().toEpochMilli();
    }

    /**
     * Vérifie une assertion sur la dernière observation.
     * @param assertion Prédicat à vérifier.
     * @return true si l'assertion est validée.
     */
    default boolean assertLastObservation(ObservationAssertion assertion) {
        return getLastObservation()
               .map(assertion::test)
               .orElse(false);
    }

    /**
     * Récupère une mesure spécifique (ex: nombre d'événements, durée moyenne entre événements).
     * @param metricType Type de mesure demandée.
     * @return Valeur de la mesure.
     */
    double getMeasure(ObservationMetric metricType);

    // =============================================
    // Classes internes pour la télémétrie
    // =============================================

    /**
     * Interface fonctionnelle pour les assertions sur les événements.
     */
    @FunctionalInterface
    interface ObservationAssertion {
        boolean test(ObservationEvent event);
    }

    /**
     * Types de mesures supportées.
     */
    enum ObservationMetric {
        EVENT_COUNT,       // Nombre total d'événements
        AVG_INTERVAL_MS,   // Intervalle moyen entre événements (ms)
        LAST_EVENT_AGE_MS  // Âge du dernier événement (ms)
    }
}