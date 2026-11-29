package org.artec.archanet.archi.constraints;


import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import com.archimatetool.model.IArchimateModelObject;
import com.archimatetool.model.IFolder;

/**
 * Type de contrainte de relation pour la projection (ex : "est inclus
 * directement").
 */
public enum RelationConstraintType implements IArchiRelationConstraint<IArchimateModelObject,IArchimateModelObject> {
	DIRECTLY_INCLUDED {
		@Override
		public boolean isSatisfiedBy(IArchimateModelObject source, IArchimateModelObject target) {
			return isDirectlyIncluded(source, target);
		}
	},
	TRANSITIVELY_INCLUDED {
		@Override
		public boolean isSatisfiedBy(IArchimateModelObject source, IArchimateModelObject target) {
			return isTransitivelyIncluded(source, target);
		}
	},
	NON_VISIBLE {
		@Override
		public boolean isSatisfiedBy(IArchimateModelObject source, IArchimateModelObject target) {
			return isNonVisible(source, target);
		}
	};

	public abstract boolean isSatisfiedBy(IArchimateModelObject source, IArchimateModelObject target);

	private static boolean isDirectlyIncluded(IArchimateModelObject source, IArchimateModelObject target) {
		if (source instanceof IFolder) {
			IFolder folder = (IFolder) source;
			return folder.getElements().contains(target);
		}
		return false;
	}

	private static boolean isTransitivelyIncluded(IArchimateModelObject source, IArchimateModelObject target) {
		if (source instanceof IFolder) {
			IFolder folder = (IFolder) source;
			return folder.getElements().contains(target);
		}
		return false;
	}

	private static boolean isNonVisible(IArchimateModelObject source, IArchimateModelObject target) {
		// Logique personnalisée pour la visibilité
		return false;
	}

	private static Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> cached_SetOfAll_relationConstraintTypes = null;

	public static Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> getSetOfAllRelationConstraint() {
		if (cached_SetOfAll_relationConstraintTypes == null) {
			cached_SetOfAll_relationConstraintTypes = buildSetOfRelationConstraintOf(EnumSet.allOf(RelationConstraintType.class));
		}
		return cached_SetOfAll_relationConstraintTypes;
	}

	public static Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> buildSetOfRelationConstraintOf(Set<RelationConstraintType> relationConstraintTypes) {
		Set<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>> ret = new HashSet<IRelationConstraint<IArchimateModelObject, IArchimateModelObject>>();
		for (RelationConstraintType c : relationConstraintTypes) {
			ret.add(c);
		}
		return ret;
	}
}