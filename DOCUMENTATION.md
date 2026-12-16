# Documentation de conception — Simulation Satellites & Balises

Ce document présente les choix d'architecture, les patrons de conception retenus et le fonctionnement détaillé du projet **Satellites & Balises**. Tous les diagrammes et explications ci-dessous correspondent à l'état actuel du code source.

---

## 1. Vue d'ensemble et cas d'utilisation

L'application simule une flotte de **balises océanographiques** (`Tracker`) dérivant dans un océan pour collecter des mesures environnementales, et des **satellites** (`Satellite`) en orbite horizontale chargés de récupérer ces mesures lorsque les balises remontent à la surface. L'utilisateur peut également piloter la simulation en direct grâce à un **langage de commandes (DSL)** saisi depuis l'interface graphique ou chargé depuis un script.

```mermaid
flowchart LR
    User(["Utilisateur"])
    Clock(["Horloge Swing (Timer)"])

    subgraph App["Système : Simulation Satellites & Balises"]
        UC1["Lancer et observer la simulation"]
        UC2["Redimensionner / passer en plein écran"]
        UC3["Consulter les logs de transmission en direct"]
        UC4["Effacer le journal des transmissions"]
        UC5["Faire avancer la simulation (tick)"]
        UC6["Collecter des mesures océanographiques"]
        UC7["Transmettre les mesures à un satellite"]
        UC8["Piloter la simulation par commandes (DSL)"]
    end

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    User --> UC8
    Clock --> UC5
    UC8 -.->|configure / contrôle| UC5
    UC5 -.->|déclenche| UC6
    UC5 -.->|déclenche| UC7
    UC7 -.->|notifie| UC3
```

### Découpage en packages

Le projet est organisé en couches découplées afin de séparer strictement la logique métier, le langage de commandes, le rendu graphique et la gestion d'événements :

| Package | Rôle | Dépendances autorisées |
|---|---|---|
| `model` | Orchestration de la simulation (`Simulation`, `World`) | `eventHandler`, `model.*` |
| `model.entity` | Entités simulées (`SimulableEntity`, `MobileEntity`, `Satellite`, `Tracker`) | `model`, `model.activity`, `model.movement`, `model.sensor`, `model.data`, `eventHandler` |
| `model.activity` | Machine à états des balises (pattern **State**), dont le pilotage manuel (`ManualMovement`) | `model`, `model.entity`, `model.movement`, `eventHandler` |
| `model.movement` | Cinématiques de déplacement (pattern **Strategy**) | `model`, `model.entity` |
| `model.sensor` | Capteurs embarqués et fabrique (`Sensor`, `DefaultSensors`) | `model.data` |
| `model.data` | Mesures typées et immuables (`Data<T>`, `AbstractData<T>`, …) | Aucune (Java standard) |
| `lang` | Analyseur syntaxique (`CommandParser`) et contexte d'exécution (`SimulationCommandContext`) | `lang.ast`, `model`, `model.entity`, `model.movement`, `model.sensor` |
| `lang.ast` | Arbre syntaxique abstrait immuable du DSL (`Program`, `Command` scellée, 8 `record` de commandes) | `lang` (`SimulationCommandContext`) |
| `eventHandler` | Bus d'événements générique (pattern **Observer / Pub-Sub**) | `model.entity`, `model.data` |
| `log` | Journalisation console (`SimulationLogger`) | `eventHandler`, `model.data` |
| `view` | Rendu graphique Swing / `nicellipse`, barre de commandes et journal UI (`GlobalView`, `CommandBarView`, `LogView`, …) | `model`, `eventHandler`, `log`, `nicellipse` |

> **Principe clé :** aucun fichier de `model.*` ni de `lang.*` n'importe `javax.swing`, `java.awt`, `nicellipse` ou `view`. La simulation comme le moteur de commandes sont entièrement exécutables et testables sans interface graphique (`-Djava.awt.headless=true`).

---

## 2. Structuration du modèle de la simulation

### Choix de conception

1. **Séparation `Simulation` / `World`** :
   - `World` est un `record(int width, int depth)` immuable représentant l'espace logique (en unités arbitraires : `0..width` horizontalement, `0` = surface et `depth` = fond marin).
   - `Simulation` centralise la liste des `Satellite`, la liste des `Tracker`, le `World` et le bus `EventHandler`. Elle permet d'ajouter et de retirer dynamiquement des entités (`addSatellite`, `removeSatellite`, `addTracker`, `removeTracker`), et sa méthode `tick()` fait avancer toutes les entités puis détecte les passages de satellites au-dessus des balises (`notifySatellitesInRange()`).
