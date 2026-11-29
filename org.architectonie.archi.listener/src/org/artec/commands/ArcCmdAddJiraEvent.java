package org.artec.commands;

import org.eclipse.gef.commands.Command;

public class ArcCmdAddJiraEvent extends Command {

    // Constructeur par défaut
    public ArcCmdAddJiraEvent() {
        super("Ajouter un événement Jira");
    }

    // Méthode pour exécuter la commande
    @Override
    public void execute() {
        // Logique pour ajouter un événement Jira
        // Exemple : Appeler un service ou un gestionnaire d'événements
    }

    // Méthode pour annuler la commande
    @Override
    public void undo() {
        // Logique pour annuler l'ajout de l'événement Jira
    }

    // Méthode pour vérifier si la commande peut être exécutée
    @Override
    public boolean canExecute() {
        // Logique pour vérifier si l'ajout est possible
        return true; // ou false selon le contexte
    }
}