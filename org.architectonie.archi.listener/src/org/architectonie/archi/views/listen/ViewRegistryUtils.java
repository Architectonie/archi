package org.architectonie.archi.views.listen;

import org.eclipse.core.runtime.IExtension;
import org.eclipse.core.runtime.IExtensionPoint;
import org.eclipse.core.runtime.IExtensionRegistry;
import org.eclipse.core.runtime.Platform;
import org.eclipse.ui.IWorkbench;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.views.IViewDescriptor;

import java.util.ArrayList;
import java.util.List;

public class ViewRegistryUtils {

    public static List<IViewDescriptor> getRegisteredViews() {
        List<IViewDescriptor> views = new ArrayList<>();
        IWorkbench workbench = PlatformUI.getWorkbench();
        IExtensionRegistry registry = Platform.getExtensionRegistry();
        IExtensionPoint extensionPoint = registry.getExtensionPoint("org.eclipse.ui.views");

        if (extensionPoint != null) {
            IExtension[] extensions = extensionPoint.getExtensions();
            for (IExtension extension : extensions) {
                for (org.eclipse.core.runtime.IConfigurationElement configElement : extension.getConfigurationElements()) {
                    if ("view".equals(configElement.getName())) {
                        String id = configElement.getAttribute("id");
                        IViewDescriptor descriptor = workbench.getViewRegistry().find(id);
                        if (descriptor != null) {
                            views.add(descriptor);
                        }
                    }
                }
            }
        }
        return views;
    }
}