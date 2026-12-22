# Registre des views managées — Listener Architectonie

Source de vérité Java : `org.architectonie.archi.views.ArtecViewDefinition`.
Point d'accès central : `org.architectonie.archi.views.ArtecViewRegistry`.
La correspondance avec `plugin.xml` est vérifiée par `ArtecViewRegistryCharacterization`.

## Correspondance des symboles et des labels

Le label d'onglet et les descripteurs `<view>` ne contiennent pas de suffixe de feature. Le label **Managed Views** ajoute ` #FEAT_...` lorsqu'une feature existe. Il n'y a **pas d'espace entre le symbole et le label**. Au runtime, `MyManageViewsMenuListener` remplace les commandes statiques de secours par les actions issues du registre central.

Référence des caractères emoji et symboles Unicode : [W3Schools — HTML Emoji Reference](https://www.w3schools.com/charsets/ref_emoji.asp).

L'ancienne icône « tête de tigre » a été retirée des vues managées. Le fichier `terminal_icon.png` étant strictement identique au tigre, son attribut a également été retiré de Terminal, JShell, JShell Evolv, Python, MCP et Search. Seul `arc.png`, qui n'est pas un tigre, reste déclaré et affiché pour Palette. Les fichiers image ne sont pas supprimés du disque. Les huit autres vues appellent `setTitleImage(null)` à leur création pour effacer une image d'onglet déjà affectée ; l'identité visuelle des vues symbolisées est portée par le caractère Unicode.

| Vue (Enum) | Symbole | Signification | Label d'onglet | Label Managed Views | View ID |
|---|---:|---|---|---|---|
| `PROPERTIES` | ♏ | Scorpion | `♏Properties - Artec` | `♏Properties - Artec #FEAT_024` | `org.architectonie.archi.views.ArcPropertiesView` |
| `MCP` | ♈ | Bélier | `♈MCP - Artec` | `♈MCP - Artec #FEAT_032` | `org.architectonie.archi.views.ArtecMcpView` |
| `JSHELL` | ♌ | Lion | `♌JShell - Artec` | `♌JShell - Artec #FEAT_030` | `org.architectonie.archi.views.JShellView` |
| `JSHELL_EVOLV` | ♋ | Cancer | `♋JShell Evolv. - Artec` | `♋JShell Evolv. - Artec #FEAT_030.1` | `org.architectonie.archi.views.jshell.evolv.JShellEvolvView` |
| `PYTHON` | ⛎ | Serpentaire | `⛎Python - Artec` | `⛎Python - Artec #FEAT_031` | `org.architectonie.archi.views.PythonShellView` |
| `PALETTE` | ♑ | Capricorne | `♑Palette - Artec` | `♑Palette - Artec #FEAT_015` | `org.artec.view.ArcPaletteView` |
| `SEARCH` | ♐ | Sagittaire | `♐Search - Artec` | `♐Search - Artec #FEAT_034` | `org.architectonie.archi.views.SearchArtecView` |
| `LOGGER` | 🪵 | Bois / bûche — log, dominance marron | `🪵Logger - Artec` | `🪵Logger - Artec #FEAT_035` | `org.architectonie.archi.views.SimpleListenerView` |
| `TERMINAL` | ⬛ | Écran noir — console, dominance noire | `⬛Terminal - Artec` | `⬛Terminal - Artec #FEAT_036` | `org.architectonie.archi.views.CustomTerminalView` |
| `MANAGED_VIEWS` | 📚 | Livres — registre/panneau des vues managées | `📚Managed Views - Artec` | `📚Managed Views - Artec #FEAT_037` | `org.architectonie.archi.views.ManagedViewsView` |

Les IDs de vues sont stables : les renommages ne changent ni les perspectives, ni les appels `showView`, ni les paramètres de commandes existants.

## Écoute des sélections dans Properties - Artec

Le modèle principal ne change que lors d'une sélection explicite d'une entité depuis une source activée. Les listeners sont branchés directement sur les `ISelectionProvider` des sources, et non sur le `SelectionService` global : une ré-émission de la sélection courante lors d'un simple focus ne change donc pas le modèle. Une sélection vide ou sans entité est ignorée. L'adapter EMF continue à rafraîchir le modèle courant indépendamment de ces boutons.

Le préfixe `✓` indique une synchronisation **ACTIVE**, le préfixe `✗` une synchronisation **INACTIVE**. L'infobulle répète cet état et l'action disponible au clic.

| Bouton actif / inactif | Source | Préférence persistante | Défaut |
|---|---|---|---|
| `✓ ↔ Models` / `✗ ↔ Models` | Arbre Models (`ITreeModelView`) | `propertiesArtec.listen.MODELS` | activé |
| `✓ ↔ Search` / `✗ ↔ Search` | `SearchArtecView` | `propertiesArtec.listen.SEARCH` | activé |
| `✓ ↔ Diagrammes` / `✗ ↔ Diagrammes` | Éditeur (`IArchimateDiagramEditor`) | `propertiesArtec.listen.DIAGRAMS` | activé |

Les préférences sont stockées dans le nœud `org.architectonie.archi.listener` et flushées à chaque changement.

## Concept stabilisé

```yaml
---
Concept:
  identifiant: "Registre des vues managées Architectonie"
  syn: "Managed Views Architectonie | registre des vues Artec | vues introduites par le listener"
  description: >-
    Registre central des vues introduites par le listener Architectonie. Il associe à chaque
    vue un identifiant stable, un label d'onglet, un label Managed Views avec feature éventuelle,
    un symbole et sa signification. Il centralise aussi les sources de sélection autorisées et
    leurs préférences d'écoute, sans confondre focus workbench et sélection explicite d'entité.
  tan: "Workbench Eclipse RCP — exposition et cycle de vie des vues"
  biconcept: "Identité symbolique × Organisation des vues — le registre tense les labels stricts et le cycle de vie Managed Views."
  origine:
    date: "2026-12-21"
    lieu: "Projet Architectonie / Archi-Coop — listener Architectonie"
    references:
      - "ArtecViewDefinition.java"
      - "ArtecViewRegistry.java"
      - "plugin.xml"
      - "ArtecViewRegistryCharacterization.java"
      - "https://www.w3schools.com/charsets/ref_emoji.asp"
```
