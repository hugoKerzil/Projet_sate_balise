package model.entity;

import model.World;

public interface SimulableEntity {

    /** Fait avancer l'entité d'un pas de simulation, dans les limites du monde. */
    void move(World world);
}
