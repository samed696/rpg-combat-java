# Jeu de Combat RPG — Projet Java orienté objet

Projet universitaire de programmation orientée objet : un jeu de combat tour par tour écrit en **Java 8** et exécutable directement dans **Eclipse**. Deux interfaces utilisent le même moteur : la **console** complète et l'**interface graphique Swing** (Phase 3).

Le joueur choisit un personnage (Guerrier, Mage, Archer ou Paladin), équipe une arme, puis affronte soit une IA, soit un second joueur local. Les combats produisent un résultat, attribuent de l'expérience, font monter les personnages de niveau et alimentent un historique en mémoire. En graphique, la validation de la création enchaîne directement sur l'écran de combat : aucun retour au menu.

---

## 1. Contraintes respectées

| Contrainte | État |
|---|---|
| Java 8 uniquement (`--release 8`, `JavaSE-1.8`) | ✅ |
| Eclipse sans Maven ni Gradle | ✅ |
| Bibliothèque standard Java uniquement (`java.util`, `java.io`) | ✅ |
| Console complète + interface Swing avec le même moteur métier | ✅ |
| Aucune base de données (historique en mémoire) | ✅ |
| Aucun framework externe, aucun JUnit | ✅ |
| Diagrammes PlantUML (`.puml`) | ✅ 5 fichiers |
| Projet Node.js voisin non modifié | ✅ |

> Les seuls avertissements affichés par `javac` concernent l'option `--release 8` jugée « obsolete » par les versions récentes du JDK. Ce ne sont pas des erreurs.

---

## 2. Arborescence finale

```text
rpg-combat-java/
├── .classpath                         Build path Eclipse (JavaSE-1.8, src → bin)
├── .project                           Métadonnées du projet Eclipse
├── .gitignore                         bin/ et *.class ignorés
├── README.md                          Cette documentation
├── src/
│   ├── interfaces/
│   │   ├── Magique.java               Contrat mana
│   │   ├── SelecteurAction.java       Contrat stratégie de combat
│   │   └── Soignable.java             Contrat soin
│   ├── model/
│   │   ├── ActionCombat.java          enum ATTAQUER / DEFENDRE / COMPETENCE_SPECIALE / SOIGNER
│   │   ├── Archer.java                Personnage à distance
│   │   ├── Arme.java                  Bonus attaque / défense
│   │   ├── Competence.java            Ressource, coût, usages, rôle attaque ou soin
│   │   ├── Guerrier.java              Combattant corps-à-corps
│   │   ├── Joueur.java                Pseudo, personnage et palmarès
│   │   ├── Mage.java                  Lanceur de sorts, Soignable par le mana
│   │   ├── Paladin.java               Guerrier pieux, Soignable par la foi (3e niveau)
│   │   ├── Personnage.java            Classe abstraite de base
│   │   ├── PersonnageMagique.java     Classe abstraite intermédiaire (mana)
│   │   ├── TypeCompetence.java        enum ATTAQUE / SOIN
│   │   ├── TypePersonnage.java        enum des 4 types
│   │   └── TypeRessource.java         enum MANA / ENDURANCE / FOI
│   ├── combat/
│   │   ├── Combat.java                Moteur tour par tour + API jouerTour pour la GUI
│   │   └── ResultatCombat.java        Résultat immuable + rapport
│   ├── service/
│   │   ├── FabriquePersonnage.java    Seul endroit qui connaît les classes concrètes
│   │   ├── HistoriqueCombat.java      Historique en mémoire et palmarès
│   │   └── SelecteurActionAleatoire.java  Stratégie IA
│   ├── main/
│   │   ├── JeuRpgConsole.java         Point d'entrée et menus
│   │   └── SelecteurActionConsole.java    Stratégie joueur humain
│   ├── test/
│   │   ├── TestsRpg.java              Suite de tests permanente (sans JUnit)
│   │   ├── TestsGuiCreation.java      Tests Swing : création → combat, sans retour au menu
│   │   ├── TestsGuiCombat.java        Tests Swing : actions, tours, refus, victoire/défaite
│   │   └── TestsCorrectionsCombat.java Tests Swing : identité du personnage, tours, résultat, journal
│   ├── util/
│   │   ├── Clavier.java               Lecture clavier sécurisée
│   │   ├── ConstantesJeu.java         Toutes les constantes de règles
│   │   ├── Hasard.java                Random encapsulé, graine injectable
│   │   └── Validateurs.java           Validations partagées
│   └── gui/                           Interface Swing (MVC), voir section 11
│       ├── MainFrame.java             Fenêtre, CardLayout et navigation création → combat
│       ├── MenuPanel.java             Menu Dark Fantasy
│       ├── Theme.java                 Couleurs, polices, images et boutons communs
│       ├── NouvellePartiePanel.java   Écran de création (Vue)
│       ├── ControleurCreation.java    Création via FabriquePersonnage (Contrôleur)
│       ├── ApercuCreation.java        Statistiques en lecture seule (DTO)
│       ├── GameState.java             État partagé : personnage créé conservé
│       ├── CombatPanel.java           Écran de combat (Vue) : portraits, PV, ressources, journal
│       ├── ControleurCombat.java      Tours joueur/IA via Combat (Contrôleur)
│       ├── EtatCombattant.java        DTO d'un combattant affiché
│       └── ApercuCombat.java          DTO complet de l'écran de combat
├── resources/images/                  Images locales, aucun accès réseau
├── docs/capture_creation_personnage.png
└── uml/
    ├── cas_utilisation.puml
    ├── diagramme_classes.puml
    ├── sequence_creation_personnage.puml
    ├── sequence_combat.puml
    └── sequence_fin_combat.puml
```

