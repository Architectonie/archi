package org.artec.doma.arcon.impl;

import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notifier;
import org.eclipse.emf.common.notify.impl.AdapterFactoryImpl;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.resource.ResourceSet;

public class MarkerAdapterFactory extends AdapterFactoryImpl {

    private EClass targetEClass;

    public MarkerAdapterFactory(EClass targetEClass) {
        this.targetEClass = targetEClass;
    }

    @Override
    public boolean isFactoryForType(Object type) {
        // Cette méthode est appelée pour vérifier si cette factory peut créer un adapter pour un type donné.
        // Ici, on retourne vrai uniquement si le type est MarkerAdapter.class.
        return type == MarkerAdapter.class;
    }

    @Override
    public Adapter createAdapter(Notifier target) {
        // Vérifie si l'objet cible est une instance de la EClass spécifiée
        if (targetEClass.isInstance(target)) {
            return new MarkerAdapter("DEFAULT_MARKER");
        }
        return null;
    }
    
    // Méthode utilitaire pour enregistrer la factory sur un ResourceSet
    public static void registerAdapterFactory(ResourceSet resourceSet, EClass targetEClass) {
        MarkerAdapterFactory factory = new MarkerAdapterFactory(targetEClass);
        resourceSet.eAdapters().add((Adapter) factory);
    }
}