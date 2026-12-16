package lang.ast;

import lang.SimulationCommandContext;

public record StepCmd(int steps) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.step(steps);
    }
}