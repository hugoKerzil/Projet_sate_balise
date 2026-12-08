package model.movement;

import model.World;
import model.entity.MobileEntity;

/**
 * Stratégie de déplacement d'une entité mobile (pattern Strategy).
 */
@FunctionalInterface
public interface MovementStrategy {

    /** Stratégie immobile : l'entité reste sur place. */
    MovementStrategy STATIONARY = (entity, world) -> {};

    /** Calcule et applique la nouvelle position de l'entité dans les limites du monde. */
    void move(MobileEntity entity, World world);
}
