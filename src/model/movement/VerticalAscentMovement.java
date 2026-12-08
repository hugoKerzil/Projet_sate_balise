package model.movement;

import model.World;
import model.entity.MobileEntity;

/**
 * Remontée verticale à vitesse constante jusqu'à la surface (y = 0).
 */
public class VerticalAscentMovement implements MovementStrategy {
    private final int speed;

    public VerticalAscentMovement(int speed) {
        this.speed = Math.max(1, speed);
    }

    @Override
    public void move(MobileEntity entity, World world) {
        int nextY = Math.max(0, entity.getY() - speed);
        entity.moveTo(entity.getX(), nextY);
    }
}
