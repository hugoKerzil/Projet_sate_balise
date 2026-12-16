package lang.ast;

import lang.SimulationCommandContext;

public record SetMovementCmd(String entityId, String movementType, int param) implements Command {
    @Override
    public void execute(SimulationCommandContext ctx) {
        ctx.setMovement(entityId, movementType, param);
    }
}