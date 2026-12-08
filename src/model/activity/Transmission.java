package model.activity;

import model.World;
import model.entity.Satellite;
import model.entity.Tracker;

import java.util.Objects;
import java.util.Optional;

/**
 * La balise est en liaison avec un satellite pendant {@link #DURATION_TICKS} pas.
 * À la fin, sa mémoire est vidée et elle redescend ({@link Descent}).
 */
public class Transmission implements Activity {
    public static final int DURATION_TICKS = 25;

    private final Satellite satellite;
    private int ticksRemaining = DURATION_TICKS;

    public Transmission(Satellite satellite) {
        this.satellite = Objects.requireNonNull(satellite);
    }

    @Override
    public void step(Tracker tracker, World world) {
        ticksRemaining--;
        if (ticksRemaining <= 0) {
            tracker.clearData();
            tracker.setActivity(new Descent(tracker.getRandom()));
        }
    }

    @Override
    public Optional<Satellite> linkedSatellite() {
        return Optional.of(satellite);
    }
}
