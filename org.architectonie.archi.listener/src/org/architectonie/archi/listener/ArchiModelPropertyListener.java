package org.architectonie.archi.listener;

import java.beans.PropertyChangeEvent;
import java.beans.PropertyChangeListener;
import java.util.function.Predicate;

import org.apache.commons.logging.Log;
import org.artec.activators.ArcPluginLogger;
import org.eclipse.emf.common.notify.Adapter;

import com.archimatetool.editor.model.IEditorModelManager;
import com.archimatetool.model.IArchimateModel;
import com.archimatetool.model.impl.ArchimateModel;
import org.artec.doma.ArcArchiProfileUtils;

public class ArchiModelPropertyListener implements PropertyChangeListener {
	
	Predicate<Adapter> isArchiModelListener = adapter ->
    adapter instanceof ArchiModelEntityEventListener;
    
    private static final Log logger = ArcPluginLogger.getLogger(ArchiModelPropertyListener.class);
    
    @Override
    public void propertyChange(PropertyChangeEvent evt) {
        String propertyName = evt.getPropertyName();
        logger.info("Notification reÃ§ue : " + evt.getPropertyName());
        
        
        if (IEditorModelManager.PROPERTY_MODEL_CREATED.equals(propertyName) 
        	|| IEditorModelManager.PROPERTY_MODEL_OPENED.equals(propertyName) ) {
            Object newValue = evt.getNewValue();

            
            logger.info("ModÃ¨le crÃ©Ã© : " + newValue);
            // Faites ce que vous voulez avec le nouveau modÃ¨le
            
            ((ArchimateModel) newValue).eAdapters().add(new ArchiModelEntityEventListener());

            // S'assurer que les profils (stereotypes) Artec sont déclarés sur le modèle à l'ouverture :
            // les profils manquants sont ajoutés par nom (une seule fois, garde d'idempotence du module),
            // avec leur icône chargée dans l'ArchiveManager. Les profils déjà présents (ids legacy compris)
            // ne sont jamais dupliqués.
            if (newValue instanceof IArchimateModel model) {
                int added = ArcArchiProfileUtils.ensureProfilesOnModel(model);
                if (added > 0) {
                    logger.info("Profils Artec ajoutés à l'ouverture du modèle " + model.getName() + " : " + added);
                }
            }
        }
      
        else if (IEditorModelManager.PROPERTY_MODEL_REMOVED.equals(propertyName)) {
            Object newValue = evt.getNewValue();
            logger.info("ModÃ¨le enlevÃ© : " + newValue);
            // Faites ce que vous voulez avec le nouveau modÃ¨le
            ((ArchimateModel) newValue).eAdapters().removeIf(isArchiModelListener);
        }
        
    }
}