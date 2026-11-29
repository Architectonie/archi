/**
 * This program and the accompanying materials
 * are made available under the terms of the License
 * which accompanies this distribution in the file LICENSE.txt
 */
package org.artec.doma;

import org.eclipse.osgi.util.NLS;

public class Messages extends NLS {

    private static final String BUNDLE_NAME = "org.artec.doma.messages"; //$NON-NLS-1$


    public static String EventImporter_1;

    public static String EventImporter_10;

    public static String EventImporter_11;

    public static String EventImporter_12;

    public static String EventImporter_13;

    public static String EventImporter_14;

    public static String EventImporter_2;

    public static String EventImporter_3;

    public static String EventImporter_4;

    public static String EventImporter_5;

    public static String EventImporter_6;

    public static String EventImporter_7;

    public static String EventImporter_9;

    public static String EventImportHandler_0;

    public static String EventImportHandler_1;

    public static String Create_JiraEvent;

    public static String Create_taskEvent;
    
    public static String Create_projectWP;
    
    public static String Create_ResourceObserver;

    public static String Create_NewModel;
    
    public static String Create_ResourceSimplObserver;
    
    public static String Create_ResourceSimplePeriObserver;
    
    public static String Create_Feature;

    public static String Create_TechnicalProcessCommand;
    
    // @FEAT_0013_1
    public static String Create_JourneyCommand;

    // @FEAT_0013_2 
    public static String SearchOtherCreate_JourneyCommand;
    
    // @FEAT_0016_2 
	public static String Create_TaskCommand;


    
    static {
        // initialize resource bundle
        NLS.initializeMessages(BUNDLE_NAME, Messages.class);
    }

    private Messages() {
    }
}