2. **Factorisation par `MobileEntity`** :
   - `Satellite` et `Tracker` partagent un identifiant immuable (`id`), une position (`x`, `y`), la primitive `moveTo(x, y)` et une `MovementStrategy`. Ces attributs sont regroupés dans la classe abstraite `MobileEntity` (qui implémente `SimulableEntity`).
3. **Encapsulation stricte** :
   - Les listes exposées (`getSatellites()`, `getTrackers()`, `getData()`, `getReceivedData()`) sont renvoyées via `Collections.unmodifiableList(...)`.
   - Aucun setter libre n'expose l'état interne incohérent d'une balise ou d'un satellite.
4. **Rôle actif du `Satellite`** :
   - `Satellite` porte sa règle de portée horizontale (`isAbove(Tracker)` avec `COMMUNICATION_RANGE = 36`) et archive réellement chaque lot reçu via `receive(List<Data<?>>)`.
   - `getSpeed()` reflète dynamiquement la stratégie de déplacement courante (`orbit.getSpeed()` en orbite horizontale, `0` à l'arrêt), et `restoreDefaultOrbit()` permet de revenir à l'orbite initiale.

### Diagramme de classes du modèle

```mermaid
classDiagram
    class World {
        <<record>>
        +int width
        +int depth
    }

    class Simulation {
        -World world
        -EventHandler eventHandler
        -List~Satellite~ satellites
        -List~Tracker~ trackers
        +addSatellite(Satellite)
        +addTracker(Tracker)
        +removeSatellite(String) boolean
        +removeTracker(String) boolean
        +tick()
        +getWorld() World
        +getEventHandler() EventHandler
        +getSatellites() List~Satellite~
        +getTrackers() List~Tracker~
    }

    class SimulableEntity {
        <<interface>>
        +move(World)
    }

    class MobileEntity {
        <<abstract>>
        -String id
        -int x
        -int y
        -MovementStrategy movementStrategy
        +move(World)
        +moveTo(int, int)
        +setMovementStrategy(MovementStrategy)
        +getMovementStrategy() MovementStrategy
    }

    class Satellite {
        +int COMMUNICATION_RANGE$
        -int defaultSpeed
        -List~Data~ receivedData
        +isAbove(Tracker) boolean
        +receive(List~Data~)
        +getReceivedData() List~Data~
        +getSpeed() int
        +restoreDefaultOrbit()
    }

    class Tracker {
        +int DATA_THRESHOLD$
        -List~Data~ data
        -List~Sensor~ sensors
        -Random random
        -Activity activity
        +move(World)
        +satelliteInRange(Satellite, EventHandler)
        +setMovementStrategy(MovementStrategy)
        +applyActivityMovement(MovementStrategy)
        +resumeAutonomousActivity()
        +collect()
        +clearData()
        +hasCollectedEnoughData() boolean
        +getLinkedSatellite() Optional~Satellite~
    }

    Simulation --> "1" World
    Simulation --> "1" EventHandler
    Simulation o-- "*" Satellite
    Simulation o-- "*" Tracker
    SimulableEntity <|.. MobileEntity
    MobileEntity <|-- Satellite
    MobileEntity <|-- Tracker
    MobileEntity --> "1" MovementStrategy
    Tracker --> "1" Activity
    Tracker --> "*" Sensor
```

---

## 3. Gestion des comportements et des interactions

Deux patrons de conception collaborent pour éviter qu'une classe entité (en particulier `Tracker`) ne devienne monolithique : **State** pour le cycle de vie métier, et **Strategy** pour la cinématique de déplacement. Un troisième patron, **Observer / Pub-Sub**, découple la notification des transmissions.

### 3.1. Cycle de vie d'une balise (Pattern State — `model.activity`)

Au lieu de gérer le comportement de `Tracker` par des booléens et des branchements imbriqués, chaque phase du cycle de vie est encapsulée dans une implémentation de `Activity` :

- **`Activity`** expose :
  - `step(Tracker, World)` : exécute un pas de simulation et décide des transitions ;
  - `onSatelliteInRange(Tracker, Satellite, EventHandler)` : ignoré par défaut, surchargé uniquement par `SurfaceWaiting` ;
  - `linkedSatellite()` : renvoie `Optional.empty()` par défaut, ou le satellite actif pendant `Transmission`.
- Chaque état autonome met à jour le mouvement via `tracker.applyActivityMovement(...)` et bascule vers l'état suivant via `tracker.setActivity(...)`.
- **Pilotage manuel (`ManualMovement`)** : lorsqu'une stratégie est imposée de l'extérieur via `tracker.setMovementStrategy(strategy)` (par exemple depuis le langage de commandes), la balise bascule dans l'état `ManualMovement` afin que le cycle autonome n'écrase pas la stratégie imposée. L'appel à `tracker.resumeAutonomousActivity()` (`mouvement <id> auto`) permet de reprendre le cycle autonome en `ExplorationCollection`.

```mermaid
stateDiagram-v2
    [*] --> ExplorationCollection

    ExplorationCollection --> Ascent : Fin de segment et mémoire pleine\n(data.size() >= DATA_THRESHOLD)
    ExplorationCollection --> ExplorationCollection : Fin de segment et mémoire non pleine\n(collecte aléatoire + nouveau segment)

    Ascent --> SurfaceWaiting : Surface atteinte\n(y == 0)

    SurfaceWaiting --> Transmission : Satellite à portée\n(onSatelliteInRange → receive + DataTransmissionEvent)

    Transmission --> Descent : Durée écoulée\n(25 ticks → tracker.clearData())

    Descent --> ExplorationCollection : Profondeur cible atteinte\n(y >= max(50, depth / 2))

    ExplorationCollection --> ManualMovement : Pilotage manuel\n(setMovementStrategy)
    ManualMovement --> ExplorationCollection : Retour cycle autonome\n(resumeAutonomousActivity)
```

> **Note :** `setMovementStrategy(...)` peut interrompre n'importe quel état du cycle autonome (`ExplorationCollection`, `Ascent`, `SurfaceWaiting`, `Transmission` ou `Descent`) pour basculer vers `ManualMovement`.

| État | Stratégie de mouvement associée | Responsabilité |
|---|---|---|
| `ExplorationCollection` | `RandomDriftMovement` | Dérive par segments aléatoires ; tente une mesure en fin de segment |
| `Ascent` | `VerticalAscentMovement` | Remonte verticalement vers la surface (`y = 0`) |
| `SurfaceWaiting` | `MovementStrategy.STATIONARY` | Attend immobile ; déclenche la transmission dès qu'un satellite passe à portée |
| `Transmission` | `MovementStrategy.STATIONARY` | Maintient la liaison active 25 ticks, puis vide la mémoire de la balise |
| `Descent` | `DiagonalDescentMovement` | Redescend en diagonale jusqu'à la profondeur d'exploration |
| `ManualMovement` | Stratégie imposée par l'appelant | Applique la cinématique manuelle (renouvelle les segments si `RandomDriftMovement`) sans exécuter le cycle autonome |

### 3.2. Stratégies de déplacement (Pattern Strategy — `model.movement`)

La cinématique est isolée des entités et des états :

```mermaid
classDiagram
    class MovementStrategy {
        <<interface>>
        +STATIONARY$ MovementStrategy
        +move(MobileEntity, World)
    }

    class HorizontalOrbitMovement {
        +int ORBIT_MARGIN$
        -int speed
        +getSpeed() int
        +move(MobileEntity, World)
    }

    class VerticalAscentMovement {
        -int speed
        +move(MobileEntity, World)
    }

    class DriftingMovement {
        <<abstract>>
        #int vx
        #int vy
        #moveWithHorizontalBounce(MobileEntity, World)
    }

    class RandomDriftMovement {
        -Random random
        -int stepsRemaining
        +move(MobileEntity, World)
        +isLegFinished() boolean
        +pickNewLeg()
    }

    class DiagonalDescentMovement {
        -boolean reachedTarget
        +move(MobileEntity, World)
        +hasReachedTarget() boolean
    }

    MovementStrategy <|.. HorizontalOrbitMovement
    MovementStrategy <|.. VerticalAscentMovement
    MovementStrategy <|.. DriftingMovement
    DriftingMovement <|-- RandomDriftMovement
    DriftingMovement <|-- DiagonalDescentMovement
```

- `DriftingMovement` factorise le rebond sur les bords latéraux (`0` et `world.width()`), partagé entre l'exploration et la descente.
- `Satellite` configure `HorizontalOrbitMovement` dans son constructeur et n'a pas besoin de redéfinir `move(World)`.

### 3.3. Bus d'événements et dynamique d'une transmission

Le package `eventHandler` implémente un bus d'événements découplé :
- `EventHandler` associe chaque classe d'événement (`Class<? extends AbstractEvent>`) à un ensemble d'écouteurs.
- Lors de `send(AbstractEvent)`, une copie défensive (`List.copyOf`) est effectuée avant l'itération afin d'éviter toute `ConcurrentModificationException` si un écouteur se désabonne pendant une notification.
- `DataTransmissionEvent` encapsule la balise émettrice, le satellite récepteur et une copie immuable (`List.copyOf`) des données transmises, garantissant que le vidage ultérieur de la mémoire de la balise ne corrompt pas l'événement.

Le diagramme de séquence ci-dessous illustre un pas complet menant à une transmission :

```mermaid
sequenceDiagram
    participant Timer as Timer (Main)
    participant Sim as Simulation
    participant Sat as Satellite
    participant Trk as Tracker
    participant State as SurfaceWaiting
    participant Bus as EventHandler
    participant LogC as SimulationLogger
    participant LogV as LogView
    participant GV as GlobalView

    Timer->>Sim: tick()
    Sim->>Sat: move(world)
    Sim->>Trk: move(world)
    Sim->>Sat: isAbove(trk)
    Sat-->>Sim: true
    Sim->>Trk: satelliteInRange(sat, bus)
    Trk->>State: onSatelliteInRange(trk, sat, bus)
    State->>Sat: receive(trk.getData())
    State->>Bus: send(DataTransmissionEvent)
    Bus->>LogC: onDataTransmission(event)
    Bus->>LogV: onDataTransmission(event)
    State->>Trk: setActivity(new Transmission(sat))
    Timer->>GV: refresh()
    GV->>GV: syncWith + projette positions + dessine lien pointillé
```

---

## 4. Représentation des capteurs et des mesures

### Choix de conception

1. **Inversion de dépendance via `Sensor`** :
   - `Tracker` ne connaît pas les types concrets de mesures (`Temperature`, `Salinity`, …). Il manipule uniquement une `List<Sensor>` (interface fonctionnelle `Data<?> measure()`).
   - `DefaultSensors` centralise la fabrication des 4 capteurs standards à partir d'un `Random`. Elle est utilisée à la fois par `Tracker` à l'initialisation et par `SimulationCommandContext` lors d'une reconfiguration dynamique via la commande `capteurs`.
   - `Tracker` propose un constructeur injectable `(id, x, y, List<Sensor>, Random)` ainsi que `setSensors(List<Sensor>)`, permettant de spécialiser une balise sur certains capteurs et d'écrire des tests déterministes.
2. **Mesures typées et immuables (`model.data`)** :
   - L'interface générique `Data<T>` préserve le type de la mesure (`Double` ou `Integer`) au lieu d'exposer `Object`.
   - `AbstractData<T>` factorise `toString()` (`getType() + " : " + getDetails()`).
   - Tous les champs des classes concrètes sont `final` (objets valeur immuables).

```mermaid
classDiagram
    class Sensor {
        <<interface>>
        +measure() Data~?~
    }

    class DefaultSensors {
        +temperature(Random)$ Sensor
        +salinity(Random)$ Sensor
        +turbidity(Random)$ Sensor
        +oceanCurrent(Random)$ Sensor
        +all(Random)$ List~Sensor~
    }

    class Data~T~ {
        <<interface>>
        +getType() String
        +getValue() T
        +getDetails() String
    }

    class AbstractData~T~ {
        <<abstract>>
        +toString() String
    }

    class Temperature {
        -double celsius
        +getValue() Double
    }

    class Salinity {
        -double psu
        +getValue() Double
    }

    class Turbidity {
        -int ntu
        +getValue() Integer
    }

    class OceanCurrent {
        -int speed
        -DirectionEnum direction
        +getValue() Integer
    }

    class DirectionEnum {
        <<enumeration>>
        NORTH
        SOUTH
        EAST
        WEST
    }

    DefaultSensors ..> Sensor : crée
    Sensor ..> Data : produit
    Data <|.. AbstractData
    AbstractData <|-- Temperature
    AbstractData <|-- Salinity
    AbstractData <|-- Turbidity
    AbstractData <|-- OceanCurrent
    OceanCurrent --> DirectionEnum
```

---

## 5. Organisation de la visualisation et relations avec le modèle

### Architecture Modèle / Langage / Vue

```mermaid
flowchart TD
    Main["Main (assemblage + Timer + running)"]
    Sim["Simulation (Modèle)"]
    Bus["EventHandler"]

    subgraph Lang["Couche Langage (lang / lang.ast)"]
        Parser["CommandParser"]
        AST["Program / Command (AST)"]
        Ctx["SimulationCommandContext"]
    end

    subgraph Views["Couche Vue (Swing / nicellipse)"]
        CBV["CommandBarView (NORTH)"]
        GV["GlobalView (CENTER : ciel + océan + liens)"]
        SV["SkyView"]
        OV["OceanView"]
        SatV["SatelliteView"]
        TrkV["TrackerView"]
        LV["LogView (SOUTH : journal temps réel)"]
    end

    LogC["SimulationLogger (console)"]

    Main --> Sim
    Main --> Parser
    Main --> Ctx
    Main --> CBV
    Main --> GV
    Main --> LV
    CBV -.->|"callback commande"| Main
    Parser --> AST
    AST --> Ctx
    Ctx --> Sim
    GV --> SV
    GV --> OV
    SV o-- SatV
    OV o-- TrkV
    Sim --> Bus
    Bus -->|DataTransmissionEvent| LogC
    Bus -->|DataTransmissionEvent| LV
    SatV -.->|lit position| Sim
    TrkV -.->|lit position / état| Sim
```

### Principes clés de la vue

1. **Vues purement passives et pilotage centralisé dans `Main`** :
   - Aucune vue ne modifie directement l'état du modèle ni ne porte de règle métier.
   - `Main` assemble les trois zones de la fenêtre (`CommandBarView` en `NORTH`, `GlobalView` en `CENTER`, `LogView` en `SOUTH`) et cadence l'horloge via un `Timer` conditionné par un drapeau `AtomicBoolean running` (pilotable par `pause` / `reprendre`).
   - Après chaque exécution de commande, `Main` appelle `globalView.refresh()` dans un bloc `finally` afin de garantir la cohérence de l'affichage même si la simulation est en pause ou si un script multi-commandes échoue en cours de route.
2. **Synchronisation dynamique (`syncWith`)** :
   - `GlobalView` conserve une référence vers `Simulation` et délègue à `skyView.syncWith(satellites, world)` et `oceanView.syncWith(trackers, world)` lors de l'initialisation et à chaque `refresh()`.
   - Les `SatelliteView` et `TrackerView` correspondant aux entités créées ou supprimées à chaud via le DSL sont ainsi automatiquement ajoutées ou retirées du graphe Swing.
3. **Projection logique → pixels (adaptation plein écran)** :
   - Le modèle évolue dans un `World` de dimensions logiques constantes (`1000 × 250`).
   - Lors de `refresh(World)`, `SatelliteView` et `TrackerView` projettent les coordonnées logiques sur la taille réelle de `SkyView` et `OceanView` (`scaleX = panelWidth / world.width()`, `scaleY = maxTop / world.depth()`).
   - Conséquence : en redimensionnant la fenêtre ou en passant en plein écran, les satellites traversent toute la largeur de l'écran sans disparaître prématurément, les balises exploitent toute la surface de l'océan, et l'alignement vertical lors des transmissions reste exact.
   - Les décors (`Star` dans `SkyView`, `Bubble` dans `OceanView`) utilisent des ratios horizontaux (`0.0..1.0`) pour couvrir l'écran à toute résolution.
4. **Barre de commandes découplée (`CommandBarView`)** :
   - Panneau Swing composé d'un champ de saisie (avec infobulle d'exemples et validation par la touche Entrée), d'un bouton *Exécuter* et d'un bandeau de statut coloré (vert pour `OK`, rouge pour `Erreur`).
   - `CommandBarView` ne connaît ni `CommandParser` ni `Simulation` : elle reçoit un simple `Consumer<String>` et encadre l'appel dans un `try / catch` au sein de `submit()` pour mettre à jour son propre statut.
