package org.artec.com.resp.zeromq;

import org.artec.com.resp.cor.TimeSeriesStreamAble;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;
import org.osgi.framework.ServiceRegistration;
import org.osgi.util.tracker.ServiceTracker;

public class ZeroMqTimeSeriesStreamSubActivator {
    private ServiceRegistration<TimeSeriesStreamAble> serviceRegistration;
    private ZeroMqTimeSeriesStreamService zeroMqService;
    
    public void start(BundleContext context) throws Exception {
        // 1. Instanciation du service ZeroMQ
        zeroMqService = new ZeroMqTimeSeriesStreamService();
        zeroMqService.setBundleContext(context);  // Optionnel

        // 2. Démarrage du service
        zeroMqService.startStream();

        // 3. Enregistrement du service OSGi
        serviceRegistration = (ServiceRegistration<TimeSeriesStreamAble>) context.registerService(
        		TimeSeriesStreamAble.class.getName(),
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
        ServiceTracker<TimeSeriesStreamAble, TimeSeriesStreamAble> tracker =
            new ServiceTracker<>(context, TimeSeriesStreamAble.class, null);
        tracker.open();
        TimeSeriesStreamAble streamService = tracker.getService();

        if (streamService != null) {
            streamService.emit(System.currentTimeMillis(), "test/topic", "42.0");
        }
    }
}
