package org.artec.doma.export;

public class GroupingFilterFactory {
	public static GroupingDiagramFilter createFilter(String filterType) {
		switch (filterType) {
		case "inside_yet_outside_with_default":
			return new InsideYetOutsideFilter();
		case "inside_yet_outside_without_default":
			return new InsideYetOutsideFilter();
		case "inside_with_default":
			return new InsideWithDefaultProfileFilter();
		case "inside_without_default":
			return new InsideWithoutDefaultProfileFilter();
		case "outside_with_default":
			return new OutsideWithDefaultProfileFilter();
		case "outside_without_default":
			return new OutsideWithoutDefaultProfileFilter();
		default:
			throw new IllegalArgumentException("Type de filtre inconnu : " + filterType);
		}
	}
}