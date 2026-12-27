package org.artec.activators;

import org.eclipse.osgi.util.NLS;

/**
 * Messages NLS du package {@code org.artec.activators} — menus contextuels
 * Artec (Shape, LabelFit, Gravitic…).
 *
 * <p>FEAT_042 « LabelFit » : entrées du sous-menu « Label... » du menu
 * « Shape... » (Local View).</p>
 */
public class Messages extends NLS {

    private static final String BUNDLE_NAME = "org.artec.activators.messages"; //$NON-NLS-1$

    // _____ FEAT_040 — Shape menu (Fiches) _____
    public static String ShapeMenu_label;
    public static String ShapeMenu_tooltip_prefix;
    public static String ShapeMenu_tooltip_suffix;

    // _____ FEAT_042 — LabelFit menu _____
    public static String LabelFitMenu_label;
    public static String LabelFitMenu_onOneLine_label;
    public static String LabelFitMenu_onOneLine_tooltip;
    public static String LabelFitMenu_widthSmall_label;
    public static String LabelFitMenu_widthSmall_tooltip;
    public static String LabelFitMenu_widthMedium_label;
    public static String LabelFitMenu_widthMedium_tooltip;
    public static String LabelFitMenu_widthLarge_label;
    public static String LabelFitMenu_widthLarge_tooltip;
    public static String LabelFitMenu_heightSmall_label;
    public static String LabelFitMenu_heightSmall_tooltip;
    public static String LabelFitMenu_heightMedium_label;
    public static String LabelFitMenu_heightMedium_tooltip;
    public static String LabelFitMenu_heightLarge_label;
    public static String LabelFitMenu_heightLarge_tooltip;

    // _____ FEAT_043 — Gravitic menu _____
    public static String GraviticMenu_label;
    public static String GraviticMenu_selfReposition_label;
    public static String GraviticMenu_selfReposition_tooltip;
    public static String GraviticMenu_selfRepositionAnimated_label;
    public static String GraviticMenu_selfRepositionAnimated_tooltip;
    public static String GraviticMenu_contentReposition_label;
    public static String GraviticMenu_contentReposition_tooltip;
    public static String GraviticMenu_contentRepositionAnimated_label;
    public static String GraviticMenu_contentRepositionAnimated_tooltip;
    public static String GraviticMenu_freeze_label;
    public static String GraviticMenu_freeze_tooltip;
    public static String GraviticMenu_elasRigid_label;
    public static String GraviticMenu_elasRigid_tooltip;
    public static String GraviticMenu_elasDefault_label;
    public static String GraviticMenu_elasDefault_tooltip;
    public static String GraviticMenu_elasLoose_label;
    public static String GraviticMenu_elasLoose_tooltip;

    // _____ FEAT_043/044 — Modalité d'ancrage (@visual.pos.anchorage) _____
    public static String GraviticMenu_anchorage_label;
    public static String GraviticMenu_anchorageFree_label;
    public static String GraviticMenu_anchorageFree_tooltip;
    public static String GraviticMenu_anchorageElastic_label;
    public static String GraviticMenu_anchorageElastic_tooltip;
    public static String GraviticMenu_anchorageHeavy_label;
    public static String GraviticMenu_anchorageHeavy_tooltip;
    public static String GraviticMenu_anchorageFixed_label;
    public static String GraviticMenu_anchorageFixed_tooltip;
    public static String GraviticMenu_anchorageHeavyContent_label;
    public static String GraviticMenu_anchorageHeavyContent_tooltip;
    public static String GraviticMenu_anchorageFixedContent_label;
    public static String GraviticMenu_anchorageFixedContent_tooltip;

    static {
        // initialize resource bundle
        NLS.initializeMessages(BUNDLE_NAME, Messages.class);
    }

    private Messages() {
    }
}
