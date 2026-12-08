package model.movement;

import model.World;
import model.entity.MobileEntity;

import java.util.Random;

/**
 * Exploration par segments rectilignes aléatoires avec rebonds sur les quatre bords.
 */
public class RandomDriftMovement extends DriftingMovement {
    private static final int MIN_LEG_STEPS = 30;
    private static final int LEG_STEPS_VARIATION = 40;

    private final Random random;
    private int stepsRemaining;

    public RandomDriftMovement(Random random) {
        this.random = random;
        pickNewLeg();
    }

    @Override
    public void move(MobileEntity entity, World world) {
        moveWithHorizontalBounce(entity, world);
        bounceVertically(entity, world.depth());
        stepsRemaining--;
    }

    public boolean isLegFinished() {
        return stepsRemaining <= 0;
    }

    public void pickNewLeg() {
        vx = random.nextInt(5) - 2;
        vy = random.nextInt(5) - 2;
        if (vx == 0 && vy == 0) {
            vx = 1;
            vy = 2;
        }
        stepsRemaining = MIN_LEG_STEPS + random.nextInt(LEG_STEPS_VARIATION);
    }

    private void bounceVertically(MobileEntity entity, int maxY) {
        int y = entity.getY();
        if (y < 0) {
            y = 0;
            vy = Math.max(1, Math.abs(vy));
        } else if (y >= maxY) {
            y = maxY;
            vy = Math.min(-1, -Math.abs(vy));
        }
        entity.moveTo(entity.getX(), y);
    }
}