**42 fichiers Java** au total, dont 4 fichiers de tests.

---

## 3. Importation et exécution dans Eclipse

### 3.1 Importer le projet

1. Ouvrir Eclipse.
2. Menu **File → Import…**
3. Choisir **General → Existing Projects into Workspace**, puis **Next**.
4. Cocher **Select root directory** et sélectionner le dossier :

   ```text
   C:\Users\riahi\OneDrive\Desktop\restoront\rpg-combat-java
   ```

5. Le projet **`JeuDeCombatRPG`** apparaît dans la liste. Le cocher puis cliquer sur **Finish**.

### 3.2 Vérifier la version de Java

1. Clic droit sur le projet → **Build Path → Configure Build Path…**
2. Onglet **Libraries** : la ligne doit indiquer **JRE System Library [JavaSE-1.8]**.
3. Onglet **Source** : le dossier `src` doit être présent, et le dossier de sortie doit être `bin`.

Ces réglages sont déjà fournis par `.classpath` et `.project` : normalement aucune modification n'est nécessaire. Si Eclipse n'a pas de JRE 1.8 installé, ajouter un JRE 8 via **Window → Preferences → Java → Installed JREs**.

### 3.3 Lancer le jeu

1. Ouvrir `src/main/JeuRpgConsole.java`.
2. Clic droit → **Run As → Java Application**.
3. La console affiche :

```text
==========================================
   JEU DE COMBAT RPG - VERSION CONSOLE
==========================================
Choisissez votre pseudo :
```

### 3.4 Lancer les tests

1. Ouvrir `src/test/TestsRpg.java`, `src/test/TestsGuiCreation.java`, `src/test/TestsGuiCombat.java` ou `src/test/TestsCorrectionsCombat.java`.
2. Clic droit → **Run As → Java Application**.
3. La console doit se terminer par :

```text
=== 1135 VERIFICATIONS REUSSIES ===
TOUS LES TESTS PASSENT
```

pour `TestsRpg`, par `=== 47 VERIFICATIONS GUI REUSSIES ===` pour `TestsGuiCreation`, par `=== 58 VERIFICATIONS GUI COMBAT REUSSIES ===` pour `TestsGuiCombat` et par `=== 52 VERIFICATIONS CORRECTIONS COMBAT REUSSIES ===` pour `TestsCorrectionsCombat`.

Aucun paramètre `-ea` n'est nécessaire : la méthode `verifier(boolean, String)` lève elle-même une `AssertionError`. Le dossier `resources` doit être sur le classpath pour les portraits.

### 3.5 Projet automatiquement compilé

Eclipse compile dans `bin/` à chaque sauvegarde. Le dossier `bin/` et les fichiers `.class` sont ignorés par Git.

---

## 4. Compilation et exécution en ligne de commande

Depuis PowerShell, placé dans le dossier `rpg-combat-java` :

```powershell
$sources = Get-ChildItem -Recurse -Filter '*.java' 'src' | ForEach-Object { $_.FullName }

javac --release 8 -encoding UTF-8 -d bin $sources
java -cp "bin;resources" main.JeuRpgConsole
java -cp "bin;resources" test.TestsRpg
java -cp "bin;resources" test.TestsGuiCreation
java -cp "bin;resources" test.TestsGuiCombat
java -cp "bin;resources" gui.MainFrame
```

