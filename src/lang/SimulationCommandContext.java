package lang;

import model.Simulation;
import model.entity.MobileEntity;
import model.entity.Satellite;
import model.entity.Tracker;
import model.movement.HorizontalOrbitMovement;
import model.movement.MovementStrategy;
import model.sensor.DefaultSensors;
import model.sensor.Sensor;
import view.GlobalView;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

public class SimulationCommandContext {
    private final Simulation simulation;
    private final GlobalView globalView;
    private final AtomicBoolean running;

    public SimulationCommandContext(Simulation simulation, GlobalView globalView, AtomicBoolean running) {
        this.simulation = simulation;
        this.globalView = globalView;
        this.running = running;
    }

    public void createSatellite(String id, int x, int y, int speed) {
        simulation.addSatellite(new Satellite(id, x, y, speed));
        refreshView();
    }

    public void createTracker(String id, int x, int y) {
        simulation.addTracker(new Tracker(id, x, y));
        refreshView();
    }

    public void deleteEntity(String id) {
        boolean removed = simulation.removeSatellite(id) || simulation.removeTracker(id);
        if (!removed) {
            throw new NoSuchElementException("Entité introuvable : " + id);
        }
        refreshView();
    }

    public void setMovement(String entityId, String movementType, int param) {
        MobileEntity entity = findEntityById(entityId)
                .orElseThrow(() -> new NoSuchElementException("Entité introuvable : " + entityId));

        MovementStrategy strategy = switch (movementType.toLowerCase()) {
            case "stationary", "fixe" -> MovementStrategy.STATIONARY;
            case "orbit", "horizontal" -> new HorizontalOrbitMovement(Math.max(1, param));
            default -> throw new IllegalArgumentException("Type de mouvement inconnu : " + movementType);
        };

        entity.setMovementStrategy(strategy);
        refreshView();
    }

    public void setSensors(String trackerId, List<String> sensorNames) {
        Tracker tracker = findTrackerById(trackerId)
                .orElseThrow(() -> new NoSuchElementException("Balise introuvable : " + trackerId));

        if (sensorNames.size() == 1 &&
                (sensorNames.getFirst().equalsIgnoreCase("default") || sensorNames.getFirst().equalsIgnoreCase("all"))) {
            tracker.setSensors(DefaultSensors.all(tracker.getRandom()));
            refreshView();
            return;
        }

        List<Sensor> builtSensors = new ArrayList<>();
        for (String name : sensorNames) {
            builtSensors.add(resolveSensor(name, tracker));
        }
        tracker.setSensors(builtSensors);
        refreshView();
    }

    public void step(int steps) {
        for (int i = 0; i < Math.max(0, steps); i++) {
            simulation.tick();
        }
        refreshView();
    }

    public void setRunning(boolean value) {
        running.set(value);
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

    private void refreshView() {
        if (globalView != null) {
            globalView.refresh();
        }
    }
}