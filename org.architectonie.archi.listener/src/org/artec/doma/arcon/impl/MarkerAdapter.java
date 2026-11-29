package org.artec.doma.arcon.impl;

import org.eclipse.emf.common.notify.impl.AdapterImpl;

public class MarkerAdapter extends AdapterImpl {

	public class MarkerAdapterData {
		private String marker;

		public MarkerAdapterData(String defaultMarker) {
			this.marker = defaultMarker;
		}

		public String getMarker() {
			return marker;
		}

		public void setMarker(String marker) {
			this.marker = marker;
		}
	}

	private MarkerAdapterData data;

	public MarkerAdapter(String defaultMarker) {
		this.data = new MarkerAdapterData(defaultMarker);
	}

	public String getMarker() {
		return data.getMarker();
	}

	public void setMarker(String marker) {
		data.setMarker(marker);
	}

	public boolean isAdapterForType(Object type) {
		return type == MarkerAdapter.class;
	}
}
