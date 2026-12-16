package model.activity;

import model.World;
import model.entity.Tracker;
import model.movement.MovementStrategy;
import model.movement.RandomDriftMovement;

import java.util.Objects;

/**
 * Activité de pilotage manuel : la balise suit la {@link MovementStrategy} imposée
 * sans exécuter son cycle autonome d'exploration / remontée / transmission.
 */
public class ManualMovement implements Activity {
    private final MovementStrategy movement;

    public ManualMovement(MovementStrategy movement) {
        this.movement = Objects.requireNonNull(movement);
    }

    @Override
    public void step(Tracker tracker, World world) {
        tracker.applyActivityMovement(movement);
        movement.move(tracker, world);
        if (movement instanceof RandomDriftMovement drift && drift.isLegFinished()) {
            drift.pickNewLeg();
        }
    }
}
