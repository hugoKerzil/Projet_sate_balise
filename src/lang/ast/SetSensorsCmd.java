package lang.ast;

import lang.SimulationCommandContext;
import java.util.List;

public record SetSensorsCmd(String trackerId, List<String> sensorNames) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.setSensors(trackerId, sensorNames);
    }
}