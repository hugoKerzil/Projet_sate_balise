package model.entity;

import eventHandler.EventHandler;
import model.World;
import model.activity.Activity;
import model.activity.ExplorationCollection;
import model.data.Data;
import model.movement.MovementStrategy;
import model.sensor.DefaultSensors;
import model.sensor.Sensor;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;

/**
 * Balise océanographique.
 * <p>
 * Son comportement est délégué à son {@link Activity} courante (pattern State)
 * et ses mesures à ses {@link Sensor}s : la balise ne fait que stocker/vider ses données
 * et exécuter les actions élémentaires demandées par ses états.
 */
public class Tracker extends MobileEntity {
    public static final int DATA_THRESHOLD = 3;

    private final List<Data<?>> data = new ArrayList<>();
    private final List<Sensor> sensors = new ArrayList<>();
    private final Random random;
    private Activity activity;

    public Tracker(String id, int x, int y) {
        this(id, x, y, null, new Random());
    }

    public Tracker(String id, int x, int y, List<Sensor> sensors, Random random) {
        super(id, x, y, MovementStrategy.STATIONARY);
        this.random = Objects.requireNonNull(random);
        setSensors(sensors);
        this.activity = new ExplorationCollection(this.random);
    }

    public void setSensors(List<Sensor> newSensors) {
        sensors.clear();
        if (newSensors != null && !newSensors.isEmpty()) {
            sensors.addAll(newSensors);
        } else {
            sensors.addAll(DefaultSensors.all(random));
        }
    }

    // ------------------------------------------------------------------
    // Événements reçus de la simulation : délégués à l'activité courante
    // ------------------------------------------------------------------

    @Override
    public void move(World world) {
        activity.step(this, world);
    }

    /** Un satellite passe au-dessus de la balise. */
    public void satelliteInRange(Satellite satellite, EventHandler eventHandler) {
        activity.onSatelliteInRange(this, satellite, eventHandler);
    }

    // ------------------------------------------------------------------
    // Actions élémentaires, utilisées par les activités
    // ------------------------------------------------------------------

    public void setActivity(Activity activity) {
        this.activity = Objects.requireNonNull(activity);
    }

    /** Effectue une mesure avec un capteur choisi au hasard, si la mémoire n'est pas pleine. */
    public void collect() {
        if (hasCollectedEnoughData() || sensors.isEmpty()) {
            return;
        }
        Sensor sensor = sensors.get(random.nextInt(sensors.size()));
        data.add(sensor.measure());
    }

    public void clearData() {
        data.clear();
    }

    public Random getRandom() {
        return random;
    }

    // ------------------------------------------------------------------
    // Consultation
    // ------------------------------------------------------------------

    public boolean hasCollectedEnoughData() {
        return data.size() >= DATA_THRESHOLD;
    }

    public boolean isTransmitting() {
        return activity.linkedSatellite().isPresent();
    }

    public Optional<Satellite> getLinkedSatellite() {
        return activity.linkedSatellite();
    }

    public Activity getActivity() {
        return activity;
    }

    /** @return une vue non modifiable des données collectées. */
    public List<Data<?>> getData() {
        return Collections.unmodifiableList(data);
    }
}
