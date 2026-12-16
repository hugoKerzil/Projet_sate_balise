package lang.ast;

import lang.SimulationCommandContext;

public record CreateSatelliteCmd(String id, int x, int y, int speed) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.createSatellite(id, x, y, speed);
    }
}