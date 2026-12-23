package org.artec.activators;

/**
 * Constantes du menu racine « (@@) Vince Extension » du popup contextuel.
 *
 * <p><b>Lot M1 (2026-12-23)</b> — arbitrage utilisateur : ce menu racine est isolé et porte,
 * <b>entre nous</b> (échanges, docs, constantes), le nom de travail
 * {@link #MENU_CONTEXTUEL_SUR_ENTITE} « Menu Contextuel sur entité ». C'est à ce niveau —
 * DIRECTEMENT sous la racine, pas dans « Local Aspects » — que s'accrochent les sous-menus
 * « From $X » des <b>spécialisations</b> (types d'entité à profil principal, ex. « From Journey »,
 * « From ADR »), distincts des menus aspectuels « as @ X @ » de « Local Aspects ».</p>
 */
public interface IArcExtension {

	/** Label affiché du menu racine (inchangé). */
	public static final String VINCE_EXTENSION = "(@@) Vince Extension";
	public static final String VINCE_EXTENSION_MENU = "vince.extension.menu";

	/**
	 * Lot M1 — <b>nom de travail</b> (entre nous) du menu racine {@link #VINCE_EXTENSION} :
	 * « Menu Contextuel sur entité ». Utilisé dans les docs, les javadoc et les constantes ;
	 * le label affiché reste {@link #VINCE_EXTENSION}.
	 */
	public static final String MENU_CONTEXTUEL_SUR_ENTITE = "Menu Contextuel sur entité";
}
