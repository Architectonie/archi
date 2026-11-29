package org.artec.archanet.archi.constraints;

import com.archimatetool.model.IArchimateModelObject;

/**
 * Contrainte de limite de transitivité (ex : profondeur maximale de parcours).
 */
public class TransitivityLimitConstraint implements PrimoConstraint<IArchimateModelObject>, ITransitivityLimit {
    private final int limit;

    public TransitivityLimitConstraint(int limit) {
        this.limit = limit;
    }

    @Override
	public int getLimit() {
        return limit;
    }

    @Override
    public boolean isSatisfiedBy(IArchimateModelObject element) {
        // Cette contrainte est appliquée lors du parcours, pas sur un élément individuel.
        // Elle est donc toujours "satisfaisante" pour un élément seul.
        return true;
    }
}