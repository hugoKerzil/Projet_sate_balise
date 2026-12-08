package model.event;

import model.data.Data;
import model.entity.Satellite;
import model.entity.Tracker;

import java.util.List;

public class DataTransmissionEvent {
    private final Tracker tracker;
    private final Satellite satellite;
    private final List<Data> transmittedData;

    public DataTransmissionEvent(Tracker tracker, Satellite satellite, List<Data> transmittedData) {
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

    public List<Data> getTransmittedData() {
        return transmittedData;
    }
}