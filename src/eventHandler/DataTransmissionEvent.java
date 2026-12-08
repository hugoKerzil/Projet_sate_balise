package eventHandler;

import model.data.Data;
import model.entity.Satellite;
import model.entity.Tracker;

import java.util.List;

public class DataTransmissionEvent extends AbstractEvent {
    private static final long serialVersionUID = 1L;

    private final Tracker tracker;
    private final Satellite satellite;
    private final List<Data<?>> transmittedData;

    public DataTransmissionEvent(Tracker tracker, Satellite satellite, List<Data<?>> transmittedData) {
        super(tracker);
        this.tracker = tracker;
        this.satellite = satellite;
        this.transmittedData = List.copyOf(transmittedData);
    }

    public Tracker getTracker() {
        return tracker;
    }

    public Satellite getSatellite() {
        return satellite;
    }

    public List<Data<?>> getTransmittedData() {
        return transmittedData;
    }

    @Override
    public void sendTo(Object target) {
        if (target instanceof TransmissionEventListener) {
            ((TransmissionEventListener) target).onDataTransmission(this);
        }
    }
}