La compilation doit afficher uniquement les trois avertissements « source/target 8 is obsolete » si le JDK installé est plus récent que Java 8. Avec un vrai JDK 8, aucun avertissement.

---

## 5. Menu principal

```text
1. Creer ou recreer un personnage
2. Voir les statistiques
3. Equiper / changer d'arme
4. Combattre contre l'IA
5. Combattre contre un second joueur local
6. Voir l'historique des combats
7. Quitter
```

### Règles résumées

- **Attaque normale** : `force + bonus de classe + bonus d'arme + hasard (0 à 4) − défense cible`, avec un minimum de 1 dégât.
- **Défense** : +3 de défense pour la prochaine attaque reçue, puis la posture est consommée.
- **Compétence spéciale** : puissance fixe, consomme une ressource (endurance, mana ou foi) et un nombre d'utilisations limité par combat.
- **Soin** : disponible uniquement pour `Mage` (mana) et `Paladin` (foi), jamais au-delà des PV maximum.
- **Expérience** : 50 + 10 × niveau du vaincu. Seuil initial 100, puis 100 + 50 × (niveau − 1). Chaque niveau donne +5 PV max, +2 force, +1 défense et restaure les PV.
- **Palmarès** : mis à jour à chaque combat via `HistoriqueCombat.ajouter(joueur, resultat)`.

Les armes proposées sont : conservation de l'arme actuelle, Épée longue, Arc renforcé, Bâton runique, ou arme personnalisée (bonus de 0 à 200).

---

## 6. Concepts orientés objet exigés

| Concept | Où le trouver dans le code | Exemple concret |
|---|---|---|
| **Encapsulation** | `Personnage`, `Competence`, `ResultatCombat`, `HistoriqueCombat` | Attributs `private` ; `getCompetences()` et `getJournal()` renvoient des listes non modifiables ; copie défensive du journal dans `ResultatCombat` |
| **Abstraction** | `Personnage`, `PersonnageMagique`, `Combat` | `Combat` ne connaît que `Personnage` et `SelecteurAction`, jamais une classe concrète |
| **Classe abstraite** | `Personnage`, `PersonnageMagique` | Méthodes abstraites `getClasse()`, `calculerBonusClasse()`, `utiliserCompetenceSpeciale()` |
| **Héritage — 3 niveaux** | `Personnage → Guerrier → Paladin` et `Personnage → PersonnageMagique → Mage` | `Paladin` hérite de `Guerrier` et ajoute la foi ; `Mage` hérite du mana de `PersonnageMagique` |
| **Interface (3)** | `Soignable`, `Magique`, `SelecteurAction` | `Mage` et `Paladin` implémentent `Soignable` avec des ressources différentes ; humain et IA implémentent `SelecteurAction` |
| **Polymorphisme** | `FabriquePersonnage`, `Combat`, `JeuRpgConsole` | Une référence `Personnage` appelle `getClasse()` : Guerrier, Mage, Archer ou Paladin répondent différemment |
| **Surcharge de constructeurs** | `Personnage`, `Guerrier`, `Mage`, `Archer`, `Paladin`, `Arme`, `Competence`, `Joueur`, `Hasard`, `Combat`, `JeuRpgConsole` | `new Guerrier("Hero")` et `new Guerrier("Hero", new Arme("Hache", 4, 0))` |
| **Surcharge de méthodes** | `Personnage.subirDegats(int)` / `subirDegats(int, boolean)` ; `HistoriqueCombat.ajouter(ResultatCombat)` / `ajouter(Joueur, ResultatCombat)` | Une attaque spéciale peut ignorer la défense |
| **Redéfinition (`@Override`)** | `getClasse()`, `calculerBonusClasse()`, `toString()`, `peutUtiliser()`, `soigner()` | `Paladin.calculerBonusClasse()` appelle `super` puis ajoute +1 |
| **Polymorphisme dynamique dans `main`** | `JeuRpgConsole.creerPersonnage()` et `lancerCombat()` | `Personnage p = FabriquePersonnage.creer(type, nom);` puis `new Combat(p, adversaire, selecteur, hasard)` |
| **Template method** | `Personnage.attaquer()` appelle `calculerBonusClasse()` | Algorithme commun, hook polymorphique |
| **Séparation modèle / vue** | `Combat` vs `main.JeuRpgConsole` | Le moteur retourne `ResultatCombat` et un journal ; la console décide de l'affichage |

