package model.movement;

import model.World;
import model.entity.MobileEntity;

import java.util.Random;

/**
 * Descente en légère diagonale jusqu'à la profondeur d'exploration cible, avec rebond latéral.
 */
public class DiagonalDescentMovement extends DriftingMovement {
    private static final int DESCENT_SPEED = 2;
    private static final int MIN_EXPLORATION_DEPTH = 50;

    private boolean reachedTarget = false;

    public DiagonalDescentMovement(Random random) {
        this.vx = random.nextInt(3) - 1;
        this.vy = DESCENT_SPEED;
    }

    @Override
    public void move(MobileEntity entity, World world) {
        moveWithHorizontalBounce(entity, world);

        int targetDepth = Math.min(world.depth(), Math.max(MIN_EXPLORATION_DEPTH, world.depth() / 2));
        if (entity.getY() >= targetDepth) {
            entity.moveTo(entity.getX(), targetDepth);
            reachedTarget = true;
        }
    }

    public boolean hasReachedTarget() {
        return reachedTarget;
    }
}
