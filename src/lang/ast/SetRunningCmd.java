package lang.ast;

import lang.SimulationCommandContext;

public record SetRunningCmd(boolean running) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.setRunning(running);
    }
}