---

## 7. Diagrammes UML (PlantUML)

Les fichiers se trouvent dans `uml/`. Ils peuvent être ouverts avec le plugin PlantUML d'Eclipse, avec PlantUML Web Server ou avec n'importe quel éditeur compatible.

| Fichier | Contenu |
|---|---|
| `diagramme_classes.puml` | Classes, interfaces, enums, héritages, associations et visibilités |
| `cas_utilisation.puml` | Acteurs, cas d'utilisation et relations `<<include>>` / `<<extend>>` |
| `sequence_creation_personnage.puml` | Saisie pseudo, choix du type, équipement de l'arme |
| `sequence_combat.puml` | Boucle de tour, stratégies joueur/IA, actions et régénération |
| `sequence_fin_combat.puml` | Expérience, montée de niveau, résultat, palmarès et historique |

Les diagrammes ont été relus après chaque phase : signatures, constructeurs, interfaces et règles de soin correspondent au code compilé.

---

## 8. Tests permanents

`src/test/TestsRpg.java` contient 12 groupes de vérifications exécutés par un simple `main` :

1. Création des quatre personnages par la fabrique
2. Surcharge des constructeurs
3. Attaque et calcul exact des dégâts
4. Défense et consommation de la posture
5. Soin, plafond de PV et ressources
6. Compétences spéciales des quatre classes
7. Expérience et montée de niveau
8. Victoire, défaite, résultat et historique
9. Validations et saisies invalides
10. Polymorphisme et interfaces
11. Stratégie IA (aucun soin impossible, aucune compétence de soin utilisée comme attaque)
12. Sélecteur console (actions réellement possibles uniquement)

**Résultat réellement exécuté : 1135 vérifications réussies, `TOUS LES TESTS PASSENT`.**

Les tests utilisent `Hasard(graine)` pour rendre les dégâts reproductibles et ne dépendent d'aucune bibliothèque externe.

---

## 9. Scénario de démonstration devant le professeur

Durée prévue : **5 à 7 minutes**. Le scénario est volontairement déterministe grâce à une arme personnalisée à +200 d'attaque, qui garantit une victoire au premier tour.

### Partie 1 — Présentation du jeu et du polymorphisme (4 min)

| Étape | Action | Entrée clavier | Ce qui est démontré |
|---|---|---|---|
| 1 | Lancer `main.JeuRpgConsole` | — | Bannière et menu en français |
| 2 | Saisir le pseudo | `Alice` | Création du `Joueur` |
| 3 | Choisir « Créer un personnage » | `1` | Début du polymorphisme |
| 4 | Nom du personnage | `Hero` | Validation du texte |
| 5 | Type | `1` (Guerrier) | `FabriquePersonnage` → `new Guerrier(...)` |
| 6 | Arme personnalisée | `5`, `EpeeLegende`, `200`, `0` | Surcharge du constructeur `Arme` |
| 7 | Voir les statistiques | `2` | PV, force, défense, compétence `Coup puissant` |
| 8 | Combattre contre l'IA | `4` | Adversaire créé par la fabrique |
| 9 | Choisir l'attaque | `1` | Dispatch dynamique de `calculerBonusClasse()` |
| 10 | Lire le résultat | — | `Vainqueur : Guerrier Hero`, 1 tour, +60 XP |
| 11 | Consulter l'historique | `6`, `1` | Détail du combat, palmarès 1 victoire |
| 12 | Quitter | `0`, `7` | Sortie propre, aucune boucle bloquante |

### Partie 2 — Difficulté supplémentaire (2 min, optionnelle)

Relancer l'application et créer un **Paladin** (type `4`). Montrer que l'action « Se soigner » apparaît dans le menu de combat uniquement quand le personnage est blessé : c'est le polymorphisme de l'interface `Soignable` (foi pour le Paladin, mana pour le Mage).

Créer ensuite un **Mage** (type `2`) et choisir « Utiliser une competence speciale » : la console n'affiche que **Boule de feu**, jamais **Soin magique**, car les compétences de soin sont réservées à l'action `SOIGNER`.

### Partie 3 — Tests et UML (1 min)

Lancer `test.TestsRpg` et montrer la fin :

