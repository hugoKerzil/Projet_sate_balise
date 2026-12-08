package model.activity;

import eventHandler.EventHandler;
import model.World;
import model.entity.Satellite;
import model.entity.Tracker;

import java.util.Optional;

/**
 * État courant d'une balise (pattern State).
 * <p>
 * Cycle de vie : {@link ExplorationCollection} → {@link Ascent} → {@link SurfaceWaiting}
 * → {@link Transmission} → {@link Descent} → {@link ExplorationCollection} …
 * <p>
 * Chaque état décide de ce que fait la balise à chaque pas de simulation
 * et de l'état suivant (via {@link Tracker#setActivity(Activity)}).
 */
public interface Activity {

    /** Exécute un pas de simulation pour la balise dans cet état, dans les limites du monde. */
    void step(Tracker tracker, World world);

    /**
     * Notifie qu'un satellite passe au-dessus de la balise.
     * Par défaut l'événement est ignoré : seule l'attente en surface y réagit.
     */
    default void onSatelliteInRange(Tracker tracker, Satellite satellite, EventHandler eventHandler) {
        // ignoré dans la plupart des états
    }

    /**
     * @return le satellite avec lequel la balise est en liaison, s'il y en a un.
     */
    default Optional<Satellite> linkedSatellite() {
        return Optional.empty();
    }
}
