# Documentation de conception — Simulation Satellites & Balises

Ce document présente les choix d'architecture, les patrons de conception retenus et le fonctionnement détaillé du projet **Satellites & Balises**. Tous les diagrammes et explications ci-dessous correspondent à l'état actuel du code source.

---

## 1. Vue d'ensemble et cas d'utilisation

L'application simule une flotte de **balises océanographiques** (`Tracker`) dérivant dans un océan pour collecter des mesures environnementales, et des **satellites** (`Satellite`) en orbite horizontale chargés de récupérer ces mesures lorsque les balises remontent à la surface.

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
    end

    User --> UC1
    User --> UC2
    User --> UC3
    User --> UC4
    Clock --> UC5
    UC5 -.->|déclenche| UC6
    UC5 -.->|déclenche| UC7
    UC7 -.->|notifie| UC3
```

### Découpage en packages

Le projet est organisé en couches découplées afin de séparer strictement la logique métier, le rendu graphique et la gestion d'événements :

| Package | Rôle | Dépendances autorisées |
|---|---|---|
| `model` | Orchestration de la simulation (`Simulation`, `World`) | `eventHandler`, `model.*` |
| `model.entity` | Entités simulées (`SimulableEntity`, `MobileEntity`, `Satellite`, `Tracker`) | `model`, `model.activity`, `model.movement`, `model.sensor`, `model.data`, `eventHandler` |
| `model.activity` | Machine à états des balises (pattern **State**) | `model`, `model.entity`, `model.movement`, `eventHandler` |
| `model.movement` | Cinématiques de déplacement (pattern **Strategy**) | `model`, `model.entity` |
| `model.sensor` | Capteurs embarqués et fabrique (`Sensor`, `DefaultSensors`) | `model.data` |
| `model.data` | Mesures typées et immuables (`Data<T>`, `AbstractData<T>`, …) | Aucune (Java standard) |
| `eventHandler` | Bus d'événements générique (pattern **Observer / Pub-Sub**) | `model.entity`, `model.data` |
| `log` | Journalisation console (`SimulationLogger`) | `eventHandler`, `model.data` |
| `view` | Rendu graphique Swing / `nicellipse` et journal UI (`GlobalView`, `LogView`, …) | `model`, `eventHandler`, `log`, `nicellipse` |

> **Principe clé :** aucun fichier de `model.*` n'importe `javax.swing`, `java.awt`, `nicellipse` ou `view`. La simulation est entièrement exécutable et testable sans interface graphique (`-Djava.awt.headless=true`).

---

## 2. Structuration du modèle de la simulation

### Choix de conception

1. **Séparation `Simulation` / `World`** :
   - `World` est un `record(int width, int depth)` immuable représentant l'espace logique (en unités arbitraires : `0..width` horizontalement, `0` = surface et `depth` = fond marin).
   - `Simulation` centralise la liste des `Satellite`, la liste des `Tracker`, le `World` et le bus `EventHandler`. Sa méthode `tick()` fait avancer toutes les entités puis détecte les passages de satellites au-dessus des balises (`notifySatellitesInRange()`).
2. **Factorisation par `MobileEntity`** :
   - `Satellite` et `Tracker` partagent un identifiant immuable (`id`), une position (`x`, `y`), la primitive `moveTo(x, y)` et une `MovementStrategy`. Ces attributs sont regroupés dans la classe abstraite `MobileEntity` (qui implémente `SimulableEntity`).
3. **Encapsulation stricte** :
   - Les listes exposées (`getSatellites()`, `getTrackers()`, `getData()`, `getReceivedData()`) sont renvoyées via `Collections.unmodifiableList(...)`.
   - Aucun setter libre n'expose l'état interne incohérent d'une balise ou d'un satellite.
4. **Rôle actif du `Satellite`** :
   - `Satellite` porte sa règle de portée horizontale (`isAbove(Tracker)` avec `COMMUNICATION_RANGE = 36`) et archive réellement chaque lot reçu via `receive(List<Data<?>>)`.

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
        +tick()
        +getWorld() World
        +getEventHandler() EventHandler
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
    }

    class Satellite {
        +int COMMUNICATION_RANGE$
        -int speed
        -List~Data~ receivedData
        +isAbove(Tracker) boolean
        +receive(List~Data~)
        +getReceivedData() List~Data~
    }

    class Tracker {
        +int DATA_THRESHOLD$
        -List~Data~ data
        -List~Sensor~ sensors
        -Random random
        -Activity activity
        +move(World)
        +satelliteInRange(Satellite, EventHandler)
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
- Chaque état ne connaît que ses règles locales et l'état suivant vers lequel il bascule via `tracker.setActivity(...)`.

```mermaid
stateDiagram-v2
    [*] --> ExplorationCollection

    ExplorationCollection --> Ascent : Fin de segment et mémoire pleine\n(data.size() >= DATA_THRESHOLD)
    ExplorationCollection --> ExplorationCollection : Fin de segment et mémoire non pleine\n(collecte aléatoire + nouveau segment)

    Ascent --> SurfaceWaiting : Surface atteinte\n(y == 0)

    SurfaceWaiting --> Transmission : Satellite à portée\n(onSatelliteInRange → receive + DataTransmissionEvent)

    Transmission --> Descent : Durée écoulée\n(25 ticks → tracker.clearData())

    Descent --> ExplorationCollection : Profondeur cible atteinte\n(y >= max(50, depth / 2))
