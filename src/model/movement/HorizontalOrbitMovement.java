package model.movement;

import model.World;
import model.entity.MobileEntity;

/**
 * Déplacement linéaire de gauche à droite en orbite,
 * avec réapparition de l'autre côté après une marge hors cadre.
 */
public class HorizontalOrbitMovement implements MovementStrategy {
    public static final int ORBIT_MARGIN = 40;

    private final int speed;

    public HorizontalOrbitMovement(int speed) {
        this.speed = Math.max(1, speed);
    }

    public int getSpeed() {
        return speed;
    }

    @Override
    public void move(MobileEntity entity, World world) {
        int nextX = entity.getX() + speed;
        if (nextX > world.width() + ORBIT_MARGIN) {
            nextX = -ORBIT_MARGIN;
        }
        entity.moveTo(nextX, entity.getY());
    }
}
