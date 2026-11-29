package org.artec.com.resp.cor;
/**
 * Interface pour un maillon de la chaîne de responsabilité.
 * Chaque maillon peut traiter une donnée temporelle et décider de poursuivre la chaîne.
 */
public interface TimeSeriesHandler {
    /**
     * Traite une donnée temporelle.
     * @param timestamp Horodatage de la donnée (ms).
     * @param topic Topic ou clé de la série (ex: "capteur/temperature").
     * @param value Valeur de la donnée (sérialisée en String ou Object).
     * @return true si la chaîne doit continuer, false pour l’arrêter.
     */
    boolean handle(long timestamp, String topic, String value);

    /**
     * Définit le maillon suivant dans la chaîne.
     */
    void setNext(TimeSeriesHandler next);
}
