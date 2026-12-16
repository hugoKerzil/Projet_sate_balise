package lang.ast;

import lang.SimulationCommandContext;

public record DeleteEntityCmd(String id) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.deleteEntity(id);
    }
}