```text
=== 1135 VERIFICATIONS REUSSIES ===
TOUS LES TESTS PASSENT
```

Ouvrir ensuite `uml/diagramme_classes.puml` et montrer :

- `Personnage <|-- Guerrier <|-- Paladin` (trois niveaux) ;
- `PersonnageMagique ..|> Magique` et `Mage ..|> Soignable` ;
- `Combat --> SelecteurAction` : le moteur ignore si l'action vient d'un humain ou de l'IA.

### Points à expliquer oralement

1. **Pourquoi une fabrique ?** Pour que le `main` ne connaisse aucune classe concrète : ajouter une nouvelle classe ne change que `FabriquePersonnage` et l'enum `TypePersonnage`.
2. **Pourquoi injecter `Hasard` ?** Pour rendre les dégâts déterministes en test, sans toucher au hasard réel du jeu.
3. **Pourquoi `ResultatCombat` ?** Pour séparer la logique de combat de l'affichage : le moteur ne contient aucun `System.out.println`.
4. **Pourquoi distinguer `ATTAQUE` et `SOIN` ?** Pour garantir qu'une compétence de soin ne soit jamais appelée comme une attaque : c'est une correction apportée après les tests.

---

## 10. Dépannage

| Problème | Solution |
|---|---|
| « JRE System Library [JavaSE-1.8] » manquante dans Eclipse | Installer un JDK 8 puis le déclarer dans **Window → Preferences → Java → Installed JREs** |
| Avertissements « source value 8 is obsolete » | Normaux avec un JDK récent ; le code reste bien compatible Java 8 |
| `TestsRpg` affiche une erreur sur la saisie clavier | Le test remplace temporairement `System.in` et le restaure dans un bloc `finally` |
| Aucune sortie dans la console Eclipse | Vérifier que `main.JeuRpgConsole` est bien sélectionné dans **Run As → Java Application** |
| `bin/` absent | Eclipse le génère automatiquement ; en ligne de commande, `javac -d bin` le crée |

---

## 11. Interface graphique (Swing, MVC)

L'interface graphique ne remplace pas la console : elle utilise exactement les mêmes classes `model`, `combat` et `service`. La console reste la référence fonctionnelle complète et n'a pas été modifiée.

```powershell
$sources = Get-ChildItem -Recurse -Filter '*.java' 'src' | ForEach-Object { $_.FullName }
javac --release 8 -encoding UTF-8 -d bin $sources
java -cp "bin;resources" gui.MainFrame
```

### Architecture MVC

- `gui.MainFrame` : fenêtre Dark Fantasy, `CardLayout` `menu` / `creation` / `combat`, contrôleur de navigation. La validation enregistre le personnage dans `GameState` puis appelle directement `afficherCombat()` : **aucun retour au menu**.
- `gui.MenuPanel` : menu principal, Vue pure (Nouvelle partie, Statistiques, Historique, Quitter).
- `gui.NouvellePartiePanel` : nom, quatre classes avec portrait local, arme compatible, statistiques en direct, boutons Retour / Valider. Vue pure : elle transmet le personnage validé à son `CreationListener`.
- `gui.ControleurCreation` : appelle `FabriquePersonnage` et `Validateurs`, construit l'arme via `model.Arme`, transmet un `ApercuCreation`.
- `gui.GameState` : état partagé qui conserve le personnage créé ; c'est la seule source du combat graphique.
- `gui.ControleurCombat` : récupère le personnage depuis `GameState`, crée l'adversaire avec `FabriquePersonnage.creerAdversaireAleatoire(Hasard)`, utilise `SelecteurActionAleatoire` pour l'IA et alterne les tours via `Combat.jouerTour(...)`. Il valide la disponibilité des actions mais ne recalcule aucune règle de dégâts, de ressources ou de victoire.
- `gui.CombatPanel` : Vue du combat — deux portraits locaux, nom/classe, PV et ressources (mana, foi ou endurance), compétence et usages restants, journal, tour courant, boutons Attaquer / Défendre / Compétence spéciale / Soigner conditionnel / Retour. Elle s'inscrit comme observatrice du contrôleur : chaque action rafraîchit l'affichage.
- `gui.EtatCombattant`, `gui.ApercuCombat` : DTO en lecture seule ; la Vue ne connaît aucun `Personnage`.
- `gui.Theme.imageClasse(...)` : associe chaque classe métier à son portrait dans `resources/images`.

