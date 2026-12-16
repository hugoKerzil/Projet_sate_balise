package model.entity;

import model.data.Data;
import model.movement.HorizontalOrbitMovement;
import model.movement.MovementStrategy;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Satellite en orbite horizontale capable de recevoir et stocker les données
 * transmises par les balises passant dans sa portée.
 */
public class Satellite extends MobileEntity {
    /** Distance horizontale max (de part et d'autre) à laquelle le satellite capte une balise. */
    public static final int COMMUNICATION_RANGE = 36;

    private final int defaultSpeed;
    private final List<Data<?>> receivedData = new ArrayList<>();

    public Satellite(String id, int x, int y, int speed) {
        super(id, x, y, new HorizontalOrbitMovement(speed));
        this.defaultSpeed = Math.max(1, speed);
    }

    /** @return vrai si la balise est dans la portée de communication horizontale du satellite. */
    public boolean isAbove(Tracker tracker) {
        return Math.abs(tracker.getX() - getX()) <= COMMUNICATION_RANGE;
    }

    /** Reçoit et archive un lot de mesures envoyé par une balise. */
    public void receive(List<Data<?>> batch) {
        if (batch != null && !batch.isEmpty()) {
            receivedData.addAll(batch);
        }
    }

    /** @return une vue non modifiable de toutes les données reçues par ce satellite. */
    public List<Data<?>> getReceivedData() {
        return Collections.unmodifiableList(receivedData);
    }

    public int getSpeed() {
        if (getMovementStrategy() instanceof HorizontalOrbitMovement orbit) {
            return orbit.getSpeed();
        }
        if (getMovementStrategy() == MovementStrategy.STATIONARY) {
            return 0;
        }
        return defaultSpeed;
    }

    /** Restaure l'orbite horizontale initiale du satellite. */
    public void restoreDefaultOrbit() {
        setMovementStrategy(new HorizontalOrbitMovement(defaultSpeed));
    }
}
