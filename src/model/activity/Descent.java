package model.activity;

import model.World;
import model.entity.Tracker;
import model.movement.DiagonalDescentMovement;

import java.util.Random;

/**
 * Après une transmission, la balise redescend en légère diagonale jusqu'à
 * sa profondeur d'exploration, puis reprend l'exploration ({@link ExplorationCollection}).
 */
public class Descent implements Activity {
    private final DiagonalDescentMovement movement;

    public Descent(Random random) {
        this.movement = new DiagonalDescentMovement(random);
    }

    @Override
    public void step(Tracker tracker, World world) {
        tracker.applyActivityMovement(movement);
        movement.move(tracker, world);

        if (movement.hasReachedTarget()) {
            tracker.setActivity(new ExplorationCollection(tracker.getRandom()));
        }
    }
}