### API moteur ajoutée pour la GUI

`combat.Combat` expose désormais `initialiser()`, `jouerTour(ActionCombat, Competence)`, `estTourPremier()`, `getAttaquantCourant()`, `getCibleCourante()`, `estTermine()`, `getResultat()` et `getNombreTours()`. `demarrer()` délègue à cette même API : **les règles ne sont écrites qu'une seule fois**. `Personnage.getCompetenceSpeciale()` fournit par polymorphisme la compétence d'attaque réellement utilisée par la classe concrète, sans que le moteur ne connaisse Guerrier, Mage, Archer ou Paladin.

### Vérifications

```powershell
java -cp "bin;resources" test.TestsRpg
java -cp "bin;resources" test.TestsGuiCreation
java -cp "bin;resources" test.TestsGuiCombat
java -cp "bin;resources" test.TestsCorrectionsCombat
```

Résultats réellement exécutés : `1135 VERIFICATIONS REUSSIES`, `47 VERIFICATIONS GUI REUSSIES` (dont création → combat et absence de retour au menu), `58 VERIFICATIONS GUI COMBAT REUSSIES` (actions, tours, refus d'actions invalides, compétences sans ressources, victoire, défaite, blocage après la fin) et `52 VERIFICATIONS CORRECTIONS COMBAT REUSSIES` (identité exacte du personnage, tours complets, terminologie finale, journal sans sélection). La console a été relancée après la Phase 3 et ses corrections et se termine toujours par `Merci d'avoir joue. Au revoir, Alice !`.

### Corrections appliquées à la Phase 3

- **Identité du combattant** : `MainFrame` mémorise l'instance exacte validée dans `personnageCombat`. Dès qu'un nouveau personnage est validé, l'ancien combat est détruit et reconstruit depuis `GameState`. Le scénario « samed » Guerrier puis « samed » Paladin affiche désormais `Paladin / samed`, la ressource Foi et les vrais PV du Paladin ; l'instance testée est la même que celle du `GameState`.
- **Numérotation des tours** : `ControleurCombat` tient son propre `numeroTour` (1, 2, 3...). Le journal affiche `Tour 1 - joueur` puis `Tour 1 - adversaire`, puis `Tour 2 - ...`. Le compteur interne de `Combat` continue d'avancer deux fois par tour complet : aucune règle métier n'a été modifiée.
- **Résultat final** : « Victoire » et « Défaite » sont correctement accentués et capitalisés, dans le message, le journal et le bandeau final. Le bandeau précise le vainqueur et le nombre de tours.
- **Journal** : sélection bleue supprimée (couleur de sélection transparente, caret doré, aucun texte sélectionné), fond sombre conservé, défilement automatique vers la dernière ligne, événements intégralement conservés.

Captures : `docs/capture_creation_personnage.png`. Les écrans Statistiques et Historique restent annoncés comme « prévus à la phase suivante » dans la barre de statut ; ils ne sont pas implémentés en graphique.

---

## 12. Résumé

- **42 fichiers Java**, **5 diagrammes PlantUML**, **1 documentation**.
- Compilation vérifiée avec `javac --release 8` : 42 sources, sans erreur.
- `TOUS LES TESTS PASSENT` : 1135 vérifications réellement exécutées.
- `TOUS LES TESTS GUI PASSENT` : 47 vérifications Swing sur la création, dont la transition directe vers le combat et l'absence de retour au menu.
- `TOUS LES TESTS GUI COMBAT PASSENT` : 58 vérifications Swing sur les actions, les tours, les refus, la victoire et la défaite.
- Console vérifiée après la Phase 3 : création, statistiques, armes, combat IA, compétence spéciale, combat local, historique, saisies invalides et quitter.
- Huit défauts détectés puis corrigés : l'IA proposait un soin impossible, une compétence de soin pouvait être choisie comme attaque spéciale, la validation ne menait pas au combat, la vue de combat n'était pas inscrite comme observatrice du contrôleur, un ancien Guerrier pouvait rester affiché à la place d'un nouveau Paladin, les numéros de tours sautaient 1/3/5, le résultat affichait « victoir » et la sélection bleue du journal était permanente.
- `TOUS LES TESTS CORRECTIONS COMBAT PASSENT` : 52 vérifications supplémentaires, dont la reproduction exacte du scénario `samed` Paladin.
- Le projet Node.js présent dans le dossier parent n'a pas été modifié.
