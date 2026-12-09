package log;

import eventHandler.DataTransmissionEvent;
import eventHandler.TransmissionEventListener;
import model.data.Data;

import java.util.logging.ConsoleHandler;
import java.util.logging.Formatter;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

public class SimulationLogger implements TransmissionEventListener {
    private static final Logger LOGGER = Logger.getLogger("Simulation");

    static {
        LOGGER.setUseParentHandlers(false);
        LOGGER.setLevel(Level.INFO);

        ConsoleHandler handler = new ConsoleHandler();
        handler.setLevel(Level.INFO);
        handler.setFormatter(new Formatter() {
            @Override
            public String format(LogRecord record) {
                return String.format("[%s] [%s] %s%n",
                        record.getLevel().getName(),
                        record.getLoggerName(),
                        record.getMessage());
            }
        });
        LOGGER.addHandler(handler);
    }

    public static String formatTransmission(DataTransmissionEvent event) {
        StringBuilder sb = new StringBuilder();
        sb.append("Transmission effectuée : Tracker ")
                .append(event.getTracker().getId())
                .append(" -> Satellite ")
                .append(event.getSatellite().getId())
                .append(" (")
                .append(event.getTransmittedData().size())
                .append(" donnée(s))");

        for (Data<?> d : event.getTransmittedData()) {
            sb.append(" | ").append(d.getType()).append(": ").append(d.getDetails());
        }
        return sb.toString();
    }

    @Override
    public void onDataTransmission(DataTransmissionEvent event) {
        LOGGER.info(formatTransmission(event));
    }
}