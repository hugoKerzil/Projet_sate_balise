package model;

import eventHandler.EventHandler;
import model.entity.Satellite;
import model.entity.Tracker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Point d'entrée du modèle : contient les entités et fait avancer la simulation.
 * <p>
 * Ne dépend d'aucune classe graphique : la simulation peut tourner (et être testée) sans interface.
 * Les vues se contentent de lire l'état des entités après chaque {@link #tick()}.
 */
public class Simulation {
    private final World world;
    private final EventHandler eventHandler = new EventHandler();
    private final List<Satellite> satellites = new ArrayList<>();
    private final List<Tracker> trackers = new ArrayList<>();

    public Simulation(World world) {
        this.world = Objects.requireNonNull(world);
    }

    public void addSatellite(Satellite satellite) {
        satellites.add(Objects.requireNonNull(satellite));
    }

    public void addTracker(Tracker tracker) {
        trackers.add(Objects.requireNonNull(tracker));
    }

    /** Fait avancer la simulation d'un pas. */
    public void tick() {
        for (Satellite satellite : satellites) {
            satellite.move(world);
        }
        for (Tracker tracker : trackers) {
            tracker.move(world);
        }
        notifySatellitesInRange();
    }

    /**
     * Signale à chaque balise le premier satellite qui passe au-dessus d'elle.
     * C'est l'activité courante de la balise qui décide d'y réagir ou non.
     */
    private void notifySatellitesInRange() {
        for (Tracker tracker : trackers) {
            for (Satellite satellite : satellites) {
                if (satellite.isAbove(tracker)) {
                    tracker.satelliteInRange(satellite, eventHandler);
                    break;
                }
            }
        }
    }

    public World getWorld() {
        return world;
    }

    /** Bus d'événements de la simulation, sur lequel on peut abonner des écouteurs (logs, vues…). */
    public EventHandler getEventHandler() {
        return eventHandler;
    }

    public List<Satellite> getSatellites() {
        return Collections.unmodifiableList(satellites);
    }

    public List<Tracker> getTrackers() {
        return Collections.unmodifiableList(trackers);
    }

    public boolean removeSatellite(String id) {
        return satellites.removeIf(s -> s.getId().equals(id));
    }

    public boolean removeTracker(String id) {
        return trackers.removeIf(t -> t.getId().equals(id));
    }
}
