package org.architectonie.archi.listener;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.emf.common.notify.Adapter;
import org.eclipse.emf.common.notify.Notification;
import org.eclipse.emf.common.notify.Notifier;

public class ArchiModelEntityEventListener implements Adapter {

	private static Log logger = ArcPluginLogger.getLogger(ArchiModelEntityEventListener.class);

	@Override
	public void notifyChanged(Notification notification) {
		int eventType = notification.getEventType();
		Object notifier = notification.getNotifier();
		Object feature = notification.getFeature();
		Object newValue = notification.getNewValue();
		Object oldValue = notification.getOldValue();

		switch (eventType) {
		case Notification.SET:
			logger.info("Propriété modifiée : " + feature + " = " + newValue);
			break;
		case Notification.ADD:
			logger.info("Élément ajouté : " + newValue);
			break;
		case Notification.REMOVE:
			logger.info("Élément supprimé : " + oldValue);
			break;
		}
	}

	@Override
	public Notifier getTarget() {
		return null;
	}

	@Override
	public void setTarget(Notifier newTarget) {
	}

	@Override
	public boolean isAdapterForType(Object type) {
		return false;
	}
}
