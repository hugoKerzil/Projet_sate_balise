package model.activity;

import model.World;
import model.entity.Tracker;
import model.movement.RandomDriftMovement;

import java.util.Random;

/**
 * La balise explore l'océan par segments rectilignes aléatoires.
 * À la fin de chaque segment, elle tente une mesure.
 * Quand sa mémoire est pleine, elle remonte ({@link Ascent}).
 */
public class ExplorationCollection implements Activity {
    private static final int COLLECT_CHANCE_OUT_OF = 2;

    private final Random random;
    private final RandomDriftMovement movement;

    public ExplorationCollection(Random random) {
        this.random = random;
        this.movement = new RandomDriftMovement(random);
    }

    @Override
    public void step(Tracker tracker, World world) {
        tracker.applyActivityMovement(movement);
        movement.move(tracker, world);

        if (movement.isLegFinished()) {
            tryCollect(tracker);
            if (tracker.hasCollectedEnoughData()) {
                tracker.setActivity(new Ascent());
            } else {
                movement.pickNewLeg();
            }
        }
    }

    private void tryCollect(Tracker tracker) {
        if (random.nextInt(COLLECT_CHANCE_OUT_OF) == 0) {
            tracker.collect();
        }
    }
}
