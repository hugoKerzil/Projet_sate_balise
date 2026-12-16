package model.activity;

import model.World;
import model.entity.Tracker;
import model.movement.VerticalAscentMovement;

/**
 * La balise a assez de données : elle remonte verticalement jusqu'à la surface,
 * puis attend un satellite ({@link SurfaceWaiting}).
 */
public class Ascent implements Activity {
    private static final int ASCENT_SPEED = 3;

    private final VerticalAscentMovement movement = new VerticalAscentMovement(ASCENT_SPEED);

    @Override
    public void step(Tracker tracker, World world) {
        tracker.applyActivityMovement(movement);
        movement.move(tracker, world);
        if (tracker.getY() == 0) {
            tracker.setActivity(new SurfaceWaiting());
        }
    }
}
