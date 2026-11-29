package org.artec.com.zeromq;

import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

public class EventStreamSubActivator {
    private ServiceRegistration<EventStreamAble> serviceRegistration;
    private ZeroMqStreamService zeroMqService;
    
    public void start(BundleContext context) throws Exception {
        // 1. Instanciation du service ZeroMQ
        zeroMqService = new ZeroMqStreamService();
        zeroMqService.setBundleContext(context);  // Optionnel

        // 2. Démarrage du service
        zeroMqService.startStream();

        // 3. Enregistrement du service OSGi
        serviceRegistration = (ServiceRegistration<EventStreamAble>) context.registerService(
            EventStreamAble.class.getName(),
            zeroMqService,
            null
        );
        System.out.println("Service TimeSeriesStreamService enregistré.");
    }

    public void stop(BundleContext context) throws Exception {
        if (serviceRegistration != null) {
            serviceRegistration.unregister();
        }
        if (zeroMqService != null) {
            zeroMqService.stopStream();
        }
    }
    
    public void autotest() {
    	BundleContext context = FrameworkUtil.getBundle(getClass()).getBundleContext();
        ServiceTracker<EventStreamAble, EventStreamAble> tracker =
            new ServiceTracker<>(context, EventStreamAble.class, null);
        tracker.open();
        EventStreamAble streamService = tracker.getService();

        if (streamService != null) {
            streamService.emit(System.currentTimeMillis(), "test/topic", "42.0");
        }
    }
}