```

| État | Stratégie de mouvement associée | Responsabilité |
|---|---|---|
| `ExplorationCollection` | `RandomDriftMovement` | Dérive par segments aléatoires ; tente une mesure en fin de segment |
| `Ascent` | `VerticalAscentMovement` | Remonte verticalement vers la surface (`y = 0`) |
| `SurfaceWaiting` | `MovementStrategy.STATIONARY` | Attend immobile ; déclenche la transmission dès qu'un satellite passe à portée |
| `Transmission` | `MovementStrategy.STATIONARY` | Maintient la liaison active 25 ticks, puis vide la mémoire de la balise |
| `Descent` | `DiagonalDescentMovement` | Redescend en diagonale jusqu'à la profondeur d'exploration |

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
- `Satellite` configure `HorizontalOrbitMovement` une fois dans son constructeur et n'a même pas besoin de redéfinir `move(World)`.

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
    GV->>GV: projette positions + dessine lien pointillé
```

---

## 4. Représentation des capteurs et des mesures

### Choix de conception

1. **Inversion de dépendance via `Sensor`** :
   - `Tracker` ne connaît pas les types concrets de mesures (`Temperature`, `Salinity`, …). Il manipule uniquement une `List<Sensor>` (interface fonctionnelle `Data<?> measure()`).
   - `DefaultSensors` centralise la fabrication des 4 capteurs standards à partir d'un `Random`.
   - `Tracker` propose un constructeur injectable `(id, x, y, List<Sensor>, Random)`, permettant de spécialiser une balise sur certains capteurs et d'écrire des tests déterministes.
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

### Architecture Modèle / Vue

```mermaid
flowchart TD
    Main["Main (assemblage + Timer)"]
    Sim["Simulation (Modèle)"]
    Bus["EventHandler"]

    subgraph Views["Couche Vue (Swing / nicellipse)"]
        GV["GlobalView (ciel + océan + liens)"]
        SV["SkyView"]
        OV["OceanView"]
        SatV["SatelliteView"]
        TrkV["TrackerView"]
        LV["LogView (journal temps réel)"]
    end

    LogC["SimulationLogger (console)"]

    Main --> Sim
    Main --> GV
    Main --> LV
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

1. **Vues purement passives** :
   - Aucune vue ne modifie l'état du modèle ni ne porte de règle métier.
   - `Main` cadence la boucle : `simulation.tick()` puis `globalView.refresh()`.
   - `GlobalView` dessine les liens de transmission en pointillés en interrogeant `tracker.getLinkedSatellite()` et en comparant directement les références `Satellite`.
2. **Projection logique → pixels (adaptation plein écran)** :
   - Le modèle évolue dans un `World` de dimensions logiques constantes (`1000 × 250`).
   - Lors de `refresh(World)`, `SatelliteView` et `TrackerView` projettent les coordonnées logiques sur la taille réelle de `SkyView` et `OceanView` (`scaleX = panelWidth / world.width()`, `scaleY = maxTop / world.depth()`).
   - Conséquence : en redimensionnant la fenêtre ou en passant en plein écran, les satellites traversent toute la largeur de l'écran sans disparaître prématurément, les balises exploitent toute la surface de l'océan, et l'alignement vertical lors des transmissions reste exact.
   - Les décors (`Star` dans `SkyView`, `Bubble` dans `OceanView`) utilisent des ratios horizontaux (`0.0..1.0`) pour couvrir l'écran à toute résolution.
3. **Journalisation graphique découplée (`LogView`)** :
   - `LogView` implémente `TransmissionEventListener` et s'abonne directement au bus d'événements de `Simulation`.
   - Elle réutilise `SimulationLogger.formatTransmission(event)` pour garantir la cohérence avec les logs console, et protège ses mises à jour Swing avec `SwingUtilities.invokeLater`.

---

## 6. Points du cahier des charges prévus pour les étapes suivantes

Les trois mécanismes suivants de la consigne ne sont **pas encore implémentés** dans le code actuel, mais l'architecture a été conçue pour les accueillir sans remise en cause du noyau :

1. **Représentation abstraite du langage (AST)** :
   - Pourrait être ajoutée dans un package `model.dsl.ast` (pattern **Composite** / **Visitor**) décrivant déclarativement les scénarios (création de satellites/balises, choix de `MovementStrategy`, composition de `Sensor`s, règles de déclenchement).
2. **Analyseur et interpréteur du langage** :
   - Un analyseur (`Lexer` / `Parser`) construirait l'AST, puis un interpréteur instancierait directement une `Simulation`, des `Satellite` et des `Tracker` configurés via leurs constructeurs injectables (`List<Sensor>`, `MovementStrategy`, `World`).
3. **Sauvegarde et restauration de l'état de la simulation** :
   - La séparation stricte entre `Simulation` (sans aucune référence Swing) et `view` permet d'appliquer directement le pattern **Memento** ou une sérialisation (JSON / binaire) sur l'état de `Simulation` (`World`, positions des entités, `Activity` courante, données collectées et données archivées par chaque `Satellite`), puis de reconstruire `GlobalView` à partir de la `Simulation` restaurée.
