package model.sensor;

import model.data.DirectionEnum;
import model.data.OceanCurrent;
import model.data.Salinity;
import model.data.Temperature;
import model.data.Turbidity;

import java.util.List;
import java.util.Random;

/**
 * Fabrique des capteurs océanographiques standards.
 * Isole la connaissance des types concrets de {@link model.data.Data} hors de {@link model.entity.Tracker}.
 */
public final class DefaultSensors {
    private DefaultSensors() {}

    public static Sensor temperature(Random random) {
        return () -> new Temperature(12.0 + random.nextDouble() * 10.0);
    }

    public static Sensor salinity(Random random) {
        return () -> new Salinity(33.0 + random.nextDouble() * 3.0);
    }

    public static Sensor turbidity(Random random) {
        return () -> new Turbidity(random.nextInt(50) + 1);
    }

    public static Sensor oceanCurrent(Random random) {
        DirectionEnum[] dirs = DirectionEnum.values();
        return () -> new OceanCurrent(random.nextInt(5) + 1, dirs[random.nextInt(dirs.length)]);
    }

    public static List<Sensor> all(Random random) {
        return List.of(
                temperature(random),
                salinity(random),
                turbidity(random),
                oceanCurrent(random)
        );
    }
}
