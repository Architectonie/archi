package org.artec.doma.arcon.aaa.one;

import org.artec.doma.arcon.IArcAbstractOn;
import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.arcon.base.ArcLightArcOnArchiElement;
import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.base.ArcArconUtils;
import org.artec.doma.base.ArcPropertyList;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.impl.EClassImpl;

import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ImplementationEvent;

public class ArcJiraEvent extends ImplementationEvent implements IArchimateElement, IArcAbstractOn, IArcLightOn {

    private static final String ARC_TYPE__JIRA_EVENT = "ArcJiraEvent";
	// Constantes pour les propriétés Jira
    public static final String PROPERTY_JIRA_ID = "jira.Id";
    public static final String PROPERTY_JIRA_TYPE = "jira.Type";
    public static final String PROPERTY_JIRA_STATUS = "jira.Status";
    public static final String PROPERTY_JIRA_URL = "jira.Url";

	private static final String ARC_PRIMARY_PROFILE_NAME = "arc.ArcJiraEvent";
    /**
     * Synchronise les propriétés Jira de cet événement avec celles du concept Archimate passé en paramètre.
     * Si une propriété existe déjà dans le concept, elle est mise à jour avec la valeur de cet événement.
     * Sinon, la propriété est ajoutée au concept.
     *
     * @param concept Le concept Archimate avec lequel synchroniser les propriétés.
     */
    /**
     * Synchronise les propriétés Jira de cet événement avec celles du concept Archimate passé en paramètre.
     *
     * @param concept Le concept Archimate avec lequel synchroniser les propriétés.
     */
    public void registryAndSynchronizeProperties(IProperties concept) {
        String[] jiraPropertyKeys = {
            PROPERTY_JIRA_ID,
            PROPERTY_JIRA_TYPE,
            PROPERTY_JIRA_STATUS,
            PROPERTY_JIRA_URL
        };
		ArcArconUtils.synchronizeProperties(this, concept, jiraPropertyKeys);
    }
    
    // Classe EMF statique pour différencier ArcJiraEvent
    private static final EClass ARC_JIRA_EVENT_ECLASS = new EClassImpl() {{
        setName(ARC_TYPE__JIRA_EVENT);
    }};


    @Override
    protected EClass eStaticClass() {
        return ARC_JIRA_EVENT_ECLASS;
    }

    public ArcJiraEvent() {
        super();
        // Initialise les propriétés Jira
        initializeProperties();
    }

    public ArcPropertyList getProperties_butArcType() {
    	return ArcArchiProperties.getPropertyList(getProperties());
    }
    
    // Méthode pour initialiser les propriétés
    private void initializeProperties() {
    	set_default_values();
    }

    // Helper pour ajouter une propriété
    public void addProperty(String key, String defaultValue) {
        IProperty prop = IArchimateFactory.eINSTANCE.createProperty();
        String arobased = ArcLightArcOnArchiElement.getOrEnforceArobaseName(key);
        prop.setKey(arobased);
        prop.setValue(defaultValue);
        getProperties().add(prop);
        
    }
    
	@Override
	public void setProperty(String propertyId, String propertyValue) {
		this.addProperty(propertyId, propertyValue);
		
	}

    // Getters/Setters pour les propriétés Jira
    public String getJiraId() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_ID);
        return prop != null ? prop.getValue() : "";
    }

    public void setJiraId(String jiraId) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_ID);
        if (prop != null) {
            prop.setValue(jiraId);
        }
    }

    public String getJiraType() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_TYPE);
        return prop != null ? prop.getValue() : "";
    }

    public void setJiraType(String type) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_TYPE);
        if (prop != null) {
            prop.setValue(type);
        }
    }

    public String getJiraStatus() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_STATUS);
        return prop != null ? prop.getValue() : "";
    }

    public void setJiraStatus(String status) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_STATUS);
        if (prop != null) {
            prop.setValue(status);
        }
    }

    public String getJiraUrl() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_URL);
        return prop != null ? prop.getValue() : "";
    }

    public void setJiraUrl(String url) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_JIRA_URL);
        if (prop != null) {
            prop.setValue(url);
        }
    }

    @Override
    public String getName() {
        String name = super.getName();
        if (name == null || name.isEmpty()) {
            return "Jira Event: " + getJiraId();
        }
        return name;
    }


    @Override
    public String getType() {
        return ARC_TYPE__JIRA_EVENT;
    }
    
    @Override
	public IProfile createArcOnPrimaryProfile() {
	    IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
	    profile.setName(ARC_PRIMARY_PROFILE_NAME);
        String conceptType1 = IArchimatePackage.eINSTANCE.getImplementationEvent().getName();
	    profile.setConceptType(conceptType1);
	    return profile;
	}

	@Override
	public void set_default_values() {
        // Crée et ajoute les propriétés Jira
        addProperty( PROPERTY_JIRA_ID, "");
        addProperty( PROPERTY_JIRA_TYPE, "");
        addProperty( PROPERTY_JIRA_STATUS, "");
        addProperty( PROPERTY_JIRA_URL, "");
		
	}


}