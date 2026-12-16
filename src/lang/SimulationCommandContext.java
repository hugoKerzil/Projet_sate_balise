package lang;

import model.Simulation;
import model.World;
import model.entity.MobileEntity;
import model.entity.Satellite;
import model.entity.Tracker;
import model.movement.DiagonalDescentMovement;
import model.movement.HorizontalOrbitMovement;
import model.movement.MovementStrategy;
import model.movement.RandomDriftMovement;
import model.movement.VerticalAscentMovement;
import model.sensor.DefaultSensors;
import model.sensor.Sensor;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public class SimulationCommandContext {
    public static final int MAX_SATELLITE_Y = 260;

    private final Simulation simulation;
    private final AtomicBoolean running;

    public SimulationCommandContext(Simulation simulation, AtomicBoolean running) {
        this.simulation = Objects.requireNonNull(simulation);
        this.running = Objects.requireNonNull(running);
    }

    public void createSatellite(String id, int x, int y, int speed) {
        requireUniqueId(id);
        World world = simulation.getWorld();
        validateRange("x", x, 0, world.width());
        validateRange("y (altitude)", y, 0, MAX_SATELLITE_Y);
        if (speed < 1) {
            throw new IllegalArgumentException("La vitesse doit être >= 1 (reçu : " + speed + ")");
        }

        simulation.addSatellite(new Satellite(id, x, y, speed));
    }

    public void createTracker(String id, int x, int y) {
        requireUniqueId(id);
        World world = simulation.getWorld();
        validateRange("x", x, 0, world.width());
        validateRange("y (profondeur)", y, 0, world.depth());

        simulation.addTracker(new Tracker(id, x, y));
    }

    public void deleteEntity(String id) {
        boolean removed = simulation.removeSatellite(id) || simulation.removeTracker(id);
        if (!removed) {
            throw new NoSuchElementException("Entité introuvable : " + id);
        }
    }

    public void setMovement(String entityId, String movementType, Integer param) {
        MobileEntity entity = findEntityById(entityId)
                .orElseThrow(() -> new NoSuchElementException("Entité introuvable : " + entityId));

        String type = movementType == null ? "" : movementType.toLowerCase();
        if (type.equals("auto") || type.equals("normal") || type.equals("cycle")) {
            requireNoParam(type, param);
            if (entity instanceof Tracker tracker) {
                tracker.resumeAutonomousActivity();
            } else if (entity instanceof Satellite satellite) {
                satellite.restoreDefaultOrbit();
            }
            return;
        }

        MovementStrategy strategy = switch (type) {
            case "stationary", "fixe" -> {
                requireNoParam(type, param);
                yield MovementStrategy.STATIONARY;
            }
            case "orbit", "horizontal" -> new HorizontalOrbitMovement(requirePositiveParam(type, param));
            case "montee", "ascent", "vertical" -> new VerticalAscentMovement(requirePositiveParam(type, param));
            case "descente", "descent" -> {
                requireNoParam(type, param);
                yield new DiagonalDescentMovement(randomFor(entity));
            }
            case "derive", "drift" -> {
                requireNoParam(type, param);
                yield new RandomDriftMovement(randomFor(entity));
            }
            default -> throw new IllegalArgumentException("Type de mouvement inconnu : " + movementType);
        };

        entity.setMovementStrategy(strategy);
    }

    public void setSensors(String trackerId, List<String> sensorNames) {
        Tracker tracker = findTrackerById(trackerId)
                .orElseThrow(() -> new NoSuchElementException("Balise introuvable : " + trackerId));

        if (sensorNames == null || sensorNames.isEmpty()) {
            throw new IllegalArgumentException("Au moins un capteur doit être spécifié");
        }

        if (sensorNames.size() == 1 &&
                (sensorNames.getFirst().equalsIgnoreCase("default") || sensorNames.getFirst().equalsIgnoreCase("all"))) {
            tracker.setSensors(DefaultSensors.all(tracker.getRandom()));
            return;
        }

        List<Sensor> builtSensors = new ArrayList<>();
        for (String name : sensorNames) {
            if (name.equalsIgnoreCase("default") || name.equalsIgnoreCase("all")) {
                throw new IllegalArgumentException("'" + name + "' doit être utilisé seul dans capteurs");
            }
            builtSensors.add(resolveSensor(name, tracker));
        }
        tracker.setSensors(builtSensors);
    }

    public void step(int steps) {
        validateRange("nbTicks", steps, 1, CommandParser.MAX_STEP_TICKS);
        for (int i = 0; i < steps; i++) {
            simulation.tick();
        }
    }

    public void setRunning(boolean value) {
        running.set(value);
    }

    private void requireUniqueId(String id) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("L'identifiant ne peut pas être vide");
        }
        if (findEntityById(id).isPresent()) {
            throw new IllegalArgumentException("Identifiant déjà utilisé : " + id);
        }
    }

    private void validateRange(String fieldName, int value, int min, int max) {
        if (value < min || value > max) {
            throw new IllegalArgumentException(
                    fieldName + " hors limites (" + min + ".." + max + ") : " + value
            );
        }
    }

    private void requireNoParam(String movementType, Integer param) {
        if (param != null) {
            throw new IllegalArgumentException("Le mouvement '" + movementType + "' ne prend pas de paramètre");
        }
    }

    private int requirePositiveParam(String movementType, Integer param) {
        if (param == null || param < 1) {
            throw new IllegalArgumentException(
                    "Le mouvement '" + movementType + "' requiert une vitesse >= 1"
            );
        }
        return param;
    }

    private Random randomFor(MobileEntity entity) {
        return (entity instanceof Tracker tracker) ? tracker.getRandom() : new Random();
    }

    private Optional<MobileEntity> findEntityById(String id) {
        for (Satellite s : simulation.getSatellites()) {
            if (s.getId().equals(id)) {
                return Optional.of(s);
            }
        }
        return findTrackerById(id).map(t -> t);
    }

    private Optional<Tracker> findTrackerById(String id) {
        for (Tracker t : simulation.getTrackers()) {
            if (t.getId().equals(id)) {
                return Optional.of(t);
            }
        }
        return Optional.empty();
    }

    private Sensor resolveSensor(String name, Tracker tracker) {
        Random random = tracker.getRandom();
        return switch (name.toLowerCase()) {
            case "temperature", "temp" -> DefaultSensors.temperature(random);
            case "salinite", "salinity" -> DefaultSensors.salinity(random);
            case "turbidite", "turbidity" -> DefaultSensors.turbidity(random);
            case "courant", "courantometre", "oceancurrent" -> DefaultSensors.oceanCurrent(random);
            default -> throw new IllegalArgumentException("Capteur inconnu : " + name);
        };
    }
}