5. **Journalisation graphique découplée (`LogView`)** :
   - `LogView` implémente `TransmissionEventListener` et s'abonne directement au bus d'événements de `Simulation`.
   - Elle réutilise `SimulationLogger.formatTransmission(event)` pour garantir la cohérence avec les logs console, et protège ses mises à jour Swing avec `SwingUtilities.invokeLater`.

---

## 6. Langage de commandes (DSL) — AST, parseur et exécution

Les packages `lang` et `lang.ast` implémentent un mini-langage déclaratif et impératif permettant de piloter la simulation en direct depuis `CommandBarView` ou depuis un fichier de script (`CommandParser.parseFile(Path)`).

### 6.1. Architecture du DSL (Patterns Command & Interpreter)

1. **Représentation abstraite (`lang.ast`)** :
   - `Program` est un `record(List<Command> commands)` exécutant les commandes séquentiellement.
   - `Command` est une `sealed interface` restreinte à 8 `record` immuables (`CreateSatelliteCmd`, `CreateTrackerCmd`, `DeleteEntityCmd`, `SetMovementCmd`, `SetSensorsCmd`, `StepCmd`, `SetRunningCmd`, `CommentCmd`), garantissant une hiérarchie fermée et sûre au typage.
2. **Analyseur syntaxique (`CommandParser`)** :
   - Découpe les scripts ligne par ligne (`\R`) puis par point-virgule (`;`) sur une même ligne, tout en préservant les commentaires (`#` et `//`, même lorsqu'ils contiennent des `;`).
   - Accepte des mots-clés bilingues (français / anglais) insensibles à la casse.
   - Valide dès le parsing le nombre d'arguments, la validité des entiers (`NumberFormatException` convertie en message lisible avec numéro de ligne), la validité des types de mouvement et des capteurs, ainsi que les bornes de `avancer` (`1..10000`).
3. **Contexte d'exécution (`SimulationCommandContext`)** :
   - Agit exclusivement sur `Simulation` et `AtomicBoolean running`, **sans aucune dépendance vers la couche graphique**.
   - Assure les validations sémantiques : unicité des identifiants entre satellites et balises, bornes de coordonnées (`x` dans `0..world.width()`, altitude satellite `y` dans `0..260`, profondeur balise `y` dans `0..world.depth()`), existence de l'entité cible, et résolution des `MovementStrategy` et `Sensor`.

```mermaid
classDiagram
    class CommandParser {
        +int MAX_STEP_TICKS$
        +parseScript(String) Program
        +parseFile(Path) Program
    }

    class Program {
        <<record>>
        +List~Command~ commands
        +execute(SimulationCommandContext)
    }

    class Command {
        <<sealed interface>>
        +execute(SimulationCommandContext)
    }

    class CreateSatelliteCmd {
        <<record>>
        +String id
        +int x
        +int y
        +int speed
    }

    class CreateTrackerCmd {
        <<record>>
        +String id
        +int x
        +int y
    }

    class DeleteEntityCmd {
        <<record>>
        +String id
    }

    class SetMovementCmd {
        <<record>>
        +String entityId
        +String movementType
        +Integer param
    }

    class SetSensorsCmd {
        <<record>>
        +String trackerId
        +List~String~ sensorNames
    }

    class StepCmd {
        <<record>>
        +int steps
    }

    class SetRunningCmd {
        <<record>>
        +boolean running
    }

    class CommentCmd {
        <<record>>
        +String comment
    }

    class SimulationCommandContext {
        +int MAX_SATELLITE_Y$
        -Simulation simulation
        -AtomicBoolean running
        +createSatellite(String, int, int, int)
        +createTracker(String, int, int)
        +deleteEntity(String)
        +setMovement(String, String, Integer)
        +setSensors(String, List~String~)
        +step(int)
        +setRunning(boolean)
    }

    CommandParser ..> Program : produit
    Program o-- "*" Command
    Command <|.. CreateSatelliteCmd
    Command <|.. CreateTrackerCmd
    Command <|.. DeleteEntityCmd
    Command <|.. SetMovementCmd
    Command <|.. SetSensorsCmd
    Command <|.. StepCmd
    Command <|.. SetRunningCmd
    Command <|.. CommentCmd
    Command ..> SimulationCommandContext : délègue
    SimulationCommandContext --> "1" Simulation
```

### 6.2. Référence des commandes supportées

Plusieurs commandes peuvent être enchaînées sur une même ligne en les séparant par `;`.

| Commande (alias) | Syntaxe | Contraintes & effet |
|---|---|---|
| `satellite` | `satellite <id> <x> <y> <vitesse>` | Crée un satellite. `id` unique, `x ∈ [0..width]`, `y ∈ [0..260]`, `vitesse >= 1`. |
| `balise` (`tracker`) | `balise <id> <x> <y>` | Crée une balise. `id` unique, `x ∈ [0..width]`, `y ∈ [0..depth]`. |
| `supprimer` (`delete`) | `supprimer <id>` | Supprime le satellite ou la balise correspondant à `<id>`. |
| `mouvement` (`movement`) | `mouvement <id> <type> [vitesse]` | Modifie la cinématique d'un satellite ou d'une balise (bascule la balise en `ManualMovement`). Types sans paramètre : `fixe` (`stationary`), `derive` (`drift`), `descente` (`descent`), `auto` (`normal`, `cycle` — reprend le cycle autonome ou l'orbite initiale). Types avec `<vitesse >= 1>` : `orbit` (`horizontal`), `montee` (`ascent`, `vertical`). |
| `capteurs` (`sensors`) | `capteurs <trackerId> <c1> [c2...]` | Remplace les capteurs d'une balise. Valeurs reconnues : `temperature` (`temp`), `salinite` (`salinity`), `turbidite` (`turbidity`), `courant` (`courantometre`, `oceancurrent`), ou `all` / `default` (utilisé seul). |
| `avancer` (`step`) | `avancer <nbTicks>` | Exécute immédiatement `<nbTicks>` pas de simulation (`1..10000`), utile notamment en mode pause. |
| `pause` | `pause` | Met l'horloge de simulation en pause (`running = false`). Aucun argument admis. |
| `reprendre` (`play`, `run`) | `reprendre` | Relance l'horloge de simulation (`running = true`). Aucun argument admis. |
| Commentaire | `# texte` ou `// texte` | Ignoré à l'exécution (les `;` contenus dans un commentaire sont conservés dans le commentaire). |

### 6.3. Séquence d'exécution d'une commande

```mermaid
sequenceDiagram
    participant User as Utilisateur
    participant CBV as CommandBarView
    participant Main as Main
    participant Parser as CommandParser
    participant Prog as Program (AST)
    participant Ctx as SimulationCommandContext
    participant Sim as Simulation
    participant GV as GlobalView

    User->>CBV: saisit commande + Entrée
    CBV->>Main: onCommandSubmitted.accept(raw)
    Main->>Parser: parseScript(raw)
    Parser-->>Main: Program (AST)
    Main->>Prog: execute(ctx)
    loop Pour chaque Command
        Prog->>Ctx: action métier (ex. setMovement / createSatellite)
        Ctx->>Sim: modifie le modèle
    end
    Main->>GV: refresh() (bloc finally)
    GV->>GV: syncWith + repaint
    CBV->>CBV: setSuccess(raw) (ou setError si exception)
```

---

## 7. Pistes d'évolution pour les étapes suivantes

L'architecture en couches découplées prépare directement les évolutions restantes du cahier des charges :

1. **Sauvegarde et restauration de l'état de la simulation** :
   - La séparation stricte entre `Simulation` (sans référence Swing) et `view` permet d'appliquer directement le pattern **Memento** ou une sérialisation (JSON / binaire) sur l'état de `Simulation` (`World`, positions des entités, `Activity` courante, capteurs, données collectées et données archivées par chaque `Satellite`), puis de resynchroniser `GlobalView` via `refresh()`.
2. **Chargement de fichiers de scénarios depuis l'interface** :
   - `CommandParser.parseFile(Path)` est déjà implémenté ; il peut être exposé via un bouton *Charger script* dans `CommandBarView` ou une commande dédiée dans le DSL.
3. **Découplage complet `lang` ↔ `lang.ast` (Visitor / Pattern Matching)** :
   - `Command` étant déjà une `sealed interface`, la méthode `execute(SimulationCommandContext)` pourrait être déplacée hors des nœuds AST vers un interpréteur externe basé sur un `switch` exhaustif, ce qui éliminerait la dépendance de `lang.ast` vers `lang` et faciliterait l'ajout d'autres passes sur l'AST (formatage, validation statique, export de script).
