package model.sensor;

import model.data.Data;

/**
 * Capteur embarqué sur une balise, capable de produire une mesure océanographique.
 */
@FunctionalInterface
public interface Sensor {
    Data<?> measure();
}
