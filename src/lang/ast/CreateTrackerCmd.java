package lang.ast;

import lang.SimulationCommandContext;

public record CreateTrackerCmd(String id, int x, int y) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.createTracker(id, x, y);
    }
}