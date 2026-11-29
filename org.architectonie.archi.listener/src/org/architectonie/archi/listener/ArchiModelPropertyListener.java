package org.architectonie.archi.listener;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.Predicate;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.emf.common.notify.Adapter;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.impl.ArchimateModel;

public class ArchiModelPropertyListener implements PropertyChangeListener {
	
	Predicate<Adapter> isArchiModelListener = adapter ->
    adapter instanceof ArchiModelEntityEventListener;
    
    private static final Log logger = ArcPluginLogger.getLogger(ArchiModelPropertyListener.class);
    
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        String propertyName = evt.getPropertyName();
        logger.info("Notification reçue : " + evt.getPropertyName());
        
        
        if (IEditorModelManager.PROPERTY_MODEL_CREATED.equals(propertyName) 
        	|| IEditorModelManager.PROPERTY_MODEL_OPENED.equals(propertyName) ) {
            Object newValue = evt.getNewValue();

            
            logger.info("Modèle créé : " + newValue);
            // Faites ce que vous voulez avec le nouveau modèle
            
            ((ArchimateModel) newValue).eAdapters().add(new ArchiModelEntityEventListener());
        }
      
        else if (IEditorModelManager.PROPERTY_MODEL_REMOVED.equals(propertyName)) {
            Object newValue = evt.getNewValue();
            logger.info("Modèle enlevé : " + newValue);
            // Faites ce que vous voulez avec le nouveau modèle
            ((ArchimateModel) newValue).eAdapters().removeIf(isArchiModelListener);
        }
        
    }
}