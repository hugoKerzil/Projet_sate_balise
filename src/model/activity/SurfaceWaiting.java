package model.activity;

import eventHandler.DataTransmissionEvent;
import eventHandler.EventHandler;
import model.World;
import model.entity.Satellite;
import model.entity.Tracker;
import model.movement.MovementStrategy;

/**
 * La balise est immobile en surface et attend qu'un satellite passe au-dessus d'elle.
 * Dès que c'est le cas, elle lui transmet ses données et passe en {@link Transmission}.
 */
public class SurfaceWaiting implements Activity {

    @Override
    public void step(Tracker tracker, World world) {
        tracker.applyActivityMovement(MovementStrategy.STATIONARY);
    }

    @Override
    public void onSatelliteInRange(Tracker tracker, Satellite satellite, EventHandler eventHandler) {
        satellite.receive(tracker.getData());
        if (eventHandler != null) {
            eventHandler.send(new DataTransmissionEvent(tracker, satellite, tracker.getData()));
        }
        tracker.setActivity(new Transmission(satellite));
    }
}
