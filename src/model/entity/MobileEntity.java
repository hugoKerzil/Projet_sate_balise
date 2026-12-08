package model.entity;

import model.World;
import model.movement.MovementStrategy;

import java.util.Objects;

/**
 * Base commune des entités mobiles de la simulation (identifiant, position et stratégie de déplacement).
 */
public abstract class MobileEntity implements SimulableEntity {
    private final String id;
    private int x;
    private int y;
    private MovementStrategy movementStrategy;

    protected MobileEntity(String id, int x, int y, MovementStrategy movementStrategy) {
        this.id = Objects.requireNonNull(id);
        this.x = x;
        this.y = y;
        this.movementStrategy = Objects.requireNonNull(movementStrategy);
    }

    @Override
    public void move(World world) {
        movementStrategy.move(this, world);
    }

    public void moveTo(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public void setMovementStrategy(MovementStrategy movementStrategy) {
        this.movementStrategy = Objects.requireNonNull(movementStrategy);
    }

    public MovementStrategy getMovementStrategy() {
        return movementStrategy;
    }

    public String getId() {
        return id;
    }

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }
}
