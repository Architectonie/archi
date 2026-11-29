package org.artec.doma.arcon;

import org.artec.doma.arcon.abs.IArcLightOn;
import org.artec.doma.base.ArcArchiProperties;
import org.artec.doma.base.ArcArconUtils;
import org.eclipse.emf.ecore.EClass;
import org.eclipse.emf.ecore.impl.EClassImpl;
import org.soe.accroc.IProject;
import com.archimatetool.model.IArchimateElement;
import com.archimatetool.model.IArchimateFactory;
import com.archimatetool.model.IArchimatePackage;
import com.archimatetool.model.IDiagramModelArchimateObject;
import com.archimatetool.model.IDiagramModelObject;
import com.archimatetool.model.IProfile;
import com.archimatetool.model.IProperties;
import com.archimatetool.model.IProperty;
import com.archimatetool.model.impl.ImplementationEvent;

public class ArcProjectWorkPackage extends ImplementationEvent implements IArchimateElement, IArcAbstractOn, IProject, IArcLightOn {

	public final static String ARC_TYPE = "ArcProject";
	private static final String ARC_PRIMARY_PROFILE_NAME = ARC_PREFIC_DOT + ARC_TYPE;

	// Constantes pour les propriétés mappées sur IProject
    public static final String PROPERTY_PROJECT_CANONICAL = "project.Canonical";
    public static final String PROPERTY_PROJECT_NAMESPACE = "project.Namespace";
    public static final String PROPERTY_PROJECT_ID = "project.Id";
    public static final String PROPERTY_PROJECT_NAME = "project.Name";
    public static final String PROPERTY_PROJECT_TITLE = "project.Title";
    public static final String PROPERTY_PROJECT_NATURAL_ID = "project.NaturalId";

    
	public ArcProjectWorkPackage() {
		super();
		initializeProperties();
	}

    
    /**
     * Synchronise les propriétés spécifiques à ITask entre une source et une cible.
     *
     * @param source L'objet source implémentant ITask.
     * @param target L'objet cible sur lequel synchroniser les propriétés.
     */
    public void registryAndSynchronizeProperties(IProperties concept) {
        ArcArconUtils.synchronizeProperties(this, concept);
    }
    
    
    // Classe EMF statique pour différencier ArcProjectWorkPackage
    private static final EClass ARC_PROJECT_WORK_PACKAGE_ECLASS = new EClassImpl() {{
        setName("ArcProjectWorkPackage");
    }};

    // Attribut embarqué
    private IProject project;

    @Override
    protected EClass eStaticClass() {
        return ARC_PROJECT_WORK_PACKAGE_ECLASS;
    }

 
    

    // Méthode pour initialiser les propriétés
    private void initializeProperties() {
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_CANONICAL, "");
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_NAMESPACE, "");
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_ID, "");
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_NAME, "");
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_TITLE, "");
        IArcAbstractOn.addProperty(this, PROPERTY_PROJECT_NATURAL_ID, "");
    }

    // Getter/Setter pour l'attribut IProject embarqué
    public IProject getProject() {
        return this.project;
    }

    public void setProject(IProject project) {
        this.project = project;
        if (project != null) {
            // Mise à jour des propriétés Archi à partir du projet
            setProjectCanonical(project.getValeurCanonique());
            setProjectNamespace(project.getNamespace());
            setProjectId(project.getId());
            setProjectName(project.getProjectName());
            setProjectTitle(project.getTitle());
            setProjectNaturalId(project.getNaturalId());
        }
    }

    // Implémentation des méthodes de IProject (délégation à l'objet embarqué ou aux propriétés Archi)
    @Override
    public String getValeurCanonique() {
        return project != null ? project.getValeurCanonique() : getProjectCanonical();
    }

    @Override
    public String getNamespace() {
        return project != null ? project.getNamespace() : getProjectNamespace();
    }

    @Override
    public String getId() {
        return project != null ? project.getId() : getProjectId();
    }



    @Override
    public String getTitle() {
        return project != null ? project.getTitle() : getProjectTitle();
    }

    @Override
    public String getNaturalId() {
        return project != null ? project.getNaturalId() : getProjectNaturalId();
    }

    // Getters/Setters pour les propriétés Archi (mapping des attributs de IProject)
    public String getProjectCanonical() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_CANONICAL);
        return prop != null ? prop.getValue() : "";
    }

    public void setProjectCanonical(String valeurCanonique) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_CANONICAL);
        if (prop != null) {
            prop.setValue(valeurCanonique);
        }
    }

    public String getProjectNamespace() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NAMESPACE);
        return prop != null ? prop.getValue() : "";
    }

    public void setProjectNamespace(String namespace) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NAMESPACE);
        if (prop != null) {
            prop.setValue(namespace);
        }
    }

    public String getProjectId() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_ID);
        return prop != null ? prop.getValue() : "";
    }

    public void setProjectId(String id) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_ID);
        if (prop != null) {
            prop.setValue(id);
        }
    }



    public void setProjectName(String name) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NAME);
        if (prop != null) {
            prop.setValue(name);
        }
    }

    public String getProjectTitle() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_TITLE);
        return prop != null ? prop.getValue() : "";
    }

    public void setProjectTitle(String title) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_TITLE);
        if (prop != null) {
            prop.setValue(title);
        }
    }

    public String getProjectNaturalId() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NATURAL_ID);
        return prop != null ? prop.getValue() : "";
    }

    public void setProjectNaturalId(String naturalId) {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NATURAL_ID);
        if (prop != null) {
            prop.setValue(naturalId);
        }
    }

    @Override
    public String getName() {
        String name = super.getName();
        if (name == null || name.isEmpty()) {
            String projectName = getProjectName();
            return !projectName.isEmpty() ? "WorkPackage: " + projectName : "WorkPackage";
        }
        return name;
    }

    // Pas de redéfinition de getName() pour IProject, on utilise getProjectName() à la place
    @Override
    public String getProjectName() {
        return project != null ? project.getProjectName() : getProjectNameFromProperties();
    }

    private String getProjectNameFromProperties() {
        IProperty prop = ArcArchiProperties.findPropertyByKey(this, PROPERTY_PROJECT_NAME);
        return prop != null ? prop.getValue() : "";
    }

    @Override
    public String getType() {
        return "ArcProjectWorkPackage";
    }
    
    @Override
	public IProfile createArcOnPrimaryProfile() {
	    IProfile profile = IArchimateFactory.eINSTANCE.createProfile();
	    profile.setName(ARC_PRIMARY_PROFILE_NAME);
        String conceptType1 = IArchimatePackage.eINSTANCE.getWorkPackage().getName();
	    profile.setConceptType(conceptType1);
	    return profile;
	}
    
	@Override
	public void addProperty(String key, String defaultValue) {
        IArcAbstractOn.addProperty(this, key, defaultValue);
		
	}

	@Override
	public void setProperty(String propertyId, String propertyValue) {
        IArcAbstractOn.addProperty(this, propertyId, propertyValue);

	}
	
	/**
	 * @TODO to correct
	 * @param archiElement
	 * @param dmao
	 * @return rather than IArcLightOn 
	 */
	public static ArcProjectWorkPackage createArcon(IArchimateElement archiElement, IDiagramModelArchimateObject dmao) {

		ArcProjectWorkPackage lightArcon = new ArcProjectWorkPackage();
		lightArcon.registryAndSynchronizeProperties(archiElement);

		dmao.setFillColor("#A55BF0");
		dmao.setLineColor("#441A6E");
		dmao.setLineStyle(IDiagramModelObject.LINE_STYLE_SOLID);
		dmao.setLineWidth(3);

		return lightArcon;
	}
}