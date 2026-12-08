package model.movement;

import model.World;
import model.entity.MobileEntity;

/**
 * Base commune aux déplacements par vecteur (vx, vy) avec rebond sur les bords latéraux.
 */
abstract class DriftingMovement implements MovementStrategy {
    protected int vx;
    protected int vy;

    protected void moveWithHorizontalBounce(MobileEntity entity, World world) {
        int maxX = world.width();
        int nextX = entity.getX() + vx;
        if (nextX <= 0) {
            nextX = 0;
            vx = Math.abs(vx);
        } else if (nextX >= maxX) {
            nextX = maxX;
            vx = -Math.abs(vx);
        }
        entity.moveTo(nextX, entity.getY() + vy);
    }
}
